package com.ruoyi.projects.controller;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.domain.BusClass;
import com.ruoyi.projects.domain.BusCourse;
import com.ruoyi.projects.domain.BusRoom;
import com.ruoyi.projects.domain.BusStudent;
import com.ruoyi.projects.mapper.BusClassMapper;
import com.ruoyi.projects.mapper.BusCourseMapper;
import com.ruoyi.projects.mapper.BusRoomMapper;
import com.ruoyi.projects.mapper.BusStudentMapper;
import com.ruoyi.projects.service.ExternalSignageHttpClient;
import com.ruoyi.projects.service.ExternalSignageProperties;
import com.ruoyi.projects.service.ExternalSignageDeptResolver;
import com.ruoyi.projects.util.SeatPositionUtils;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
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
public class ExternalStudentSeatSyncController
{
    private static final String EXTERNAL_ROOM_CODE_PREFIX = "EXT-";

    @Autowired
    private BusStudentMapper busStudentMapper;

    @Autowired
    private BusClassMapper busClassMapper;

    @Autowired
    private BusCourseMapper busCourseMapper;

    @Autowired
    private BusRoomMapper busRoomMapper;

    @Autowired
    private ExternalSignageDeptResolver deptResolver;

    @Autowired
    private ExternalSignageProperties signageProperties;

    @Autowired
    private ExternalSignageHttpClient signageHttpClient;

    @PreAuthorize("@ss.hasAnyPermi('projects:student:list,projects:student:add,projects:student:edit')")
    @GetMapping("/studentSeat/fetch")
    public AjaxResult fetch(
        @RequestParam("classroomId") Long classroomId,
        @RequestParam("classId") Long classId,
        HttpServletRequest request)
    {
        List<ExternalStudentSeat> seats = fetchExternalStudentSeats(classroomId, classId, request);
        return previewResult(seats, classId);
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:student:add,projects:student:edit')")
    @PostMapping("/studentSeat/sync")
    @Transactional
    public AjaxResult sync(
        @RequestParam("classroomId") Long classroomId,
        @RequestParam("classId") Long classId,
        HttpServletRequest request)
    {
        List<ExternalStudentSeat> seats = fetchExternalStudentSeats(classroomId, classId, request);
        return syncStudentSeats(seats, classroomId, classId);
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:student:add,projects:student:edit')")
    @PostMapping("/studentSeat/syncByClass")
    @Transactional
    public AjaxResult syncByClass(@RequestParam("classId") Long classId, HttpServletRequest request)
    {
        List<Long> classroomIds = resolveExternalClassroomIdsByClass(classId);
        AjaxResult result = syncStudentSeatsByClassrooms(classroomIds, classId, request);
        result.put("classroomIds", classroomIds);
        result.put("classId", classId);
        return result;
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:student:list,projects:student:add,projects:student:edit')")
    @PostMapping("/dev/studentSeat/preview")
    public AjaxResult previewFromBody(
        @RequestParam(value = "classroomId", required = false) Long classroomId,
        @RequestParam(value = "classId", required = false) Long classId,
        @RequestBody String responseText)
    {
        AjaxResult result = previewResult(parseExternalStudentSeats(responseText), classId);
        result.put("classroomId", classroomId);
        result.put("classId", classId);
        return result;
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:student:add,projects:student:edit')")
    @PostMapping("/dev/studentSeat/import")
    @Transactional
    public AjaxResult importFromBody(
        @RequestParam(value = "classroomId", required = false) Long classroomId,
        @RequestParam(value = "classId", required = false) Long classId,
        @RequestBody String responseText)
    {
        AjaxResult result = syncStudentSeats(parseExternalStudentSeats(responseText), classroomId, classId);
        result.put("classroomId", classroomId);
        result.put("classId", classId);
        return result;
    }

    private AjaxResult previewResult(List<ExternalStudentSeat> seats, Long requestClassId)
    {
        List<BusStudent> rows = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        int emptySeatCount = 0;
        if (seats != null)
        {
            for (ExternalStudentSeat seat : seats)
            {
                try
                {
                    if (isCanceledSeat(seat))
                    {
                        continue;
                    }
                    if (isEmptySeatEntry(seat))
                    {
                        validateEmptySeatEntry(seat, requestClassId);
                        emptySeatCount++;
                        continue;
                    }
                    String invalidReason = invalidReason(seat, requestClassId);
                    if (invalidReason != null)
                    {
                        warnings.add(invalidReason + ": " + JSON.toJSONString(seat));
                        continue;
                    }
                    rows.add(buildStudent(seat, resolveClassId(seat, requestClassId), null, false));
                }
                catch (Exception e)
                {
                    warnings.add(JSON.toJSONString(seat) + " -> " + e.getMessage());
                }
            }
        }
        AjaxResult result = AjaxResult.success("preview success");
        result.put("fetched", seats == null ? 0 : seats.size());
        result.put("count", rows.size());
        result.put("emptySeatCount", emptySeatCount);
        result.put("rows", rows);
        result.put("warnings", warnings);
        return result;
    }

    private AjaxResult syncStudentSeats(List<ExternalStudentSeat> seats, Long classroomId, Long requestClassId)
    {
        int inserted = 0;
        int updated = 0;
        int unbound = 0;
        int emptySeatCleared = 0;
        int skipped = 0;
        List<String> skippedItems = new ArrayList<>();

        if (seats == null)
        {
            seats = new ArrayList<>();
        }

        for (ExternalStudentSeat seat : seats)
        {
            try
            {
                if (isCanceledSeat(seat))
                {
                    unbound += cleanupCanceledSeatBindings(seat, classroomId, requestClassId);
                    continue;
                }
                if (isEmptySeatEntry(seat))
                {
                    emptySeatCleared += cleanupEmptySeatBindings(seat, classroomId, requestClassId);
                    continue;
                }
                String invalidReason = invalidReason(seat, requestClassId);
                if (invalidReason != null)
                {
                    skipped++;
                    skippedItems.add(invalidReason + ": " + (seat == null ? "null seat" : JSON.toJSONString(seat)));
                    continue;
                }

                Long classId = resolveClassId(seat, requestClassId);
                Long deptId = resolveStudentDept(classId, classroomId, seat);
                Long effectiveDeptId = ensureClass(classId, deptId);
                BusStudent existing = busStudentMapper.selectBusStudentByStudentId(seat.getStuId());
                BusStudent student = buildStudent(seat, classId, existing, true);

                if (existing == null)
                {
                    student.setDeptId(effectiveDeptId);
                    student.setCreateBy("external_sync");
                    student.setCreateTime(DateUtils.getNowDate());
                    inserted += busStudentMapper.insertBusStudent(student);
                }
                else
                {
                    student.setStudentId(existing.getStudentId());
                    student.setDeptId(effectiveDeptId);
                    student.setUpdateBy("external_sync");
                    student.setUpdateTime(DateUtils.getNowDate());
                    updated += busStudentMapper.updateBusStudent(student);
                }
                syncStudentCourseBindings(seat, classroomId, classId);
            }
            catch (Exception e)
            {
                skipped++;
                skippedItems.add(JSON.toJSONString(seat) + " -> " + e.getMessage());
            }
        }

        AjaxResult result = AjaxResult.success("sync success");
        result.put("fetched", seats.size());
        result.put("inserted", inserted);
        result.put("updated", updated);
        result.put("unbound", unbound);
        result.put("emptySeatCleared", emptySeatCleared);
        result.put("skipped", skipped);
        result.put("skippedItems", skippedItems);
        return result;
    }

    private AjaxResult syncStudentSeatsByClassrooms(List<Long> classroomIds, Long classId, HttpServletRequest request)
    {
        int fetched = 0;
        int inserted = 0;
        int updated = 0;
        int unbound = 0;
        int emptySeatCleared = 0;
        int skipped = 0;
        List<String> skippedItems = new ArrayList<>();

        if (classroomIds == null)
        {
            classroomIds = new ArrayList<>();
        }

        for (Long classroomId : classroomIds)
        {
            List<ExternalStudentSeat> seats = fetchExternalStudentSeats(classroomId, classId, request);
            AjaxResult partial = syncStudentSeats(seats, classroomId, classId);
            fetched += toInt(partial.get("fetched"));
            inserted += toInt(partial.get("inserted"));
            updated += toInt(partial.get("updated"));
            unbound += toInt(partial.get("unbound"));
            emptySeatCleared += toInt(partial.get("emptySeatCleared"));
            skipped += toInt(partial.get("skipped"));
            appendMessages(skippedItems, partial.get("skippedItems"), classroomId);
        }

        AjaxResult result = AjaxResult.success("sync success");
        result.put("fetched", fetched);
        result.put("inserted", inserted);
        result.put("updated", updated);
        result.put("unbound", unbound);
        result.put("emptySeatCleared", emptySeatCleared);
        result.put("skipped", skipped);
        result.put("skippedItems", skippedItems);
        return result;
    }

    private List<ExternalStudentSeat> fetchExternalStudentSeats(
        Long classroomId,
        Long classId,
        HttpServletRequest request)
    {
        String url = buildStudentSeatUrl(classroomId, classId);
        String responseText = signageHttpClient.get(url, request.getHeader("External-Authorization"), "student seat");
        return parseExternalStudentSeats(responseText);
    }

    private List<Long> resolveExternalClassroomIdsByClass(Long classId)
    {
        if (classId == null)
        {
            throw new ServiceException("classId is required");
        }

        BusCourse query = new BusCourse();
        query.setClassId(classId);
        List<BusCourse> courses = busCourseMapper.selectBusCourseList(query);
        if (courses == null || courses.isEmpty())
        {
            throw new ServiceException("No course found for classId=" + classId + ", cannot infer external classroomId");
        }

        Date now = DateUtils.getNowDate();
        Set<Long> classroomIds = new LinkedHashSet<>();
        for (BusCourse course : courses)
        {
            if (!isEffectiveExternalCourse(course, now))
            {
                continue;
            }
            if (course == null || course.getRoomId() == null)
            {
                continue;
            }
            BusRoom room = busRoomMapper.selectBusRoomByRoomId(course.getRoomId());
            Long classroomId = parseExternalClassroomId(room);
            if (classroomId != null)
            {
                classroomIds.add(classroomId);
            }
        }
        if (classroomIds.isEmpty())
        {
            for (BusCourse course : courses)
            {
                if (course == null || course.getRoomId() == null)
                {
                    continue;
                }
                BusRoom room = busRoomMapper.selectBusRoomByRoomId(course.getRoomId());
                Long classroomId = parseExternalClassroomId(room);
                if (classroomId != null)
                {
                    classroomIds.add(classroomId);
                }
            }
        }
        if (classroomIds.isEmpty())
        {
            throw new ServiceException("No external classroom roomCode found for classId=" + classId);
        }
        return new ArrayList<>(classroomIds);
    }

    private boolean isEffectiveExternalCourse(BusCourse course, Date now)
    {
        if (course == null || course.getRoomId() == null)
        {
            return false;
        }
        if (StringUtils.isNotBlank(course.getStatus()) && !"1".equals(course.getStatus()))
        {
            return false;
        }
        if (course.getEndTime() != null && now != null && course.getEndTime().before(now))
        {
            return false;
        }
        String remark = course.getRemark();
        return StringUtils.contains(remark, "externalCourseId=")
            || StringUtils.contains(remark, "externalScheduleId=");
    }

    private Long parseExternalClassroomId(BusRoom room)
    {
        if (room == null || StringUtils.isBlank(room.getRoomCode()))
        {
            return null;
        }
        String roomCode = room.getRoomCode().trim();
        if (!roomCode.startsWith(EXTERNAL_ROOM_CODE_PREFIX))
        {
            return null;
        }
        try
        {
            return Long.valueOf(roomCode.substring(EXTERNAL_ROOM_CODE_PREFIX.length()));
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    private String buildStudentSeatUrl(Long classroomId, Long classId)
    {
        try
        {
            return StringUtils.defaultIfBlank(signageProperties.getStudentSeatUrl(),
                    "http://localhost:81/dev-api/signageService/studentInClassroom")
                + "?classroomId=" + URLEncoder.encode(String.valueOf(classroomId), StandardCharsets.UTF_8.name())
                + "&classId=" + URLEncoder.encode(String.valueOf(classId), StandardCharsets.UTF_8.name());
        }
        catch (Exception e)
        {
            throw new ServiceException("Build external student seat url failed: " + e.getMessage());
        }
    }

    private List<ExternalStudentSeat> parseExternalStudentSeats(String responseText)
    {
        JSONObject response = JSONObject.parseObject(responseText);
        if (response == null)
        {
            throw new ServiceException("External student seat response is empty");
        }
        Integer code = response.getInteger("code");
        if (code == null || code != 200)
        {
            throw new ServiceException("External student seat api failed: " + response.getString("msg"));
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
        return rows.toJavaList(ExternalStudentSeat.class);
    }


    private String invalidReason(ExternalStudentSeat seat, Long requestClassId)
    {
        if (seat == null)
        {
            return "null seat";
        }
        if (seat.getStuId() == null)
        {
            return "missing stuId";
        }
        if (StringUtils.isBlank(seat.getStudentName()))
        {
            return "missing studentName";
        }
        if (resolveClassId(seat, requestClassId) == null)
        {
            return "missing classId";
        }
        return null;
    }

    private boolean isCanceledSeat(ExternalStudentSeat seat)
    {
        return seat != null && seat.getCanceled() != null && seat.getCanceled() == 1;
    }

    private boolean isEmptySeatEntry(ExternalStudentSeat seat)
    {
        return seat != null
            && hasSeatGridPosition(seat)
            && seat.getStuId() == null
            && StringUtils.isBlank(seat.getStudentName());
    }

    private boolean hasSeatGridPosition(ExternalStudentSeat seat)
    {
        return seat != null && seat.getRowIndex() != null && seat.getColIndex() != null;
    }

    private void validateEmptySeatEntry(ExternalStudentSeat seat, Long requestClassId)
    {
        if (seat == null)
        {
            throw new ServiceException("empty seat row is null");
        }
        if (!hasSeatGridPosition(seat))
        {
            throw new ServiceException("empty seat is missing rowIndex or colIndex");
        }
        SeatPositionUtils.normalizeSeatPosition(toInteger(seat.getRowIndex()), toInteger(seat.getColIndex()), resolveSeatNumber(seat));
        if (resolveClassId(seat, requestClassId) == null)
        {
            throw new ServiceException("empty seat is missing classId");
        }
    }

    private Long resolveClassId(ExternalStudentSeat seat, Long requestClassId)
    {
        return seat != null && seat.getClassId() != null ? seat.getClassId() : requestClassId;
    }

    private Long resolveStudentDept(Long classId, Long classroomId, ExternalStudentSeat seat)
    {
        BusClass existingClass = classId == null ? null : busClassMapper.selectBusClassByClassId(classId);
        if (existingClass != null && existingClass.getDeptId() != null)
        {
            return deptResolver.requireDept(existingClass.getDeptId(), "class has no dept_id, classId=" + classId);
        }

        BusRoom room = classroomId == null ? null : findRoomByExternalClassroomId(classroomId);
        if (room != null && room.getDeptId() != null)
        {
            return deptResolver.requireDept(room.getDeptId(), "room has no dept_id, classroomId=" + classroomId);
        }

        throw new ServiceException("cannot resolve external student dept, classroomId=" + classroomId
            + ", classId=" + classId + ", stuId=" + (seat == null ? null : seat.getStuId()));
    }

    private BusRoom findRoomByExternalClassroomId(Long classroomId)
    {
        BusRoom query = new BusRoom();
        query.setRoomCode(EXTERNAL_ROOM_CODE_PREFIX + classroomId);
        List<BusRoom> rooms = busRoomMapper.selectBusRoomList(query);
        if (rooms == null || rooms.isEmpty())
        {
            return null;
        }
        return rooms.get(0);
    }

    private Long ensureClass(Long classId, Long deptId)
    {
        BusClass existing = busClassMapper.selectBusClassByClassId(classId);
        if (existing != null)
        {
            if (existing.getDeptId() == null && deptId != null)
            {
                BusClass update = new BusClass();
                update.setClassId(classId);
                update.setDeptId(deptId);
                update.setUpdateBy("external_sync");
                update.setUpdateTime(DateUtils.getNowDate());
                busClassMapper.updateBusClass(update);
                return deptId;
            }
            return existing.getDeptId() == null ? deptId : existing.getDeptId();
        }

        throw new ServiceException("班级不存在，请先同步或维护班级，classId=" + classId);
    }

    private BusStudent buildStudent(ExternalStudentSeat seat, Long classId, BusStudent existing, boolean forSave)
    {
        BusStudent student = new BusStudent();
        student.setStudentId(seat.getStuId());
        student.setStudentName(seat.getStudentName().trim());
        student.setClassId(classId);
        SeatPositionUtils.SeatPosition seatPosition = SeatPositionUtils.normalizeSeatPosition(
            toInteger(seat.getRowIndex()),
            toInteger(seat.getColIndex()),
            resolveSeatNumber(seat));
        student.setSeatRow(seatPosition.getSeatRow());
        student.setSeatCol(seatPosition.getSeatCol());
        student.setSeatNumber(seatPosition.getSeatNumber());
        student.setRemark(buildRemark(seat));

        if (forSave && existing != null && sameLong(existing.getClassId(), classId))
        {
            student.setGroupId(existing.getGroupId());
        }
        return student;
    }

    private Integer toInteger(Long value)
    {
        if (value == null)
        {
            return null;
        }
        if (value > Integer.MAX_VALUE || value < Integer.MIN_VALUE)
        {
            throw new ServiceException("seat index out of range: " + value);
        }
        return value.intValue();
    }

    private String resolveSeatNumber(ExternalStudentSeat seat)
    {
        if (StringUtils.isNotBlank(seat.getSeatNumber()))
        {
            return seat.getSeatNumber().trim();
        }
        if (StringUtils.isNotBlank(seat.getSeat()))
        {
            return seat.getSeat().trim();
        }
        return null;
    }

    private String buildRemark(ExternalStudentSeat seat)
    {
        StringBuilder remark = new StringBuilder();
        remark.append("externalStuId=").append(seat.getStuId());
        remark.append(", seat=").append(defaultIfBlank(seat.getSeat(), ""));
        remark.append(", zoneId=").append(seat.getZoneId());
        remark.append(", deptDetail=").append(defaultIfBlank(seat.getDeptDetail(), ""));
        remark.append(", job=").append(defaultIfBlank(seat.getJob(), ""));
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

    private boolean sameText(String left, String right)
    {
        String leftText = left == null ? "" : left.trim();
        String rightText = right == null ? "" : right.trim();
        return leftText.equals(rightText);
    }

    private void syncStudentCourseBindings(ExternalStudentSeat seat, Long classroomId, Long classId)
    {
        if (seat == null || seat.getStuId() == null || classId == null || classroomId == null)
        {
            return;
        }
        busCourseMapper.insertCourseStudentsForNewClassStudent(seat.getStuId());
        busCourseMapper.insertCourseStudentsForNewGroupStudent(seat.getStuId());
        busCourseMapper.insertCourseStudentsForExternalSeat(seat.getStuId(), classId, classroomId);
        busCourseMapper.updateCourseStudentSnapshotFromStudent(seat.getStuId());
        busCourseMapper.insertMissingAttendanceByStudentId(seat.getStuId());
        busCourseMapper.updateAttendanceSeatFromCourseStudentByStudentId(seat.getStuId());
    }

    private int cleanupCanceledSeatBindings(ExternalStudentSeat seat, Long classroomId, Long requestClassId)
    {
        Long classId = resolveClassId(seat, requestClassId);
        if (seat == null || seat.getStuId() == null || classId == null || classroomId == null)
        {
            return 0;
        }
        busCourseMapper.deleteExternalSeatAttendanceByStudentClassroom(seat.getStuId(), classId, classroomId);
        return busCourseMapper.deleteExternalSeatCourseStudentsByStudentClassroom(seat.getStuId(), classId, classroomId);
    }

    private int cleanupEmptySeatBindings(ExternalStudentSeat seat, Long classroomId, Long requestClassId)
    {
        validateEmptySeatEntry(seat, requestClassId);
        if (classroomId == null)
        {
            throw new ServiceException("empty seat cleanup requires classroomId");
        }
        Long classId = resolveClassId(seat, requestClassId);
        Integer seatRow = toInteger(seat.getRowIndex());
        Integer seatCol = toInteger(seat.getColIndex());
        busCourseMapper.deleteExternalSeatAttendanceByPosition(classId, classroomId, seatRow, seatCol);
        return busCourseMapper.deleteExternalSeatCourseStudentsByPosition(classId, classroomId, seatRow, seatCol);
    }

    private int toInt(Object value)
    {
        if (value instanceof Number)
        {
            return ((Number) value).intValue();
        }
        if (value == null)
        {
            return 0;
        }
        try
        {
            return Integer.parseInt(String.valueOf(value));
        }
        catch (NumberFormatException e)
        {
            return 0;
        }
    }

    private void appendMessages(List<String> target, Object source, Long classroomId)
    {
        if (!(source instanceof List<?>))
        {
            return;
        }
        for (Object item : (List<?>) source)
        {
            target.add("classroomId=" + classroomId + " -> " + String.valueOf(item));
        }
    }

    public static class ExternalStudentSeat
    {
        private Long rowIndex;
        private Long colIndex;
        private String seat;
        private Integer canceled;
        private Long zoneId;
        private Long stuId;
        private String studentName;
        private String seatNumber;
        private String deptDetail;
        private String job;
        private Long classId;

        public Long getRowIndex() { return rowIndex; }
        public void setRowIndex(Long rowIndex) { this.rowIndex = rowIndex; }

        public Long getColIndex() { return colIndex; }
        public void setColIndex(Long colIndex) { this.colIndex = colIndex; }

        public String getSeat() { return seat; }
        public void setSeat(String seat) { this.seat = seat; }

        public Integer getCanceled() { return canceled; }
        public void setCanceled(Integer canceled) { this.canceled = canceled; }

        public Long getZoneId() { return zoneId; }
        public void setZoneId(Long zoneId) { this.zoneId = zoneId; }

        public Long getStuId() { return stuId; }
        public void setStuId(Long stuId) { this.stuId = stuId; }

        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }

        public String getSeatNumber() { return seatNumber; }
        public void setSeatNumber(String seatNumber) { this.seatNumber = seatNumber; }

        public String getDeptDetail() { return deptDetail; }
        public void setDeptDetail(String deptDetail) { this.deptDetail = deptDetail; }

        public String getJob() { return job; }
        public void setJob(String job) { this.job = job; }

        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
    }
}
