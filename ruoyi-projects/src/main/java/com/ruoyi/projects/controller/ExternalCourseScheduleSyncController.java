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
import com.ruoyi.projects.domain.BusTeacher;
import com.ruoyi.projects.mapper.BusClassMapper;
import com.ruoyi.projects.mapper.BusCourseMapper;
import com.ruoyi.projects.mapper.BusRoomMapper;
import com.ruoyi.projects.mapper.BusTeacherMapper;
import com.ruoyi.projects.service.IBusCourseService;
import com.ruoyi.projects.service.ExternalSignageHttpClient;
import com.ruoyi.projects.service.ExternalSignageProperties;
import com.ruoyi.projects.service.ExternalSignageDeptResolver;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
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
public class ExternalCourseScheduleSyncController
{
    private static final String ENABLED_STATUS = "1";
    private static final String TEACH_MODE_CLASS = "CLASS";
    private static final String EXTERNAL_ROOM_CODE_PREFIX = "EXT-";

    @Autowired
    private BusCourseMapper busCourseMapper;

    @Autowired
    private IBusCourseService busCourseService;

    @Autowired
    private BusRoomMapper busRoomMapper;

    @Autowired
    private BusClassMapper busClassMapper;

    @Autowired
    private BusTeacherMapper busTeacherMapper;

    @Autowired
    private ExternalSignageDeptResolver deptResolver;

    @Autowired
    private ExternalSignageProperties signageProperties;

    @Autowired
    private ExternalSignageHttpClient signageHttpClient;

    @PreAuthorize("@ss.hasAnyPermi('projects:course:list,projects:course:add,projects:course:edit')")
    @GetMapping("/courseSchedule/fetch")
    public AjaxResult fetch(
        @RequestParam("beginDate") String beginDate,
        @RequestParam("endDate") String endDate,
        @RequestParam("classroomId") Long classroomId,
        HttpServletRequest request)
    {
        List<ExternalCourseSchedule> schedules = fetchExternalSchedules(beginDate, endDate, classroomId, request);
        return previewResult(schedules);
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:course:add,projects:course:edit')")
    @PostMapping("/courseSchedule/sync")
    @Transactional
    public AjaxResult sync(
        @RequestParam("beginDate") String beginDate,
        @RequestParam("endDate") String endDate,
        @RequestParam("classroomId") Long classroomId,
        HttpServletRequest request)
    {
        List<ExternalCourseSchedule> schedules = fetchExternalSchedules(beginDate, endDate, classroomId, request);
        return syncSchedules(schedules);
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:course:list,projects:course:add,projects:course:edit')")
    @PostMapping("/dev/courseSchedule/preview")
    public AjaxResult previewFromBody(@RequestBody String responseText)
    {
        return previewResult(parseExternalSchedules(responseText));
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:course:add,projects:course:edit')")
    @PostMapping("/dev/courseSchedule/import")
    @Transactional
    public AjaxResult importFromBody(@RequestBody String responseText)
    {
        return syncSchedules(parseExternalSchedules(responseText));
    }

    private AjaxResult previewResult(List<ExternalCourseSchedule> schedules)
    {
        List<MergedExternalCourseSchedule> mergedSchedules = mergeSchedules(schedules);
        List<BusCourse> rows = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        if (mergedSchedules != null)
        {
            for (MergedExternalCourseSchedule merged : mergedSchedules)
            {
                try
                {
                    rows.add(buildCourse(merged, null, null, null, false));
                }
                catch (Exception e)
                {
                    warnings.add(JSON.toJSONString(merged.getSchedules()) + " -> " + e.getMessage());
                }
            }
        }
        AjaxResult result = AjaxResult.success("preview success");
        result.put("count", rows.size());
        result.put("fetched", schedules == null ? 0 : schedules.size());
        result.put("merged", mergedSchedules == null ? 0 : mergedSchedules.size());
        result.put("rows", rows);
        result.put("warnings", warnings);
        return result;
    }

    private AjaxResult syncSchedules(List<ExternalCourseSchedule> schedules)
    {
        List<MergedExternalCourseSchedule> mergedSchedules = mergeSchedules(schedules);
        int inserted = 0;
        int updated = 0;
        int skipped = 0;
        List<String> skippedItems = new ArrayList<>();
        List<JSONObject> classRooms = new ArrayList<>();
        Set<String> classRoomKeys = new LinkedHashSet<>();

        for (MergedExternalCourseSchedule merged : mergedSchedules)
        {
            try
            {
                ExternalCourseSchedule schedule = merged.getPrimary();
                String invalidReason = invalidReason(schedule);
                if (invalidReason != null)
                {
                    skipped++;
                    skippedItems.add(invalidReason + ": " + JSON.toJSONString(merged.getSchedules()));
                    continue;
                }

                BusRoom room = findRoomByExternalClassroomId(schedule.getClassroomId());
                if (room == null || room.getRoomId() == null)
                {
                    skipped++;
                    skippedItems.add("room not synced, classroomId=" + schedule.getClassroomId()
                        + ", schedule=" + JSON.toJSONString(schedule));
                    continue;
                }
                Long targetDeptId = deptResolver.requireDept(room.getDeptId(),
                    "room has no dept_id, classroomId=" + schedule.getClassroomId());

                ensureTeachers(merged, targetDeptId);
                BusTeacher teacher = resolvePrimaryTeacher(merged, targetDeptId);
                BusCourse existing = findExistingExternalCourse(merged, room, teacher);
                BusCourse course = buildCourse(merged, existing, room, teacher, true);
                course.setDeptId(targetDeptId);
                ensureClass(schedule, course.getDeptId());

                if (existing == null)
                {
                    course.setCreateBy("external_sync");
                    course.setCreateTime(DateUtils.getNowDate());
                    inserted += busCourseService.insertBusCourse(course);
                }
                else
                {
                    course.setCourseId(existing.getCourseId());
                    course.setUpdateBy("external_sync");
                    course.setUpdateTime(DateUtils.getNowDate());
                    updated += busCourseService.updateBusCourse(course);
                }
                if (schedule.getClassId() != null && schedule.getClassroomId() != null)
                {
                    String key = schedule.getClassId() + "_" + schedule.getClassroomId();
                    if (classRoomKeys.add(key))
                    {
                        JSONObject pair = new JSONObject();
                        pair.put("classId", schedule.getClassId());
                        pair.put("classroomId", schedule.getClassroomId());
                        classRooms.add(pair);
                    }
                }
            }
            catch (Exception e)
            {
                skipped++;
                skippedItems.add(JSON.toJSONString(merged.getSchedules()) + " -> " + e.getMessage());
            }
        }

        AjaxResult result = AjaxResult.success("sync success");
        result.put("fetched", schedules == null ? 0 : schedules.size());
        result.put("merged", mergedSchedules.size());
        result.put("inserted", inserted);
        result.put("updated", updated);
        result.put("skipped", skipped);
        result.put("skippedItems", skippedItems);
        result.put("classRooms", classRooms);
        return result;
    }

    private List<ExternalCourseSchedule> fetchExternalSchedules(
        String beginDate,
        String endDate,
        Long classroomId,
        HttpServletRequest request)
    {
        String url = buildCourseUrl(beginDate, endDate, classroomId);
        String responseText = signageHttpClient.get(url, request.getHeader("External-Authorization"), "course");
        return parseExternalSchedules(responseText);
    }

    private String buildCourseUrl(String beginDate, String endDate, Long classroomId)
    {
        try
        {
            return StringUtils.defaultIfBlank(signageProperties.getResolvedCourseUrl(),
                    "http://localhost:81/dev-api/signageService/coursesInClassroom")
                + "?beginDate=" + URLEncoder.encode(beginDate, StandardCharsets.UTF_8.name())
                + "&endDate=" + URLEncoder.encode(endDate, StandardCharsets.UTF_8.name())
                + "&classroomId=" + classroomId;
        }
        catch (Exception e)
        {
            throw new ServiceException("Build external course url failed: " + e.getMessage());
        }
    }

    private List<ExternalCourseSchedule> parseExternalSchedules(String responseText)
    {
        JSONObject response = JSONObject.parseObject(responseText);
        if (response == null)
        {
            throw new ServiceException("External course response is empty");
        }
        Integer code = response.getInteger("code");
        if (code == null || code != 200)
        {
            throw new ServiceException("External course api failed: " + response.getString("msg"));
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
        return rows.toJavaList(ExternalCourseSchedule.class);
    }


    private BusCourse buildCourse(
        MergedExternalCourseSchedule merged,
        BusCourse existing,
        BusRoom room,
        BusTeacher teacher,
        boolean forSave)
    {
        ExternalCourseSchedule schedule = merged.getPrimary();
        Date startTime = parseCourseTime(schedule.getCourseTime());
        if (schedule.getClassHour() == null || schedule.getClassHour() <= 0)
        {
            throw new ServiceException("missing classHour, scheduleId=" + schedule.getId());
        }
        Date endTime = addMinutes(startTime, schedule.getClassHour());

        BusCourse course = new BusCourse();
        course.setCourseId(schedule.getId());
        course.setCourseName(resolveCourseName(schedule));
        course.setTeacherId(teacher == null ? null : teacher.getTeacherId());
        course.setClassId(schedule.getClassId());
        course.setRoomId(room == null ? null : room.getRoomId());
        course.setStartTime(startTime);
        course.setEndTime(endTime);
        course.setRemark(buildRemark(merged));

        if (forSave)
        {
            course.setDeptId(room == null ? null : room.getDeptId());
        }

        if (existing == null)
        {
            course.setTeachMode(TEACH_MODE_CLASS);
            course.setGroupRoomConfig("");
            course.setStatus(ENABLED_STATUS);
        }
        return course;
    }

    private BusCourse findExistingExternalCourse(MergedExternalCourseSchedule merged, BusRoom room, BusTeacher teacher)
    {
        ExternalCourseSchedule primary = merged.getPrimary();
        BusCourse existing = busCourseMapper.selectBusCourseByCourseId(primary.getId());
        if (existing != null)
        {
            return existing;
        }
        BusCourse identityCourse = buildCourse(merged, null, room, teacher, false);
        return busCourseMapper.selectExternalCourseByIdentity(
            identityCourse.getClassId(),
            identityCourse.getRoomId(),
            identityCourse.getCourseName(),
            identityCourse.getStartTime(),
            identityCourse.getEndTime()
        );
    }

    private void ensureClass(ExternalCourseSchedule schedule, Long deptId)
    {
        if (schedule.getClassId() == null)
        {
            return;
        }
        String className = resolveClassName(schedule);
        BusClass existing = busClassMapper.selectBusClassByClassId(schedule.getClassId());
        if (existing == null)
        {
            if (StringUtils.isBlank(schedule.getClassName()))
            {
                throw new ServiceException("missing className, classId=" + schedule.getClassId());
            }
            BusClass busClass = new BusClass();
            busClass.setClassId(schedule.getClassId());
            busClass.setClassName(className);
            busClass.setDeptId(deptId);
            busClass.setCreateBy("external_sync");
            busClass.setCreateTime(DateUtils.getNowDate());
            busClass.setRemark("externalClassId=" + schedule.getClassId());
            busClassMapper.insertBusClass(busClass);
            return;
        }
        if (StringUtils.isNotBlank(schedule.getClassName())
            && !schedule.getClassName().trim().equals(existing.getClassName()))
        {
            BusClass busClass = new BusClass();
            busClass.setClassId(existing.getClassId());
            busClass.setClassName(className);
            busClass.setUpdateBy("external_sync");
            busClass.setUpdateTime(DateUtils.getNowDate());
            busClassMapper.updateBusClass(busClass);
        }
    }

    private BusTeacher ensureTeacher(ExternalCourseSchedule schedule, Long deptId)
    {
        if (schedule.getTeacherId() == null)
        {
            return null;
        }
        BusTeacher existing = busTeacherMapper.selectBusTeacherByExternalTeacherId(schedule.getTeacherId());
        if (existing == null)
        {
            if (StringUtils.isBlank(schedule.getTeacherName()))
            {
                throw new ServiceException("missing teacherName, teacherId=" + schedule.getTeacherId());
            }
            BusTeacher teacher = new BusTeacher();
            teacher.setExternalTeacherId(schedule.getTeacherId());
            teacher.setTeacherName(schedule.getTeacherName().trim());
            teacher.setDeptId(deptId);
            teacher.setCreateBy("external_sync");
            teacher.setCreateTime(DateUtils.getNowDate());
            teacher.setRemark("externalTeacherId=" + schedule.getTeacherId());
            busTeacherMapper.insertBusTeacher(teacher);
            return busTeacherMapper.selectBusTeacherByExternalTeacherId(schedule.getTeacherId());
        }

        String teacherName = StringUtils.isBlank(schedule.getTeacherName()) ? null : schedule.getTeacherName().trim();
        if (teacherName != null && !teacherName.equals(existing.getTeacherName()))
        {
            BusTeacher teacher = new BusTeacher();
            teacher.setTeacherId(existing.getTeacherId());
            teacher.setExternalTeacherId(existing.getExternalTeacherId());
            teacher.setTeacherName(teacherName);
            teacher.setDeptId(existing.getDeptId() == null ? deptId : existing.getDeptId());
            teacher.setUpdateBy("external_sync");
            teacher.setUpdateTime(DateUtils.getNowDate());
            busTeacherMapper.updateBusTeacher(teacher);
            busCourseMapper.updateGroupCourseTeacherSnapshotByTeacherId(existing.getTeacherId());
            existing.setTeacherName(teacherName);
        }
        return existing;
    }

    private void ensureTeachers(MergedExternalCourseSchedule merged, Long deptId)
    {
        for (ExternalCourseSchedule schedule : merged.getSchedules())
        {
            ensureTeacher(schedule, deptId);
        }
    }

    private BusTeacher resolvePrimaryTeacher(MergedExternalCourseSchedule merged, Long deptId)
    {
        return ensureTeacher(merged.getPrimary(), deptId);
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

    private Date parseCourseTime(String courseTime)
    {
        if (StringUtils.isBlank(courseTime))
        {
            throw new ServiceException("courseTime is empty");
        }
        String text = courseTime.trim();
        String[] patterns = new String[] {
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm"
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
        throw new ServiceException("Unsupported courseTime: " + courseTime);
    }

    private String invalidReason(ExternalCourseSchedule schedule)
    {
        if (schedule == null)
        {
            return "null schedule";
        }
        if (schedule.getId() == null)
        {
            return "missing schedule id";
        }
        if (schedule.getClassroomId() == null)
        {
            return "missing classroomId";
        }
        if (StringUtils.isBlank(schedule.getCourseTime()))
        {
            return "missing courseTime";
        }
        if (schedule.getClassHour() == null || schedule.getClassHour() <= 0)
        {
            return "missing classHour";
        }
        if (StringUtils.isBlank(schedule.getCouresName()) && StringUtils.isBlank(schedule.getCourseIntro()))
        {
            return "missing course name";
        }
        return null;
    }

    private Date addMinutes(Date start, Long minutes)
    {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(start);
        calendar.add(Calendar.MINUTE, minutes == null ? 0 : minutes.intValue());
        return calendar.getTime();
    }

    private String resolveCourseName(ExternalCourseSchedule schedule)
    {
        if (StringUtils.isNotBlank(schedule.getCouresName()))
        {
            return schedule.getCouresName().trim();
        }
        if (StringUtils.isNotBlank(schedule.getCourseIntro()))
        {
            return schedule.getCourseIntro().trim();
        }
        throw new ServiceException("missing course name, scheduleId=" + schedule.getId());
    }

    private String resolveClassName(ExternalCourseSchedule schedule)
    {
        if (StringUtils.isBlank(schedule.getClassName()))
        {
            throw new ServiceException("missing className, classId=" + schedule.getClassId());
        }
        return schedule.getClassName().trim();
    }

    private String buildRemark(MergedExternalCourseSchedule merged)
    {
        ExternalCourseSchedule schedule = merged.getPrimary();
        StringBuilder remark = new StringBuilder();
        remark.append("externalScheduleId=").append(schedule.getId());
        remark.append(", externalScheduleIds=").append(joinLongs(merged.getScheduleIds()));
        remark.append(", externalCourseId=").append(schedule.getCourseId());
        remark.append(", externalCourseIds=").append(joinLongs(merged.getCourseIds()));
        remark.append(", classroomId=").append(schedule.getClassroomId());
        remark.append(", isPublic=").append(schedule.getIsPublic());
        remark.append(", classHour=").append(schedule.getClassHour());
        remark.append(", externalTeacherIds=").append(joinLongs(merged.getTeacherIds()));
        remark.append(", externalTeachers=").append(joinStrings(merged.getTeacherNames()));
        remark.append(", courseIntro=").append(defaultIfBlank(schedule.getCourseIntro(), ""));
        return remark.toString();
    }

    private List<MergedExternalCourseSchedule> mergeSchedules(List<ExternalCourseSchedule> schedules)
    {
        Map<String, MergedExternalCourseSchedule> grouped = new LinkedHashMap<>();
        if (schedules == null)
        {
            return new ArrayList<>();
        }
        for (ExternalCourseSchedule schedule : schedules)
        {
            String key = mergeKey(schedule);
            MergedExternalCourseSchedule current = grouped.get(key);
            if (current == null)
            {
                grouped.put(key, new MergedExternalCourseSchedule(schedule));
                continue;
            }
            current.add(schedule);
        }
        return new ArrayList<>(grouped.values());
    }

    private String mergeKey(ExternalCourseSchedule schedule)
    {
        if (schedule == null)
        {
            return "null";
        }
        return safeLong(schedule.getClassId()) + "|"
            + safeLong(schedule.getClassroomId()) + "|"
            + defaultIfBlank(resolveMergeCourseName(schedule), "") + "|"
            + defaultIfBlank(schedule.getCourseTime(), "") + "|"
            + safeLong(schedule.getClassHour()) + "|"
            + safeLong(schedule.getIsPublic());
    }

    private String resolveMergeCourseName(ExternalCourseSchedule schedule)
    {
        if (schedule == null)
        {
            return "";
        }
        if (StringUtils.isNotBlank(schedule.getCouresName()))
        {
            return schedule.getCouresName().trim();
        }
        return defaultIfBlank(schedule.getCourseIntro(), "");
    }

    private String safeLong(Long value)
    {
        return value == null ? "" : String.valueOf(value);
    }

    private String joinLongs(Set<Long> values)
    {
        List<String> items = new ArrayList<>();
        if (values != null)
        {
            for (Long value : values)
            {
                if (value != null)
                {
                    items.add(String.valueOf(value));
                }
            }
        }
        return String.join("|", items);
    }

    private String joinStrings(Set<String> values)
    {
        List<String> items = new ArrayList<>();
        if (values != null)
        {
            for (String value : values)
            {
                if (StringUtils.isNotBlank(value))
                {
                    items.add(value.trim());
                }
            }
        }
        return String.join("|", items);
    }

    private String defaultIfBlank(String value, String defaultValue)
    {
        return StringUtils.isBlank(value) ? defaultValue : value.trim();
    }

    public static class ExternalCourseSchedule
    {
        private Long id;
        private Long classId;
        private Long courseId;
        private Long teacherId;
        private Long classroomId;
        private String couresName;
        private String courseIntro;
        private Long classHour;
        private Long isPublic;
        private String courseTime;
        private String teacherName;
        private String className;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }

        public Long getCourseId() { return courseId; }
        public void setCourseId(Long courseId) { this.courseId = courseId; }

        public Long getTeacherId() { return teacherId; }
        public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

        public Long getClassroomId() { return classroomId; }
        public void setClassroomId(Long classroomId) { this.classroomId = classroomId; }

        public String getCouresName() { return couresName; }
        public void setCouresName(String couresName) { this.couresName = couresName; }

        public String getCourseIntro() { return courseIntro; }
        public void setCourseIntro(String courseIntro) { this.courseIntro = courseIntro; }

        public Long getClassHour() { return classHour; }
        public void setClassHour(Long classHour) { this.classHour = classHour; }

        public Long getIsPublic() { return isPublic; }
        public void setIsPublic(Long isPublic) { this.isPublic = isPublic; }

        public String getCourseTime() { return courseTime; }
        public void setCourseTime(String courseTime) { this.courseTime = courseTime; }

        public String getTeacherName() { return teacherName; }
        public void setTeacherName(String teacherName) { this.teacherName = teacherName; }

        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }
    }

    private static class MergedExternalCourseSchedule
    {
        private ExternalCourseSchedule primary;
        private final List<ExternalCourseSchedule> schedules = new ArrayList<>();
        private final Set<Long> scheduleIds = new LinkedHashSet<>();
        private final Set<Long> courseIds = new LinkedHashSet<>();
        private final Set<Long> teacherIds = new LinkedHashSet<>();
        private final Set<String> teacherNames = new LinkedHashSet<>();

        MergedExternalCourseSchedule(ExternalCourseSchedule schedule)
        {
            add(schedule);
        }

        void add(ExternalCourseSchedule schedule)
        {
            if (schedule == null)
            {
                return;
            }
            schedules.add(schedule);
            if (schedule.getId() != null)
            {
                scheduleIds.add(schedule.getId());
            }
            if (schedule.getCourseId() != null)
            {
                courseIds.add(schedule.getCourseId());
            }
            if (schedule.getTeacherId() != null)
            {
                teacherIds.add(schedule.getTeacherId());
            }
            if (StringUtils.isNotBlank(schedule.getTeacherName()))
            {
                teacherNames.add(schedule.getTeacherName().trim());
            }
            if (primary == null || compare(schedule, primary) < 0)
            {
                primary = schedule;
            }
        }

        private int compare(ExternalCourseSchedule left, ExternalCourseSchedule right)
        {
            long l = left == null || left.getId() == null ? Long.MAX_VALUE : left.getId();
            long r = right == null || right.getId() == null ? Long.MAX_VALUE : right.getId();
            return Long.compare(l, r);
        }

        ExternalCourseSchedule getPrimary()
        {
            return primary;
        }

        List<ExternalCourseSchedule> getSchedules()
        {
            return schedules;
        }

        Set<Long> getScheduleIds()
        {
            return scheduleIds;
        }

        Set<Long> getCourseIds()
        {
            return courseIds;
        }

        Set<Long> getTeacherIds()
        {
            return teacherIds;
        }

        Set<String> getTeacherNames()
        {
            return teacherNames;
        }
    }
}
