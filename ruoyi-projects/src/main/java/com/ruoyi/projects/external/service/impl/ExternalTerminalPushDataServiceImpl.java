package com.ruoyi.projects.external.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.domain.BusTerminal;
import com.ruoyi.projects.external.client.ExternalSignageApiClient;
import com.ruoyi.projects.external.domain.ExternalClassroomDto;
import com.ruoyi.projects.external.domain.ExternalCourseScheduleDto;
import com.ruoyi.projects.external.domain.ExternalStudentSeatDto;
import com.ruoyi.projects.external.mapper.ExternalTerminalPushMapper;
import com.ruoyi.projects.external.service.ExternalTerminalPushDataService;
import com.ruoyi.projects.mapper.BusReservationMapper;
import com.ruoyi.projects.mapper.BusScreenMediaMapper;
import com.ruoyi.projects.service.IBusTerminalDisplayService;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 新推送链路：
 *
 * <pre>
 * bus_terminal.room_id(外部 classroomId)
 *   -> 外部排课接口
 *   -> 外部座位接口
 *   -> 本地签到状态
 *   -> 安卓 UPDATE_COURSES
 * </pre>
 */
@Service
public class ExternalTerminalPushDataServiceImpl implements ExternalTerminalPushDataService
{
    private static final long FIRST_PERIOD_COURSE_DISPLAY_ADVANCE_MINUTES = 60L;
    private static final long OTHER_COURSE_DISPLAY_ADVANCE_MINUTES = 30L;
    private static final long SIGN_IN_ADVANCE_MINUTES = 30L;
    private static final LocalTime AFTERNOON_START = LocalTime.of(12, 0);
    private static final LocalTime EVENING_START = LocalTime.of(18, 0);

    @Value("${external.signage.terminal-push-enabled:false}")
    private boolean enabled;

    @Autowired
    private ExternalSignageApiClient apiClient;

    @Autowired
    private ExternalTerminalPushMapper pushMapper;

    @Autowired
    private BusReservationMapper busReservationMapper;

    @Autowired
    private BusScreenMediaMapper busScreenMediaMapper;

    @Autowired
    private IBusTerminalDisplayService terminalDisplayService;

    @Override
    public boolean isEnabled()
    {
        return enabled;
    }

    @Override
    public String buildTodayPayload(BusTerminal terminal)
    {
        if (terminal == null || terminal.getTerminalId() == null)
        {
            throw new ServiceException("terminal is required");
        }
        Long classroomId = terminal.getRoomId();
        if (classroomId == null)
        {
            return buildEmptyPayload(terminal, null, null, "终端未绑定教室");
        }

        String today = LocalDate.now(ZoneId.systemDefault()).format(DateTimeFormatter.ISO_LOCAL_DATE);
        ExternalClassroomDto classroom = safeFindClassroom(classroomId);
        List<ExternalCourseScheduleDto> sourceCourses = apiClient.listCoursesInClassroom(today, today, classroomId);
        List<MergedCourse> courses = mergeCourses(sourceCourses, classroomId);
        if (courses.isEmpty())
        {
            return buildEmptyPayload(terminal, classroomId, classroom, "今天暂无课程");
        }

        List<Map<String, Object>> coursePayloads = buildCoursePayloads(courses, classroom);
        MergedCourse seatCourse = resolveSeatCourse(courses);
        List<Map<String, Object>> seatMap = new ArrayList<>();
        Map<String, Object> seatCoursePayload = buildEmptySeatCourse(classroom);
        Map<String, Object> attendance = emptyAttendance();
        Long seatCourseId = 0L;

        if (seatCourse != null && seatCourse.primary != null)
        {
            seatCourseId = seatCourse.identityCourseId();
            List<ExternalStudentSeatDto> seats = apiClient.listStudentSeats(classroomId, seatCourse.primary.getClassId());
            Map<Long, Map<String, Object>> attendanceByStudentId = loadAttendanceMap(
                seatCourseId, seatCourse.primary.getClassId(), classroomId, seats);
            seatMap = buildSeatMap(seats, seatCourse, attendanceByStudentId);
            attendance = buildAttendanceStats(seatMap);
            seatCoursePayload = buildSeatCoursePayload(seatCourse, classroom, seatMap);
            applySeatCourseToCourseList(coursePayloads, seatCoursePayload, seatCourseId, classroomId);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("terminalId", terminal.getTerminalId());
        data.put("roomId", classroomId);
        data.put("roomName", classroom == null ? "" : safe(classroom.getName()));
        data.put("roomCode", classroom == null ? "" : safe(classroom.getCampus()));
        data.put("seatLayout", buildSeatLayoutPayload(classroom, seatMap));
        data.put("courses", coursePayloads);
        data.put("reservations", buildReservationPayload(terminal.getTerminalId()));
        data.put("media", buildMediaPayload(terminal.getTerminalId()));
        data.put("display", terminalDisplayService.buildDisplayModeData(terminal.getTerminalId()));
        data.put("seatCourseId", seatCourseId);
        data.put("seatCourse", seatCoursePayload);
        data.put("seatMap", seatMap);
        data.put("attendance", attendance);

        Map<String, Object> payload = new HashMap<>();
        payload.put("cmd", "UPDATE_COURSES");
        payload.put("data", data);
        payload.put("time", System.currentTimeMillis());
        return JSONObject.toJSONString(payload);
    }

    private String buildEmptyPayload(BusTerminal terminal, Long classroomId, ExternalClassroomDto classroom, String message)
    {
        Map<String, Object> placeholder = new HashMap<>();
        placeholder.put("title", "暂无课程信息");
        placeholder.put("teacher", "");
        placeholder.put("time", "");
        placeholder.put("alert", message == null ? "" : message);

        Map<String, Object> data = new HashMap<>();
        data.put("terminalId", terminal.getTerminalId());
        data.put("roomId", classroomId);
        data.put("roomName", classroom == null ? "" : safe(classroom.getName()));
        data.put("roomCode", classroom == null ? "" : safe(classroom.getCampus()));
        data.put("seatLayout", buildSeatLayoutPayload(classroom, null));
        data.put("courses", Collections.singletonList(placeholder));
        data.put("reservations", buildReservationPayload(terminal.getTerminalId()));
        data.put("media", buildMediaPayload(terminal.getTerminalId()));
        data.put("display", terminalDisplayService.buildDisplayModeData(terminal.getTerminalId()));
        data.put("seatCourseId", 0L);
        data.put("seatCourse", buildEmptySeatCourse(classroom));
        data.put("seatMap", new ArrayList<Map<String, Object>>());
        data.put("attendance", emptyAttendance());

        Map<String, Object> payload = new HashMap<>();
        payload.put("cmd", "UPDATE_COURSES");
        payload.put("data", data);
        payload.put("time", System.currentTimeMillis());
        return JSONObject.toJSONString(payload);
    }

    private ExternalClassroomDto safeFindClassroom(Long classroomId)
    {
        return findLocalPxClassroom(classroomId);
    }

    private ExternalClassroomDto findLocalPxClassroom(Long classroomId)
    {
        if (classroomId == null)
        {
            return null;
        }
        try
        {
            Map<String, Object> row = pushMapper.selectPxClassroomById(classroomId);
            if (row == null || row.isEmpty())
            {
                return null;
            }
            ExternalClassroomDto classroom = new ExternalClassroomDto();
            classroom.setId(toLong(row.get("id")));
            classroom.setName(safe(row.get("name")));
            classroom.setCampus(safe(row.get("campus")));
            classroom.setOutside(safe(row.get("outside")));
            classroom.setCategory(safe(row.get("category")));
            classroom.setCapacity(toIntegerObject(row.get("capacity")));
            classroom.setRowCount(toIntegerObject(row.get("rowCount")));
            classroom.setColCount(toIntegerObject(row.get("colCount")));
            classroom.setHideRows(safe(row.get("hideRows")));
            classroom.setHideCols(safe(row.get("hideCols")));
            return classroom;
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    private List<MergedCourse> mergeCourses(List<ExternalCourseScheduleDto> source, Long classroomId)
    {
        Map<String, MergedCourse> grouped = new LinkedHashMap<>();
        if (source == null)
        {
            return new ArrayList<>();
        }
        for (ExternalCourseScheduleDto row : source)
        {
            if (!validCourse(row, classroomId))
            {
                continue;
            }
            String key = row.getCourseId() + "|" + row.getClassroomId() + "|" + safeLong(row.getGroupId());
            MergedCourse merged = grouped.get(key);
            if (merged == null)
            {
                merged = new MergedCourse();
                grouped.put(key, merged);
            }
            merged.add(row);
        }
        return new ArrayList<>(grouped.values());
    }

    private boolean validCourse(ExternalCourseScheduleDto row, Long classroomId)
    {
        if (row == null || row.getCourseId() == null || row.getClassId() == null)
        {
            return false;
        }
        if (row.getClassroomId() == null || !row.getClassroomId().equals(classroomId))
        {
            return false;
        }
        if (StringUtils.isBlank(row.getCourseTime()) || row.getClassHour() == null || row.getClassHour() <= 0)
        {
            return false;
        }
        return StringUtils.isNotBlank(row.getCouresName()) || StringUtils.isNotBlank(row.getCourseIntro());
    }

    private List<Map<String, Object>> buildCoursePayloads(List<MergedCourse> courses, ExternalClassroomDto classroom)
    {
        List<Map<String, Object>> result = new ArrayList<>();
        for (MergedCourse course : courses)
        {
            Date start = course.startTime();
            Date end = course.endTime();
            Map<String, Object> item = new HashMap<>();
            item.put("courseId", course.identityCourseId());
            item.put("title", course.courseName());
            item.put("className", safe(course.primary.getClassName()));
            item.put("teacher", course.teacherNamesText());
            item.put("teacherName", course.teacherNamesText());
            item.put("teacherId", course.primary.getTeacherId());
            item.put("groupCode", course.primary.getGroupId() == null ? "" : String.valueOf(course.primary.getGroupId()));
            item.put("groupName", safe(course.primary.getGroupName()));
            item.put("time", safeTimeRange(start, end));
            item.put("startTime", start);
            item.put("endTime", end);
            item.put("roomId", course.primary.getClassroomId());
            item.put("roomName", classroom == null ? "" : safe(classroom.getName()));
            item.put("alert", classroom == null ? "" : "教室：" + safe(classroom.getName()));
            item.put("classId", course.primary.getClassId());
            item.put("groupId", course.primary.getGroupId());
            result.add(item);
        }
        return result;
    }

    private MergedCourse resolveSeatCourse(List<MergedCourse> courseList)
    {
        LocalDateTime now = LocalDateTime.now();
        MergedCourse current = null;
        LocalDateTime currentStart = null;
        for (MergedCourse course : courseList)
        {
            LocalDateTime start = toLocalDateTime(course.startTime());
            LocalDateTime end = toLocalDateTime(course.endTime());
            if (start == null || end == null)
            {
                continue;
            }
            if ((now.isEqual(start) || now.isAfter(start)) && now.isBefore(end))
            {
                if (current == null || currentStart == null || start.isAfter(currentStart))
                {
                    current = course;
                    currentStart = start;
                }
            }
        }
        if (current != null)
        {
            return current;
        }

        MergedCourse upcoming = null;
        LocalDateTime upcomingStart = null;
        for (MergedCourse course : courseList)
        {
            LocalDateTime start = toLocalDateTime(course.startTime());
            if (start == null || start.isBefore(now) || !start.toLocalDate().equals(now.toLocalDate()))
            {
                continue;
            }
            long advance = isFirstCourseOfPeriod(course, courseList)
                ? FIRST_PERIOD_COURSE_DISPLAY_ADVANCE_MINUTES
                : OTHER_COURSE_DISPLAY_ADVANCE_MINUTES;
            if (now.isBefore(start.minusMinutes(advance)))
            {
                continue;
            }
            if (upcoming == null || upcomingStart == null || start.isBefore(upcomingStart))
            {
                upcoming = course;
                upcomingStart = start;
            }
        }
        return upcoming;
    }

    private boolean isFirstCourseOfPeriod(MergedCourse target, List<MergedCourse> courseList)
    {
        LocalDateTime targetStart = toLocalDateTime(target.startTime());
        if (targetStart == null)
        {
            return false;
        }
        LocalTime periodStart = resolvePeriodStart(targetStart.toLocalTime());
        for (MergedCourse course : courseList)
        {
            if (course == target)
            {
                continue;
            }
            LocalDateTime start = toLocalDateTime(course.startTime());
            if (start == null || !start.toLocalDate().equals(targetStart.toLocalDate()))
            {
                continue;
            }
            if (!resolvePeriodStart(start.toLocalTime()).equals(periodStart))
            {
                continue;
            }
            if (start.isBefore(targetStart))
            {
                return false;
            }
        }
        return true;
    }

    private LocalTime resolvePeriodStart(LocalTime time)
    {
        if (!time.isBefore(EVENING_START))
        {
            return EVENING_START;
        }
        if (!time.isBefore(AFTERNOON_START))
        {
            return AFTERNOON_START;
        }
        return LocalTime.MIN;
    }

    /**
     * 课程、班级、教室和学员 ID 都是对方系统的正式 ID。
     * 以四项共同定位一条本地签到记录，避免同名或历史记录串入当前终端。
     */
    private Map<Long, Map<String, Object>> loadAttendanceMap(Long courseId, Long classId, Long classroomId,
                                                             List<ExternalStudentSeatDto> seats)
    {
        List<Long> studentIds = new ArrayList<>();
        if (seats != null)
        {
            for (ExternalStudentSeatDto seat : seats)
            {
                if (isRealStudentSeat(seat))
                {
                    studentIds.add(seat.getStuId());
                }
            }
        }
        Map<Long, Map<String, Object>> result = new HashMap<>();
        if (courseId == null || classId == null || classroomId == null || studentIds.isEmpty())
        {
            return result;
        }
        List<Map<String, Object>> rows = pushMapper.selectAttendanceByCourseAndStudents(
            courseId, classId, classroomId, studentIds);
        if (rows != null)
        {
            for (Map<String, Object> row : rows)
            {
                Long studentId = toLong(row.get("studentId"));
                if (studentId != null)
                {
                    result.put(studentId, row);
                }
            }
        }
        return result;
    }

    private List<Map<String, Object>> buildSeatMap(List<ExternalStudentSeatDto> seats, MergedCourse course,
                                                   Map<Long, Map<String, Object>> attendanceByStudentId)
    {
        List<Map<String, Object>> result = new ArrayList<>();
        if (seats == null)
        {
            return result;
        }
        for (ExternalStudentSeatDto seat : seats)
        {
            if (seat == null)
            {
                continue;
            }
            Map<String, Object> item = new HashMap<>();
            item.put("studentId", seat.getStuId());
            item.put("studentName", safe(seat.getStudentName()));
            item.put("studentNo", "");
            item.put("seatNumber", resolveSeatNumber(seat));
            item.put("seatRow", toInteger(seat.getRowIndex()));
            item.put("seatCol", toInteger(seat.getColIndex()));
            item.put("rowIndex", seat.getRowIndex());
            item.put("colIndex", seat.getColIndex());
            item.put("canceled", seat.getCanceled());
            item.put("zoneId", seat.getZoneId());
            item.put("deptDetail", safe(seat.getDeptDetail()));
            item.put("job", safe(seat.getJob()));
            item.put("groupCode", course.primary.getGroupId() == null ? "" : String.valueOf(course.primary.getGroupId()));
            item.put("groupName", safe(course.primary.getGroupName()));
            item.put("teacherId", course.primary.getTeacherId());
            item.put("teacherName", course.teacherNamesText());

            Map<String, Object> sign = seat.getStuId() == null ? null : attendanceByStudentId.get(seat.getStuId());
            if (isCanceledSeat(seat))
            {
                item.put("status", "DISABLED");
            }
            else
            {
                item.put("status", sign == null ? "0" : safe(sign.get("status")));
            }
            item.put("signTime", sign == null ? null : sign.get("signTime"));
            item.put("terminalId", sign == null ? null : sign.get("terminalId"));
            item.put("signSource", sign == null ? null : sign.get("signSource"));
            result.add(item);
        }
        return result;
    }

    private Map<String, Object> buildSeatCoursePayload(MergedCourse course, ExternalClassroomDto classroom,
                                                       List<Map<String, Object>> seatMap)
    {
        Map<String, Object> result = new HashMap<>();
        result.put("courseId", course.identityCourseId());
        result.put("courseName", course.courseName());
        result.put("title", course.courseName());
        result.put("classId", course.primary.getClassId());
        result.put("className", safe(course.primary.getClassName()));
        result.put("roomId", course.primary.getClassroomId());
        result.put("roomName", classroom == null ? "" : safe(classroom.getName()));
        result.put("teacherId", course.primary.getTeacherId());
        result.put("teacherName", course.teacherNamesText());
        result.put("groupCode", course.primary.getGroupId() == null ? "" : String.valueOf(course.primary.getGroupId()));
        result.put("groupName", safe(course.primary.getGroupName()));
        result.put("groupId", course.primary.getGroupId());
        result.put("startTime", course.startTime());
        result.put("endTime", course.endTime());
        result.put("boundStudentCount", countRealStudents(seatMap));
        result.putAll(buildSignWindowPayload(course));
        result.putAll(buildSeatLayoutPayload(classroom, seatMap));
        return result;
    }

    private Map<String, Object> buildEmptySeatCourse(ExternalClassroomDto classroom)
    {
        Map<String, Object> result = new HashMap<>();
        result.put("courseId", 0L);
        result.put("courseName", "暂无课程");
        result.put("canSignIn", false);
        result.put("signWindowStatus", "NO_COURSE");
        result.put("signWindowMessage", "no current course");
        result.putAll(buildSeatLayoutPayload(classroom, null));
        return result;
    }

    private void applySeatCourseToCourseList(List<Map<String, Object>> courses, Map<String, Object> seatCourse,
                                             Long courseId, Long classroomId)
    {
        for (Map<String, Object> item : courses)
        {
            if (!courseId.equals(toLong(item.get("courseId"))))
            {
                continue;
            }
            if (classroomId != null && !classroomId.equals(toLong(item.get("roomId"))))
            {
                continue;
            }
            item.put("teacher", seatCourse.get("teacherName"));
            item.put("teacherName", seatCourse.get("teacherName"));
            item.put("boundStudentCount", seatCourse.get("boundStudentCount"));
            item.put("studentCount", seatCourse.get("boundStudentCount"));
        }
    }

    private Map<String, Object> buildSignWindowPayload(MergedCourse course)
    {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = toLocalDateTime(course.startTime());
        LocalDateTime end = toLocalDateTime(course.endTime());
        Map<String, Object> result = new HashMap<>();
        result.put("canSignIn", false);
        result.put("nextSignStatus", "0");
        result.put("signStartTime", formatDateTime(start));
        result.put("signEndTime", formatDateTime(end));
        result.put("previousCourseEndTime", "");

        if (start == null || end == null)
        {
            result.put("signWindowStatus", "NO_COURSE");
            result.put("signWindowMessage", "course time is invalid");
            return result;
        }
        if (!now.isBefore(end))
        {
            result.put("signWindowStatus", "COURSE_ENDED");
            result.put("signWindowMessage", "course has ended");
            return result;
        }
        if (now.isBefore(start.minusMinutes(SIGN_IN_ADVANCE_MINUTES)))
        {
            result.put("signWindowStatus", "NOT_OPEN");
            result.put("signWindowMessage", "sign-in is not open yet");
            return result;
        }
        result.put("canSignIn", true);
        if (now.isBefore(start))
        {
            result.put("nextSignStatus", "1");
            result.put("signWindowStatus", "EARLY_SIGN");
            result.put("signWindowMessage", "sign-in is open");
        }
        else
        {
            result.put("nextSignStatus", "2");
            result.put("signWindowStatus", "LATE_SIGN");
            result.put("signWindowMessage", "late sign-in is open");
        }
        return result;
    }

    private Map<String, Object> buildSeatLayoutPayload(ExternalClassroomDto classroom, List<Map<String, Object>> seatMap)
    {
        Map<String, Object> layout = new HashMap<>();
        layout.put("seatLayoutType", "EXTERNAL");
        layout.put("seatLayoutName", "外部教室座位图");
        Integer rows = classroom == null ? null : classroom.getRowCount();
        Integer cols = classroom == null ? null : classroom.getColCount();
        if ((rows == null || rows <= 0 || cols == null || cols <= 0) && seatMap != null)
        {
            int maxRow = 0;
            int maxCol = 0;
            for (Map<String, Object> seat : seatMap)
            {
                maxRow = Math.max(maxRow, toInt(seat.get("seatRow")));
                maxCol = Math.max(maxCol, toInt(seat.get("seatCol")));
            }
            rows = rows == null || rows <= 0 ? maxRow : rows;
            cols = cols == null || cols <= 0 ? maxCol : cols;
        }
        layout.put("seatRows", rows == null ? 0 : rows);
        layout.put("seatColumns", cols == null ? 0 : cols);
        layout.put("seatGroupGapAfter", classroom == null ? "" : safe(classroom.getHideCols()));
        layout.put("hideRows", classroom == null ? "" : safe(classroom.getHideRows()));
        layout.put("hideCols", classroom == null ? "" : safe(classroom.getHideCols()));
        return layout;
    }

    private Map<String, Object> buildAttendanceStats(List<Map<String, Object>> seatMap)
    {
        int total = 0;
        int signed = 0;
        int late = 0;
        int leave = 0;
        if (seatMap != null)
        {
            for (Map<String, Object> row : seatMap)
            {
                if (row == null || row.get("studentId") == null || "DISABLED".equals(String.valueOf(row.get("status"))))
                {
                    continue;
                }
                total++;
                String status = safe(row.get("status"));
                if ("1".equals(status) || "4".equals(status))
                {
                    signed++;
                }
                else if ("2".equals(status))
                {
                    late++;
                }
                else if ("3".equals(status))
                {
                    leave++;
                }
            }
        }
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", total);
        stats.put("signed", signed);
        stats.put("late", late);
        stats.put("leave", leave);
        stats.put("absent", Math.max(0, total - signed - late - leave));
        return stats;
    }

    private Map<String, Object> emptyAttendance()
    {
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", 0);
        stats.put("signed", 0);
        stats.put("late", 0);
        stats.put("absent", 0);
        return stats;
    }

    private List<Map<String, Object>> buildReservationPayload(Long terminalId)
    {
        List<Map<String, Object>> list = new ArrayList<>();
        if (terminalId == null)
        {
            return list;
        }
        List<Map<String, Object>> rows = busReservationMapper.selectActiveReservationsForTerminal(terminalId);
        if (rows == null)
        {
            return list;
        }
        for (Map<String, Object> row : rows)
        {
            Map<String, Object> item = new HashMap<>();
            item.put("reservationId", row.get("reservationId"));
            item.put("reserveTitle", row.get("reserveTitle"));
            item.put("reserveContent", row.get("reserveContent"));
            item.put("applicant", row.get("applicant"));
            item.put("startTime", row.get("startTime"));
            item.put("endTime", row.get("endTime"));
            item.put("reserveTime", safeTimeRange(row.get("startTime"), row.get("endTime")));
            list.add(item);
        }
        return list;
    }

    private Map<String, Object> buildMediaPayload(Long terminalId)
    {
        Map<String, Object> media = new HashMap<>();
        media.put("navigationImageUrl", "");
        media.put("sceneryImageUrls", new ArrayList<String>());
        if (terminalId == null)
        {
            return media;
        }
        List<Map<String, Object>> navigationRows = busScreenMediaMapper.selectActiveMediaForTerminal(terminalId, "NAVIGATION");
        if (navigationRows != null && !navigationRows.isEmpty())
        {
            Object url = navigationRows.get(0).get("mediaUrl");
            media.put("navigationImageUrl", url == null ? "" : String.valueOf(url));
        }
        List<Map<String, Object>> sceneryRows = busScreenMediaMapper.selectActiveMediaForTerminal(terminalId, "SCENERY");
        List<String> sceneryUrls = new ArrayList<>();
        if (sceneryRows != null)
        {
            for (Map<String, Object> row : sceneryRows)
            {
                Object url = row == null ? null : row.get("mediaUrl");
                if (url != null && StringUtils.isNotEmpty(String.valueOf(url).trim()))
                {
                    String[] items = String.valueOf(url).split(",");
                    for (String item : items)
                    {
                        if (StringUtils.isNotEmpty(item.trim()))
                        {
                            sceneryUrls.add(item.trim());
                        }
                    }
                }
            }
        }
        media.put("sceneryImageUrls", sceneryUrls);
        return media;
    }

    private boolean isRealStudentSeat(ExternalStudentSeatDto seat)
    {
        return seat != null && !isCanceledSeat(seat) && seat.getStuId() != null;
    }

    private boolean isCanceledSeat(ExternalStudentSeatDto seat)
    {
        return seat != null && seat.getCanceled() != null && seat.getCanceled() == 1;
    }

    private String resolveSeatNumber(ExternalStudentSeatDto seat)
    {
        if (seat == null)
        {
            return "";
        }
        if (StringUtils.isNotBlank(seat.getSeatNumber()))
        {
            return seat.getSeatNumber().trim();
        }
        return safe(seat.getSeat());
    }

    private int countRealStudents(List<Map<String, Object>> seatMap)
    {
        int count = 0;
        if (seatMap != null)
        {
            for (Map<String, Object> seat : seatMap)
            {
                if (seat != null && seat.get("studentId") != null && !"DISABLED".equals(String.valueOf(seat.get("status"))))
                {
                    count++;
                }
            }
        }
        return count;
    }

    private Date parseCourseTime(String text)
    {
        if (StringUtils.isBlank(text))
        {
            return null;
        }
        String[] patterns = new String[] {"yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm"};
        for (String pattern : patterns)
        {
            try
            {
                return new SimpleDateFormat(pattern).parse(text.trim());
            }
            catch (ParseException ignored)
            {
            }
        }
        return null;
    }

    private Date addMinutes(Date start, Long minutes)
    {
        if (start == null)
        {
            return null;
        }
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(start);
        calendar.add(Calendar.MINUTE, minutes == null ? 0 : minutes.intValue());
        return calendar.getTime();
    }

    private LocalDateTime toLocalDateTime(Date value)
    {
        if (value == null)
        {
            return null;
        }
        return LocalDateTime.ofInstant(value.toInstant(), ZoneId.systemDefault());
    }

    private String formatDateTime(LocalDateTime value)
    {
        return value == null ? "" : value.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    private String safeTimeRange(Object start, Object end)
    {
        String startText = start == null ? "" : String.valueOf(start);
        String endText = end == null ? "" : String.valueOf(end);
        if (StringUtils.isEmpty(startText))
        {
            return endText;
        }
        if (StringUtils.isEmpty(endText))
        {
            return startText;
        }
        return startText + "-" + endText;
    }

    private String safe(Object value)
    {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String safeLong(Long value)
    {
        return value == null ? "" : String.valueOf(value);
    }

    private Integer toInteger(Long value)
    {
        return value == null ? null : value.intValue();
    }

    private Integer toIntegerObject(Object value)
    {
        if (value instanceof Number)
        {
            return ((Number) value).intValue();
        }
        try
        {
            return value == null || StringUtils.isBlank(String.valueOf(value))
                ? null
                : Integer.valueOf(String.valueOf(value));
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private int toInt(Object value)
    {
        if (value instanceof Number)
        {
            return ((Number) value).intValue();
        }
        try
        {
            return value == null ? 0 : Integer.parseInt(String.valueOf(value));
        }
        catch (Exception e)
        {
            return 0;
        }
    }

    private Long toLong(Object value)
    {
        if (value instanceof Number)
        {
            return ((Number) value).longValue();
        }
        try
        {
            return value == null ? null : Long.parseLong(String.valueOf(value));
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private class MergedCourse
    {
        private ExternalCourseScheduleDto primary;
        private final List<ExternalCourseScheduleDto> rows = new ArrayList<>();
        private final Set<Long> teacherIds = new LinkedHashSet<>();
        private final Set<String> teacherNames = new LinkedHashSet<>();

        void add(ExternalCourseScheduleDto row)
        {
            rows.add(row);
            if (primary == null || compare(row, primary) < 0)
            {
                primary = row;
            }
            if (row.getTeacherId() != null)
            {
                teacherIds.add(row.getTeacherId());
            }
            if (StringUtils.isNotBlank(row.getTeacherName()))
            {
                teacherNames.add(row.getTeacherName().trim());
            }
        }

        Long identityCourseId()
        {
            return primary == null ? null : primary.getCourseId();
        }

        String courseName()
        {
            if (primary == null)
            {
                return "";
            }
            if (StringUtils.isNotBlank(primary.getCouresName()))
            {
                return primary.getCouresName().trim();
            }
            return safe(primary.getCourseIntro());
        }

        String teacherNamesText()
        {
            if (teacherNames.isEmpty())
            {
                return "";
            }
            return String.join("、", teacherNames);
        }

        Date startTime()
        {
            return primary == null ? null : parseCourseTime(primary.getCourseTime());
        }

        Date endTime()
        {
            return primary == null ? null : addMinutes(startTime(), primary.getClassHour());
        }

        private int compare(ExternalCourseScheduleDto left, ExternalCourseScheduleDto right)
        {
            long l = left == null || left.getId() == null ? Long.MAX_VALUE : left.getId();
            long r = right == null || right.getId() == null ? Long.MAX_VALUE : right.getId();
            return Long.compare(l, r);
        }
    }
}
