package com.ruoyi.projects.controller;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.mapper.BusCourseMapper;
import com.ruoyi.projects.service.ExternalSignageHttpClient;
import com.ruoyi.projects.service.ExternalSignageProperties;
import com.ruoyi.projects.service.ExternalSignageDeptResolver;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/external")
public class ExternalStudentCardSyncController
{
    private static final String SOURCE = "external_signage";
    private static final String ENABLED_STATUS = "1";
    private static final String DISABLED_STATUS = "0";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ExternalSignageDeptResolver deptResolver;

    @Autowired
    private BusCourseMapper busCourseMapper;

    @Autowired
    private ExternalSignageProperties signageProperties;

    @Autowired
    private ExternalSignageHttpClient signageHttpClient;

    @PreAuthorize("@ss.hasAnyPermi('projects:student:list,projects:student:add,projects:student:edit')")
    @GetMapping("/studentCard/fetch")
    public AjaxResult fetch(
        @RequestParam("classId") Long classId,
        @RequestParam(value = "stuId", required = false) Long stuId,
        HttpServletRequest request)
    {
        List<ExternalStudentCard> cards = fetchExternalStudentCards(classId, stuId, request);
        AjaxResult result = AjaxResult.success("fetch success");
        result.put("fetched", cards.size());
        result.put("rows", cards);
        return result;
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:student:add,projects:student:edit')")
    @PostMapping("/studentCard/syncByClass")
    @Transactional
    public AjaxResult syncByClass(@RequestParam("classId") Long classId, HttpServletRequest request)
    {
        List<ExternalStudentCard> cards = fetchExternalStudentCards(classId, null, request);
        return syncStudentCards(cards);
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:student:add,projects:student:edit')")
    @PostMapping("/studentCard/syncByStudent")
    @Transactional
    public AjaxResult syncByStudent(
        @RequestParam("classId") Long classId,
        @RequestParam("stuId") Long stuId,
        HttpServletRequest request)
    {
        List<ExternalStudentCard> cards = fetchExternalStudentCards(classId, stuId, request);
        return syncStudentCards(cards);
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:student:list,projects:student:add,projects:student:edit')")
    @PostMapping("/dev/studentCard/preview")
    public AjaxResult previewFromBody(@RequestBody String responseText)
    {
        List<ExternalStudentCard> cards = parseExternalStudentCards(responseText);
        AjaxResult result = AjaxResult.success("preview success");
        result.put("fetched", cards.size());
        result.put("rows", cards);
        return result;
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:student:add,projects:student:edit')")
    @PostMapping("/dev/studentCard/import")
    @Transactional
    public AjaxResult importFromBody(@RequestBody String responseText)
    {
        return syncStudentCards(parseExternalStudentCards(responseText));
    }

    private AjaxResult syncStudentCards(List<ExternalStudentCard> cards)
    {
        int inserted = 0;
        int updated = 0;
        int bound = 0;
        int unbound = 0;
        int skipped = 0;
        int cardNumberUpdated = 0;
        List<String> skippedItems = new ArrayList<>();

        if (cards == null)
        {
            cards = new ArrayList<>();
        }

        for (ExternalStudentCard card : cards)
        {
            try
            {
                String invalidReason = invalidReason(card);
                if (invalidReason != null)
                {
                    skipped++;
                    skippedItems.add(invalidReason + ": " + (card == null ? "null card" : JSON.toJSONString(card)));
                    continue;
                }

                Long deptId = resolveCardDept(card);
                ensureClass(card.getClassId(), deptId);
                ensureStudent(card, deptId);
                syncStudentCourseBindings(card.getStuId());
                String physicalCode = card.getPhysicalCode().trim();
                Long existingId = findExistingCardRecordId(card);
                String status = isCurrentlyEffective(card) ? ENABLED_STATUS : DISABLED_STATUS;
                Long cardId = ensureCard(card, status);
                Long cardRecordId;

                if (existingId == null)
                {
                    cardRecordId = insertCard(card, status);
                    inserted++;
                }
                else
                {
                    updated += updateCard(existingId, card, status);
                    cardRecordId = existingId;
                }

                if (ENABLED_STATUS.equals(status))
                {
                    bound += bindStudentCard(card.getStuId(), cardId, cardRecordId, card);
                    cardNumberUpdated += updateStudentCardNumber(card.getStuId(), physicalCode);
                }
                else
                {
                    unbound += unbindStudentCard(card.getStuId(), cardId);
                    cardNumberUpdated += clearStudentCardNumberIfMatches(card.getStuId(), physicalCode);
                }
            }
            catch (Exception e)
            {
                skipped++;
                skippedItems.add(JSON.toJSONString(card) + " -> " + e.getMessage());
            }
        }

        AjaxResult result = AjaxResult.success("sync success");
        result.put("fetched", cards.size());
        result.put("inserted", inserted);
        result.put("updated", updated);
        result.put("bound", bound);
        result.put("unbound", unbound);
        result.put("cardNumberUpdated", cardNumberUpdated);
        result.put("skipped", skipped);
        result.put("skippedItems", skippedItems);
        return result;
    }

    private List<ExternalStudentCard> fetchExternalStudentCards(
        Long classId,
        Long stuId,
        HttpServletRequest request)
    {
        String responseText = signageHttpClient.get(
            buildStudentCardUrl(classId, stuId),
            request.getHeader("External-Authorization"),
            "student card");
        return parseExternalStudentCards(responseText);
    }

    private String buildStudentCardUrl(Long classId, Long stuId)
    {
        try
        {
            StringBuilder url = new StringBuilder(StringUtils.defaultIfBlank(
                signageProperties.getStudentCardUrl(),
                "http://localhost:81/dev-api/signageService/studentCard"));
            url.append("?classId=").append(URLEncoder.encode(String.valueOf(classId), StandardCharsets.UTF_8.name()));
            if (stuId != null)
            {
                url.append("&stuId=").append(URLEncoder.encode(String.valueOf(stuId), StandardCharsets.UTF_8.name()));
            }
            return url.toString();
        }
        catch (Exception e)
        {
            throw new ServiceException("Build external student card url failed: " + e.getMessage());
        }
    }

    private List<ExternalStudentCard> parseExternalStudentCards(String responseText)
    {
        JSONObject response = JSONObject.parseObject(responseText);
        if (response == null)
        {
            throw new ServiceException("External student card response is empty");
        }
        Integer code = response.getInteger("code");
        if (code == null || code != 200)
        {
            throw new ServiceException("External student card api failed: " + response.getString("msg"));
        }

        Object data = response.get("data");
        JSONArray rows;
        if (data instanceof JSONObject)
        {
            rows = ((JSONObject) data).getJSONArray("rows");
        }
        else if (data instanceof JSONArray)
        {
            rows = (JSONArray) data;
        }
        else
        {
            rows = new JSONArray();
        }
        return rows.toJavaList(ExternalStudentCard.class);
    }


    private String invalidReason(ExternalStudentCard card)
    {
        if (card == null)
        {
            return "null card";
        }
        if (card.getStuId() == null)
        {
            return "missing stuId";
        }
        if (card.getClassId() == null)
        {
            return "missing classId";
        }
        if (card.getCardId() == null && StringUtils.isBlank(card.getPhysicalCode()))
        {
            return "student has no card";
        }
        if (StringUtils.isBlank(card.getPhysicalCode()))
        {
            return "missing physicalCode";
        }
        return null;
    }

    private Long resolveCardDept(ExternalStudentCard card)
    {
        Long classDeptId = queryLong("select dept_id from bus_class where class_id = ? limit 1", card.getClassId());
        if (classDeptId != null)
        {
            return deptResolver.requireDept(classDeptId, "class has no dept_id, classId=" + card.getClassId());
        }

        Long campusDeptId = deptResolver.resolveMappedDeptByCampus(card.getCampus());
        if (campusDeptId != null)
        {
            return campusDeptId;
        }

        Long studentDeptId = queryLong("select dept_id from bus_student where student_id = ? limit 1", card.getStuId());
        if (studentDeptId != null)
        {
            return deptResolver.requireDept(studentDeptId, "student has no dept_id, stuId=" + card.getStuId());
        }

        throw new ServiceException("cannot resolve external student card dept, classId=" + card.getClassId()
            + ", stuId=" + card.getStuId() + ", campus=" + defaultIfBlank(card.getCampus(), ""));
    }

    private void ensureClass(Long classId, Long deptId)
    {
        Integer count = jdbcTemplate.queryForObject(
            "select count(1) from bus_class where class_id = ?",
            Integer.class,
            classId);
        if (count != null && count > 0)
        {
            Long existingDeptId = queryLong("select dept_id from bus_class where class_id = ? limit 1", classId);
            if (existingDeptId == null)
            {
                jdbcTemplate.update(
                    "update bus_class set dept_id = ?, update_by = ?, update_time = ? where class_id = ?",
                    deptId,
                    "external_sync",
                    DateUtils.getNowDate(),
                    classId);
            }
            else
            {
                jdbcTemplate.update(
                    "update bus_class set update_by = ?, update_time = ? where class_id = ?",
                    "external_sync",
                    DateUtils.getNowDate(),
                    classId);
            }
            return;
        }
        throw new ServiceException("class not found, please sync or maintain class first, classId=" + classId);
    }

    private void ensureStudent(ExternalStudentCard card, Long deptId)
    {
        Integer count = jdbcTemplate.queryForObject(
            "select count(1) from bus_student where student_id = ?",
            Integer.class,
            card.getStuId());
        if (count != null && count > 0)
        {
            jdbcTemplate.update(
                "update bus_student set student_name = coalesce(?, student_name), class_id = ?, seat_row = coalesce(?, seat_row), seat_col = coalesce(?, seat_col), seat_number = coalesce(?, seat_number), dept_id = ?, update_by = ?, update_time = ?, remark = ? where student_id = ?",
                defaultIfBlank(card.getStudentName(), null),
                card.getClassId(),
                null,
                null,
                defaultIfBlank(card.getSeatNumber(), null),
                deptId,
                "external_card_sync",
                DateUtils.getNowDate(),
                "updated by external student card sync",
                card.getStuId());
            return;
        }

        if (StringUtils.isBlank(card.getStudentName()))
        {
            throw new ServiceException("student not found and external card data missing studentName, stuId=" + card.getStuId());
        }

        jdbcTemplate.update(
            "insert into bus_student (student_id, student_name, class_id, seat_row, seat_col, seat_number, dept_id, create_by, create_time, remark) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            card.getStuId(),
            card.getStudentName().trim(),
            card.getClassId(),
            null,
            null,
            defaultIfBlank(card.getSeatNumber(), null),
            deptId,
            "external_sync",
            DateUtils.getNowDate(),
            "created by external student card sync");
    }

    private Long findExistingCardRecordId(ExternalStudentCard card)
    {
        if (card.getCardId() != null)
        {
            Long id = queryLong(
                "select card_record_id from bus_student_card where external_card_id = ? limit 1",
                card.getCardId());
            if (id != null)
            {
                return id;
            }
        }
        return queryLong(
            "select card_record_id from bus_student_card where student_id = ? and physical_code = ? limit 1",
            card.getStuId(),
            card.getPhysicalCode());
    }

    private Long insertCard(ExternalStudentCard card, String status)
    {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "insert into bus_student_card (external_card_id, student_id, class_id, student_name, seat_number, dept_detail, physical_code, campus, begin_time, end_time, dorm_room_id, status, source, create_by, create_time, remark) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                new String[] { "card_record_id" });
            ps.setObject(1, card.getCardId());
            ps.setObject(2, card.getStuId());
            ps.setObject(3, card.getClassId());
            ps.setObject(4, defaultIfBlank(card.getStudentName(), null));
            ps.setObject(5, defaultIfBlank(card.getSeatNumber(), null));
            ps.setObject(6, defaultIfBlank(card.getDeptDetail(), null));
            ps.setObject(7, card.getPhysicalCode().trim());
            ps.setObject(8, defaultIfBlank(card.getCampus(), null));
            ps.setObject(9, toTimestamp(parseDate(card.getBeginTime())));
            ps.setObject(10, toTimestamp(parseDate(card.getEndTime())));
            ps.setObject(11, defaultIfBlank(card.getRoomId(), null));
            ps.setObject(12, status);
            ps.setObject(13, SOURCE);
            ps.setObject(14, "external_sync");
            ps.setObject(15, DateUtils.getNowDate());
            ps.setObject(16, buildRemark(card));
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    private int updateCard(Long cardRecordId, ExternalStudentCard card, String status)
    {
        return jdbcTemplate.update(
            "update bus_student_card set external_card_id = ?, student_id = ?, class_id = ?, student_name = ?, seat_number = ?, dept_detail = ?, physical_code = ?, campus = ?, begin_time = ?, end_time = ?, dorm_room_id = ?, status = ?, source = ?, update_by = ?, update_time = ?, remark = ? where card_record_id = ?",
            card.getCardId(),
            card.getStuId(),
            card.getClassId(),
            defaultIfBlank(card.getStudentName(), null),
            defaultIfBlank(card.getSeatNumber(), null),
            defaultIfBlank(card.getDeptDetail(), null),
            card.getPhysicalCode().trim(),
            defaultIfBlank(card.getCampus(), null),
            toTimestamp(parseDate(card.getBeginTime())),
            toTimestamp(parseDate(card.getEndTime())),
            defaultIfBlank(card.getRoomId(), null),
            status,
            SOURCE,
            "external_sync",
            DateUtils.getNowDate(),
            buildRemark(card),
            cardRecordId);
    }

    private Long ensureCard(ExternalStudentCard card, String status)
    {
        String physicalCode = card.getPhysicalCode().trim();
        Long cardIdByExternalId = card.getCardId() == null ? null : queryLong(
            "select card_id from bus_card where external_card_id = ? limit 1",
            card.getCardId());
        Long cardIdByPhysicalCode = queryLong(
            "select card_id from bus_card where physical_code = ? limit 1",
            physicalCode);

        if (cardIdByExternalId != null && cardIdByPhysicalCode != null && !cardIdByExternalId.equals(cardIdByPhysicalCode))
        {
            throw new ServiceException("card conflict, externalCardId=" + card.getCardId()
                + " already maps to cardId=" + cardIdByExternalId
                + ", physicalCode=" + physicalCode + " already maps to cardId=" + cardIdByPhysicalCode);
        }

        Long cardId = cardIdByExternalId != null ? cardIdByExternalId : cardIdByPhysicalCode;
        if (cardId != null)
        {
            jdbcTemplate.update(
                "update bus_card set external_card_id = coalesce(?, external_card_id), physical_code = ?, campus = ?, begin_time = ?, end_time = ?, dorm_room_id = ?, status = ?, source = ?, update_by = ?, update_time = ?, remark = ? where card_id = ?",
                card.getCardId(),
                physicalCode,
                defaultIfBlank(card.getCampus(), null),
                toTimestamp(parseDate(card.getBeginTime())),
                toTimestamp(parseDate(card.getEndTime())),
                defaultIfBlank(card.getRoomId(), null),
                status,
                SOURCE,
                "external_sync",
                DateUtils.getNowDate(),
                buildRemark(card),
                cardId);
            return cardId;
        }

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "insert into bus_card (external_card_id, physical_code, campus, begin_time, end_time, dorm_room_id, status, source, create_by, create_time, remark) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                new String[] { "card_id" });
            ps.setObject(1, card.getCardId());
            ps.setObject(2, physicalCode);
            ps.setObject(3, defaultIfBlank(card.getCampus(), null));
            ps.setObject(4, toTimestamp(parseDate(card.getBeginTime())));
            ps.setObject(5, toTimestamp(parseDate(card.getEndTime())));
            ps.setObject(6, defaultIfBlank(card.getRoomId(), null));
            ps.setObject(7, status);
            ps.setObject(8, SOURCE);
            ps.setObject(9, "external_sync");
            ps.setObject(10, DateUtils.getNowDate());
            ps.setObject(11, buildRemark(card));
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    private int bindStudentCard(Long studentId, Long cardId, Long cardRecordId, ExternalStudentCard card)
    {
        Long activeCardStudentId = queryLong(
            "select student_id from bus_student_card_rel where card_id = ? and bind_status = ? limit 1",
            cardId,
            ENABLED_STATUS);
        if (activeCardStudentId != null && !activeCardStudentId.equals(studentId))
        {
            throw new ServiceException("card already bound to another student, cardId=" + cardId
                + ", existingStudentId=" + activeCardStudentId + ", targetStudentId=" + studentId);
        }

        Long activeStudentCardId = queryLong(
            "select card_id from bus_student_card_rel where student_id = ? and bind_status = ? limit 1",
            studentId,
            ENABLED_STATUS);
        if (activeStudentCardId != null && !activeStudentCardId.equals(cardId))
        {
            jdbcTemplate.update(
                "update bus_student_card_rel set bind_status = ?, unbind_time = coalesce(unbind_time, ?), update_by = ?, update_time = ?, remark = ? where student_id = ? and bind_status = ?",
                DISABLED_STATUS,
                DateUtils.getNowDate(),
                "external_sync",
                DateUtils.getNowDate(),
                "disabled by newer external card binding",
                studentId,
                ENABLED_STATUS);
        }

        Long relId = queryLong(
            "select rel_id from bus_student_card_rel where student_id = ? and card_id = ? limit 1",
            studentId,
            cardId);
        if (relId != null)
        {
            return jdbcTemplate.update(
                "update bus_student_card_rel set card_record_id = ?, bind_status = ?, bind_time = coalesce(bind_time, ?), unbind_time = null, source = ?, update_by = ?, update_time = ?, remark = ? where rel_id = ?",
                cardRecordId,
                ENABLED_STATUS,
                toTimestamp(parseDate(card.getBeginTime())),
                SOURCE,
                "external_sync",
                DateUtils.getNowDate(),
                buildRemark(card),
                relId);
        }

        return jdbcTemplate.update(
            "insert into bus_student_card_rel (student_id, card_id, card_record_id, bind_status, bind_time, source, create_by, create_time, remark) values (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            studentId,
            cardId,
            cardRecordId,
            ENABLED_STATUS,
            toTimestamp(parseDate(card.getBeginTime())),
            SOURCE,
            "external_sync",
            DateUtils.getNowDate(),
            buildRemark(card));
    }

    private int unbindStudentCard(Long studentId, Long cardId)
    {
        return jdbcTemplate.update(
            "update bus_student_card_rel set bind_status = ?, unbind_time = coalesce(unbind_time, ?), update_by = ?, update_time = ?, remark = ? where student_id = ? and card_id = ? and bind_status = ?",
            DISABLED_STATUS,
            DateUtils.getNowDate(),
            "external_sync",
            DateUtils.getNowDate(),
            "disabled by external card status",
            studentId,
            cardId,
            ENABLED_STATUS);
    }

    private int updateStudentCardNumber(Long studentId, String physicalCode)
    {
        return jdbcTemplate.update(
            "update bus_student set card_number = ?, update_by = ?, update_time = ? where student_id = ?",
            physicalCode,
            "external_card_sync",
            DateUtils.getNowDate(),
            studentId);
    }

    private int clearStudentCardNumberIfMatches(Long studentId, String physicalCode)
    {
        Long activeCardCount = queryLong(
            "select count(1) from bus_student_card_rel where student_id = ? and bind_status = ?",
            studentId,
            ENABLED_STATUS);
        if (activeCardCount != null && activeCardCount > 0)
        {
            return 0;
        }
        return jdbcTemplate.update(
            "update bus_student set card_number = null, update_by = ?, update_time = ? where student_id = ? and card_number = ?",
            "external_card_sync",
            DateUtils.getNowDate(),
            studentId,
            physicalCode);
    }

    private boolean isCurrentlyEffective(ExternalStudentCard card)
    {
        Date now = DateUtils.getNowDate();
        Date beginTime = parseDate(card.getBeginTime());
        Date endTime = parseDate(card.getEndTime());
        return (beginTime == null || !beginTime.after(now))
            && (endTime == null || !endTime.before(now));
    }

    private Long queryLong(String sql, Object... args)
    {
        try
        {
            return jdbcTemplate.queryForObject(sql, Long.class, args);
        }
        catch (EmptyResultDataAccessException e)
        {
            return null;
        }
    }

    private Date parseDate(String value)
    {
        if (StringUtils.isBlank(value))
        {
            return null;
        }
        String text = value.trim();
        String[] patterns = new String[] {
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd"
        };
        for (String pattern : patterns)
        {
            try
            {
                return new SimpleDateFormat(pattern).parse(text);
            }
            catch (ParseException ignored)
            {
            }
        }
        throw new ServiceException("Unsupported student card time: " + value);
    }

    private Timestamp toTimestamp(Date date)
    {
        return date == null ? null : new Timestamp(date.getTime());
    }

    private String buildRemark(ExternalStudentCard card)
    {
        StringBuilder remark = new StringBuilder();
        remark.append("externalCardId=").append(card.getCardId());
        remark.append(", source=").append(SOURCE);
        return remark.toString();
    }

    private String defaultIfBlank(String value, String defaultValue)
    {
        return StringUtils.isBlank(value) ? defaultValue : value.trim();
    }

    private boolean sameLong(Long left, Long right)
    {
        return left == null ? right == null : left.equals(right);
    }

    private void syncStudentCourseBindings(Long studentId)
    {
        if (studentId == null)
        {
            return;
        }
        busCourseMapper.insertCourseStudentsForNewClassStudent(studentId);
        busCourseMapper.insertCourseStudentsForNewGroupStudent(studentId);
        busCourseMapper.updateCourseStudentSnapshotFromStudent(studentId);
        busCourseMapper.insertMissingAttendanceByStudentId(studentId);
        busCourseMapper.updateAttendanceSeatFromCourseStudentByStudentId(studentId);
    }

    public static class ExternalStudentCard
    {
        private Long stuId;
        private Long classId;
        private String studentName;
        private String seatNumber;
        private String deptDetail;
        private Long cardId;
        private String physicalCode;
        private String campus;
        private String beginTime;
        private String endTime;
        private String roomId;

        public Long getStuId() { return stuId; }
        public void setStuId(Long stuId) { this.stuId = stuId; }

        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }

        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }

        public String getSeatNumber() { return seatNumber; }
        public void setSeatNumber(String seatNumber) { this.seatNumber = seatNumber; }

        public String getDeptDetail() { return deptDetail; }
        public void setDeptDetail(String deptDetail) { this.deptDetail = deptDetail; }

        public Long getCardId() { return cardId; }
        public void setCardId(Long cardId) { this.cardId = cardId; }

        public String getPhysicalCode() { return physicalCode; }
        public void setPhysicalCode(String physicalCode) { this.physicalCode = physicalCode; }

        public String getCampus() { return campus; }
        public void setCampus(String campus) { this.campus = campus; }

        public String getBeginTime() { return beginTime; }
        public void setBeginTime(String beginTime) { this.beginTime = beginTime; }

        public String getEndTime() { return endTime; }
        public void setEndTime(String endTime) { this.endTime = endTime; }

        public String getRoomId() { return roomId; }
        public void setRoomId(String roomId) { this.roomId = roomId; }
    }
}
