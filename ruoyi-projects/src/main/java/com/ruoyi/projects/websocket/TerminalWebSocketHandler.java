package com.ruoyi.projects.websocket;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.domain.BusCourse;
import com.ruoyi.projects.domain.BusNotice;
import com.ruoyi.projects.domain.BusRoom;
import com.ruoyi.projects.domain.BusTerminal;
import com.ruoyi.projects.domain.VCurrentCourse;
import com.ruoyi.projects.external.domain.CardSignRequest;
import com.ruoyi.projects.external.domain.CardSignResult;
import com.ruoyi.projects.external.service.CardSignService;
import com.ruoyi.projects.external.service.ExternalTerminalPushDataService;
import com.ruoyi.projects.mapper.BusAttendanceMapper;
import com.ruoyi.projects.mapper.BusAppUpdateTaskMapper;
import com.ruoyi.projects.mapper.BusCourseMapper;
import com.ruoyi.projects.mapper.BusNoticeMapper;
import com.ruoyi.projects.mapper.BusReservationMapper;
import com.ruoyi.projects.mapper.BusRoomMapper;
import com.ruoyi.projects.mapper.BusScreenMediaMapper;
import com.ruoyi.projects.mapper.BusTerminalMapper;
import com.ruoyi.projects.mapper.BusTerminalScreenCommandMapper;
import com.ruoyi.projects.service.IBusTerminalService;
import com.ruoyi.projects.service.IBusTerminalDisplayService;
import com.ruoyi.projects.service.IVCurrentCourseService;
import com.ruoyi.projects.util.SeatPositionUtils;

@Component
/**
 * 安卓终端 WebSocket 主处理器。
 *
 * 核心职责：
 * 1. 管理终端长连接与在线状态；
 * 2. 向终端推送当前课程、座位图、通知、媒体和升级信息；
 * 3. 接收终端上报的签到、版本、屏幕状态等消息；
 * 4. 在终端侧和课程/考勤业务之间做实时桥接。
 */
public class TerminalWebSocketHandler extends TextWebSocketHandler
{
    private static final Logger log = LoggerFactory.getLogger(TerminalWebSocketHandler.class);
    private static final long FIRST_PERIOD_COURSE_DISPLAY_ADVANCE_MINUTES = 60L;
    private static final long OTHER_COURSE_DISPLAY_ADVANCE_MINUTES = 30L;
    private static final long SIGN_IN_ADVANCE_MINUTES = 30L;
    private static final long SESSION_INACTIVE_TIMEOUT_MS = 90_000L;
    private static final LocalTime AFTERNOON_START = LocalTime.of(12, 0);
    private static final LocalTime EVENING_START = LocalTime.of(18, 0);

    /** macAddress -> session，用于兼容旧终端按 mac 识别。 */
    private final Map<String, WebSocketSession> sessionsByMac = new ConcurrentHashMap<>();
    /** sessionId -> macAddress，连接断开时用于反查清理。 */
    private final Map<String, String> macBySessionId = new ConcurrentHashMap<>();
    /** terminalId -> session，当前系统内部以 terminalId 作为首选终端标识。 */
    private final Map<Long, WebSocketSession> sessionsByTerminalId = new ConcurrentHashMap<>();
    /** sessionId -> terminalId，连接断开时用于反查清理。 */
    private final Map<String, Long> terminalIdBySessionId = new ConcurrentHashMap<>();
    /** 终端最后活跃时间，用于判断会话是否失活。 */
    private final Map<String, Long> lastSeenBySessionId = new ConcurrentHashMap<>();
    /** 每个会话独立发送锁，避免同一终端并发写消息。 */
    private final Map<String, Object> sendLocksBySessionId = new ConcurrentHashMap<>();

    @Autowired
    private IBusTerminalService busTerminalService;

    @Autowired
    private IBusTerminalDisplayService terminalDisplayService;

    @Autowired
    private BusTerminalMapper busTerminalMapper;

    @Autowired
    private BusTerminalScreenCommandMapper terminalScreenCommandMapper;

    @Autowired
    private BusAppUpdateTaskMapper appUpdateTaskMapper;

    @Autowired
    private IVCurrentCourseService vCurrentCourseService;

    @Autowired
    private BusReservationMapper busReservationMapper;

    @Autowired
    private BusScreenMediaMapper busScreenMediaMapper;

    @Autowired
    private BusRoomMapper busRoomMapper;

    @Autowired
    private BusNoticeMapper busNoticeMapper;

    @Autowired
    private BusAttendanceMapper busAttendanceMapper;

    @Autowired
    private BusCourseMapper busCourseMapper;

    @Autowired
    private ExternalTerminalPushDataService externalTerminalPushDataService;

    @Autowired
    private CardSignService cardSignService;

    @Override
    public void afterConnectionEstablished(WebSocketSession session)
    {
        // 建连时先记录活跃时间，真正的终端身份会在注册消息中补齐。
        lastSeenBySessionId.put(session.getId(), System.currentTimeMillis());
        log.info("Terminal websocket connected, sessionId={}", session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException
    {
        // 终端所有上报与拉取动作都从这里统一进入。
        lastSeenBySessionId.put(session.getId(), System.currentTimeMillis());
        String payload = message.getPayload();
        try
        {
            JSONObject json = JSONObject.parseObject(payload);
            String macAddress = json.getString("macAddress");
            String status = json.getString("status");
            Long terminalId = json.getLong("terminalId");
            String cmd = json.getString("cmd");
            if (StringUtils.isNotEmpty(cmd))
            {
                // 新版终端通过 cmd 明确区分注册、拉取、签到、版本上报等命令。
                handleTerminalCommand(session, json, cmd, macAddress, terminalId);
                return;
            }
            if (StringUtils.isNotEmpty(macAddress))
            {
                // 兼容旧版终端：只要带 macAddress 就视为注册/心跳。
                registerSession(session, macAddress, terminalId);
                syncTerminalOnline(macAddress, resolveClientIp(session, json), terminalId);
                BusTerminal syncedTerminal = findTerminalByMac(macAddress);
                Long syncedTerminalId = syncedTerminal == null ? terminalId : syncedTerminal.getTerminalId();
                if (syncedTerminalId != null)
                {
                    registerSession(session, macAddress, syncedTerminalId);
                }
                log.info("Terminal websocket registered, macAddress={}, terminalId={}, sessionId={}, status={}",
                    macAddress, syncedTerminalId, session.getId(), status);
                sendToSession(session,
                    "{\"type\":\"ack\",\"msg\":\"registered\",\"macAddress\":\"" + macAddress + "\",\"terminalId\":"
                        + (syncedTerminalId == null ? "null" : syncedTerminalId) + "}");
                if (syncedTerminalId != null && pushCurrentCoursesToTerminalByTerminalId(syncedTerminalId))
                {
                    return;
                }
                pushCurrentCoursesToTerminal(macAddress);
                return;
            }
        }
        catch (Exception e)
        {
            log.warn("Terminal websocket payload handle failed, sessionId={}, payload={}, message={}", session.getId(), payload, e.getMessage());
        }
        sendToSession(session, "{\"type\":\"echo\",\"msg\":\"server received\"}");
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status)
    {
        unregisterSession(session);
        log.info("Terminal websocket disconnected, sessionId={}, status={}", session.getId(), status);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception)
    {
        unregisterSession(session);
        log.warn("Terminal websocket transport error, sessionId={}, message={}", session.getId(), exception.getMessage());
    }

    public boolean sendToTerminal(String macAddress, String payload)
    {
        if (StringUtils.isEmpty(macAddress))
        {
            return false;
        }
        WebSocketSession session = sessionsByMac.get(macAddress);
        if (sendToSession(session, payload))
        {
            return true;
        }
        // 发失败即视为连接失效，移除缓存并同步离线状态。
        sessionsByMac.remove(macAddress);
        syncTerminalOffline(macAddress);
        return false;
    }

    public boolean sendToTerminalByTerminalId(Long terminalId, String payload)
    {
        if (terminalId == null)
        {
            return false;
        }
        WebSocketSession session = sessionsByTerminalId.get(terminalId);
        if (sendToSession(session, payload))
        {
            return true;
        }
        // 优先按 terminalId 发送，失败后回退按 mac 再尝试一次。
        sessionsByTerminalId.remove(terminalId);
        BusTerminal terminal = busTerminalService.selectBusTerminalByTerminalId(terminalId);
        boolean success = terminal != null && sendToTerminal(terminal.getMacAddress(), payload);
        if (!success)
        {
            syncTerminalOffline(terminalId);
        }
        return success;
    }

    public int broadcast(String payload)
    {
        return broadcast(payload, null);
    }

    public int broadcast(String payload, Long deptId)
    {
        int successCount = 0;
        for (Map.Entry<String, WebSocketSession> entry : sessionsByMac.entrySet())
        {
            if (!isSessionInDept(entry.getValue(), deptId))
            {
                continue;
            }
            if (sendToSession(entry.getValue(), payload))
            {
                successCount++;
            }
            else
            {
                sessionsByMac.remove(entry.getKey());
                syncTerminalOffline(entry.getKey());
            }
        }
        return successCount;
    }

    public int onlineCount()
    {
        // 统计前先做一次失效连接清理，避免在线数虚高。
        cleanupClosedSessions();
        return sessionsByTerminalId.size();
    }

    public boolean isTerminalOnline(Long terminalId, String macAddress)
    {
        cleanupClosedSessions();
        if (terminalId != null)
        {
            WebSocketSession terminalSession = sessionsByTerminalId.get(terminalId);
            if (terminalSession != null && terminalSession.isOpen())
            {
                return true;
            }
        }
        if (StringUtils.isNotEmpty(macAddress))
        {
            WebSocketSession macSession = sessionsByMac.get(macAddress);
            return macSession != null && macSession.isOpen();
        }
        return false;
    }

    public void reconcileTerminalStatus()
    {
        cleanupClosedSessions();
        BusTerminal query = new BusTerminal();
        List<BusTerminal> terminals = busTerminalService.selectBusTerminalList(query);
        if (terminals == null)
        {
            return;
        }
        for (BusTerminal terminal : terminals)
        {
            if (terminal == null || terminal.getTerminalId() == null)
            {
                continue;
            }
            boolean online = isTerminalOnline(terminal.getTerminalId(), terminal.getMacAddress());
            String nextStatus = online ? "0" : "1";
            if (!nextStatus.equals(terminal.getStatus()))
            {
                terminal.setStatus(nextStatus);
                if (!online)
                {
                    terminal.setRemark("WebSocket offline");
                }
                updateTerminalInternal(terminal);
            }
        }
    }

    public boolean pushMediaToTerminalByTerminalId(Long terminalId)
    {
        if (terminalId == null)
        {
            return false;
        }
        return sendToTerminalByTerminalId(terminalId, buildMediaUpdatePayload(terminalId));
    }

    public boolean pushDisplayModeToTerminal(Long terminalId)
    {
        if (terminalId == null)
        {
            return false;
        }
        return sendToTerminalByTerminalId(terminalId, terminalDisplayService.buildDisplayModePayload(terminalId));
    }

    public int pushMediaToOnlineTerminals()
    {
        return pushMediaToOnlineTerminals(null);
    }

    public int pushMediaToOnlineTerminals(Long deptId)
    {
        int successCount = 0;
        for (Map.Entry<Long, WebSocketSession> entry : sessionsByTerminalId.entrySet())
        {
            Long terminalId = entry.getKey();
            if (!isTerminalInDept(terminalId, deptId))
            {
                continue;
            }
            if (sendToSession(entry.getValue(), buildMediaUpdatePayload(terminalId)))
            {
                successCount++;
            }
            else
            {
                sessionsByTerminalId.remove(terminalId);
                syncTerminalOffline(terminalId);
            }
        }
        return successCount;
    }

    public BusTerminal registerTerminalRecord(String macAddress, String ipAddress, Long terminalId)
    {
        if (StringUtils.isEmpty(macAddress))
        {
            return null;
        }
        syncTerminalOnline(macAddress, ipAddress, terminalId);
        if (terminalId != null)
        {
            BusTerminal terminal = busTerminalService.selectBusTerminalByTerminalId(terminalId);
            if (terminal != null)
            {
                return terminal;
            }
        }
        return findTerminalByMac(macAddress);
    }

    public int pushCurrentCoursesToOnlineTerminals()
    {
        return pushCurrentCoursesToOnlineTerminals(null);
    }

    public int pushCurrentCoursesToOnlineTerminals(Long deptId)
    {
        int successCount = 0;
        for (Long terminalId : sessionsByTerminalId.keySet())
        {
            if (!isTerminalInDept(terminalId, deptId))
            {
                continue;
            }
            if (pushCurrentCoursesToTerminalByTerminalId(terminalId))
            {
                successCount++;
            }
        }
        for (String macAddress : sessionsByMac.keySet())
        {
            WebSocketSession session = sessionsByMac.get(macAddress);
            if (session == null || terminalIdBySessionId.containsKey(session.getId()))
            {
                continue;
            }
            if (!isSessionInDept(session, deptId))
            {
                continue;
            }
            if (pushCurrentCoursesToTerminal(macAddress))
            {
                successCount++;
            }
        }
        return successCount;
    }

    private boolean isTerminalInDept(Long terminalId, Long deptId)
    {
        if (deptId == null)
        {
            return true;
        }
        BusTerminal terminal = busTerminalService.selectBusTerminalByTerminalId(terminalId);
        return terminal != null && deptId.equals(terminal.getDeptId());
    }

    private boolean isSessionInDept(WebSocketSession session, Long deptId)
    {
        if (deptId == null)
        {
            return true;
        }
        if (session == null)
        {
            return false;
        }
        Long terminalId = terminalIdBySessionId.get(session.getId());
        if (terminalId != null)
        {
            return isTerminalInDept(terminalId, deptId);
        }
        String macAddress = macBySessionId.get(session.getId());
        BusTerminal terminal = findTerminalByMac(macAddress);
        return terminal != null && deptId.equals(terminal.getDeptId());
    }

    public int pushCurrentCoursesToTerminalsByRoomId(Long roomId)
    {
        if (roomId == null)
        {
            return 0;
        }
        BusTerminal query = new BusTerminal();
        query.setRoomId(roomId);
        List<BusTerminal> terminals = busTerminalService.selectBusTerminalList(query);
        if (terminals == null || terminals.isEmpty())
        {
            return 0;
        }
        int successCount = 0;
        for (BusTerminal terminal : terminals)
        {
            if (terminal != null && terminal.getTerminalId() != null
                    && pushCurrentCoursesToTerminalByTerminalId(terminal.getTerminalId()))
            {
                successCount++;
            }
        }
        return successCount;
    }

    public boolean pushCurrentCoursesToTerminal(String macAddress)
    {
        if (StringUtils.isEmpty(macAddress))
        {
            return false;
        }
        BusTerminal terminal = findTerminalByMac(macAddress);
        if (terminal == null || terminal.getTerminalId() == null)
        {
            log.warn("Push current courses skipped, terminal not found, macAddress={}", macAddress);
            return false;
        }
        boolean success = sendToTerminal(macAddress, buildCurrentCoursePayloadForTerminal(terminal));
        if (success)
        {
            pushLatestNoticeToTerminal(terminal.getTerminalId(), macAddress);
            pushDisplayModeToTerminal(terminal.getTerminalId());
        }
        return success;
    }

    public boolean pushCurrentCoursesToTerminalByTerminalId(Long terminalId)
    {
        if (terminalId == null)
        {
            return false;
        }
        BusTerminal terminal = busTerminalService.selectBusTerminalByTerminalId(terminalId);
        if (terminal == null || terminal.getTerminalId() == null)
        {
            log.warn("Push current courses skipped, terminal not found, terminalId={}", terminalId);
            return false;
        }
        String payload = buildCurrentCoursePayloadForTerminal(terminal);
        boolean success = sendToTerminalByTerminalId(terminalId, payload);
        if (success)
        {
            pushLatestNoticeToTerminal(terminalId, terminal.getMacAddress());
            pushDisplayModeToTerminal(terminalId);
        }
        return success;
    }

    private String buildCurrentCoursePayloadForTerminal(BusTerminal terminal)
    {
        if (externalTerminalPushDataService != null && externalTerminalPushDataService.isEnabled())
        {
            try
            {
                return externalTerminalPushDataService.buildTodayPayload(terminal);
            }
            catch (Exception e)
            {
                log.warn("Build external terminal course payload failed, fallback to local snapshot, terminalId={}, message={}",
                    terminal == null ? null : terminal.getTerminalId(), e.getMessage());
            }
        }
        return buildCurrentCoursePayload(terminal);
    }

    private String buildCurrentCoursePayload(BusTerminal terminal)
    {
        Long roomId = terminal.getRoomId() == null ? resolveDefaultRoomId() : terminal.getRoomId();
        BusRoom boundRoom = roomId == null ? null : busRoomMapper.selectBusRoomByRoomId(roomId);

        VCurrentCourse query = new VCurrentCourse();
        query.setTerminalId(terminal.getTerminalId());
        List<VCurrentCourse> courseList = vCurrentCourseService.selectVCurrentCourseList(query);

        List<Map<String, Object>> courses = new ArrayList<>();
        if (courseList != null)
        {
            int limit = Math.min(courseList.size(), 20);
            for (int i = 0; i < limit; i++)
            {
                VCurrentCourse course = courseList.get(i);
                Map<String, Object> item = new HashMap<>();
                item.put("courseId", course.getCourseId());
                item.put("title", course.getCourseName());
                item.put("className", course.getClassName());
                item.put("teacher", course.getTeacherName());
                item.put("teacherId", course.getTeacherId());
                item.put("groupCode", course.getGroupCode());
                item.put("groupName", course.getGroupName());
                item.put("time", safeTimeRange(course.getStartTime(), course.getEndTime()));
                item.put("startTime", course.getStartTime());
                item.put("endTime", course.getEndTime());
                item.put("roomId", course.getRoomId());
                item.put("roomName", course.getRoomName());
                item.put("alert", course.getRoomName() == null ? "" : ("\u6559\u5ba4\uff1a" + course.getRoomName()));
                courses.add(item);
            }
        }
        if (courses.isEmpty())
        {
            Map<String, Object> placeholder = new HashMap<>();
            placeholder.put("title", "\u6682\u65e0\u8bfe\u7a0b\u4fe1\u606f");
            placeholder.put("teacher", "");
            placeholder.put("time", "");
            placeholder.put("alert", "\u8bf7\u68c0\u67e5\u7ec8\u7aef\u7ed1\u5b9a\u6559\u5ba4\u3001\u8bfe\u7a0b\u72b6\u6001\u548c\u4e0a\u8bfe\u65f6\u95f4");
            courses.add(placeholder);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("terminalId", terminal.getTerminalId());
        data.put("roomId", roomId);
        data.put("roomName", boundRoom == null ? "" : boundRoom.getRoomName());
        data.put("roomCode", boundRoom == null ? "" : boundRoom.getRoomCode());
        data.put("seatLayout", buildSeatLayoutPayload(boundRoom));
        data.put("courses", courses);
        data.put("reservations", buildReservationPayload(terminal.getTerminalId()));
        data.put("media", buildMediaPayload(terminal.getTerminalId()));
        data.put("display", terminalDisplayService.buildDisplayModeData(terminal.getTerminalId()));
        log.info("Build terminal course payload, terminalId={}, roomId={}, courseCount={}",
            terminal.getTerminalId(), roomId, courses.size());

        Long seatCourseId = resolveSeatMapCourseId(courseList);
        if (seatCourseId != null)
        {
            boolean noSeatLayout = isNoSeatLayout(boundRoom);
            List<Map<String, Object>> seatMap = new ArrayList<>();
            ensureSeatBindings(seatCourseId);
            if (!noSeatLayout)
            {
                seatMap = busAttendanceMapper.selectSeatMapByCourseId(seatCourseId, roomId);
            }
            Map<String, Object> seatCourse = busCourseMapper.selectSeatCourseMeta(seatCourseId, roomId);
            Map<String, Object> seatCoursePayload = buildSeatCoursePayload(seatCourseId, seatCourse, seatMap);
            seatCoursePayload.put("roomId", roomId);
            seatCoursePayload.put("roomName", boundRoom == null ? seatCoursePayload.get("roomName") : boundRoom.getRoomName());
            applySeatCourseInfoToCourses(courses, seatCourseId, roomId, seatCoursePayload);
            seatCoursePayload.putAll(buildSeatLayoutPayload(boundRoom));
            data.put("seatCourseId", seatCourseId);
            data.put("seatCourse", seatCoursePayload);
            data.put("seatMap", seatMap == null ? new ArrayList<>() : seatMap);
            if (seatMap != null && !seatMap.isEmpty())
            {
                data.put("attendance", buildAttendanceStats(seatMap));
            }
            else
            {
                data.put("attendance", buildAttendanceStatsFromCourse(seatCourseId, roomId));
            }
        }
        else
        {
            data.put("seatCourseId", 0L);
            Map<String, Object> emptySeatCourse = new HashMap<>();
            emptySeatCourse.put("courseId", 0L);
            emptySeatCourse.put("courseName", "\u6682\u65e0\u8bfe\u7a0b");
            emptySeatCourse.put("canSignIn", false);
            emptySeatCourse.put("signWindowStatus", "NO_COURSE");
            emptySeatCourse.put("signWindowMessage", "no current course");
            emptySeatCourse.putAll(buildSeatLayoutPayload(boundRoom));
            data.put("seatCourse", emptySeatCourse);
            data.put("seatMap", new ArrayList<>());
            Map<String, Object> emptyAttendance = new HashMap<>();
            emptyAttendance.put("total", 0);
            emptyAttendance.put("signed", 0);
            emptyAttendance.put("late", 0);
            emptyAttendance.put("absent", 0);
            data.put("attendance", emptyAttendance);
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("cmd", "UPDATE_COURSES");
        payload.put("data", data);
        payload.put("time", System.currentTimeMillis());
        return JSONObject.toJSONString(payload);
    }

    private void ensureSeatBindings(Long courseId)
    {
        if (courseId == null)
        {
            return;
        }
        try
        {
            if (busCourseMapper.countCourseStudentsByCourseId(courseId) > 0)
            {
                busAttendanceMapper.insertMissingAttendanceFromCourseStudents(courseId);
                return;
            }
            BusCourse course = busCourseMapper.selectBusCourseByCourseId(courseId);
            if (course == null || course.getClassId() == null)
            {
                return;
            }
            if ("GROUP".equalsIgnoreCase(course.getTeachMode()))
            {
                log.info("Skip auto seat binding for group-mode course, courseId={}", courseId);
                return;
            }
            int rows = busCourseMapper.insertCourseStudentsByClass(courseId, course.getClassId());
            if (rows > 0)
            {
                busCourseMapper.deleteAttendanceByCourseId(courseId);
                busCourseMapper.insertAttendanceFromCourseStudents(courseId);
                log.info("Auto generated seat bindings before push, courseId={}, rows={}", courseId, rows);
            }
        }
        catch (Exception e)
        {
            log.warn("Auto generate seat bindings failed, courseId={}, message={}", courseId, e.getMessage());
        }
    }

    private Long resolveSeatMapCourseId(List<VCurrentCourse> courseList)
    {
        if (courseList == null || courseList.isEmpty())
        {
            return null;
        }
        LocalDateTime now = LocalDateTime.now();
        VCurrentCourse current = null;
        LocalDateTime currentStart = null;
        for (VCurrentCourse course : courseList)
        {
            if (course == null || course.getCourseId() == null)
            {
                continue;
            }
            LocalDateTime start = parseStartDateTime(course.getStartTime());
            LocalDateTime end = parseStartDateTime(course.getEndTime());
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
            return current.getCourseId();
        }

        VCurrentCourse upcoming = null;
        LocalDateTime upcomingStart = null;
        for (VCurrentCourse course : courseList)
        {
            if (course == null || course.getCourseId() == null)
            {
                continue;
            }
            LocalDateTime start = parseStartDateTime(course.getStartTime());
            if (start == null || start.isBefore(now)
                    || !start.toLocalDate().equals(now.toLocalDate()))
            {
                continue;
            }
            long displayAdvanceMinutes = resolveCourseDisplayAdvanceMinutes(course, courseList);
            if (now.isBefore(start.minusMinutes(displayAdvanceMinutes)))
            {
                continue;
            }
            if (upcoming == null || upcomingStart == null || start.isBefore(upcomingStart))
            {
                upcoming = course;
                upcomingStart = start;
            }
        }
        if (upcoming != null)
        {
            return upcoming.getCourseId();
        }
        return null;
    }

    private long resolveCourseDisplayAdvanceMinutes(VCurrentCourse course, List<VCurrentCourse> courseList)
    {
        return isFirstCourseOfPeriod(course, courseList)
            ? FIRST_PERIOD_COURSE_DISPLAY_ADVANCE_MINUTES
            : OTHER_COURSE_DISPLAY_ADVANCE_MINUTES;
    }

    private boolean isFirstCourseOfPeriod(VCurrentCourse target, List<VCurrentCourse> courseList)
    {
        LocalDateTime targetStart = parseStartDateTime(target.getStartTime());
        if (targetStart == null)
        {
            return false;
        }
        CoursePeriod targetPeriod = resolveCoursePeriod(targetStart);
        for (VCurrentCourse course : courseList)
        {
            if (course == null || course.getCourseId() == null
                    || course.getCourseId().equals(target.getCourseId()))
            {
                continue;
            }
            LocalDateTime otherStart = parseStartDateTime(course.getStartTime());
            if (otherStart != null
                    && otherStart.toLocalDate().equals(targetStart.toLocalDate())
                    && resolveCoursePeriod(otherStart) == targetPeriod
                    && otherStart.isBefore(targetStart))
            {
                return false;
            }
        }
        return true;
    }

    private CoursePeriod resolveCoursePeriod(LocalDateTime start)
    {
        LocalTime time = start.toLocalTime();
        if (time.isBefore(AFTERNOON_START))
        {
            return CoursePeriod.MORNING;
        }
        if (time.isBefore(EVENING_START))
        {
            return CoursePeriod.AFTERNOON;
        }
        return CoursePeriod.EVENING;
    }

    private LocalDateTime parseStartDateTime(String raw)
    {
        if (StringUtils.isEmpty(raw))
        {
            return null;
        }
        String text = raw.trim();
        if (text.length() >= 19)
        {
            text = text.substring(0, 19);
        }
        try
        {
            return LocalDateTime.parse(text, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private Map<String, Object> buildSeatCoursePayload(Long courseId, Map<String, Object> course, List<Map<String, Object>> seatMap)
    {
        Map<String, Object> result = new HashMap<>();
        if (course == null)
        {
            result.put("courseId", courseId);
            result.put("boundStudentCount", countBoundStudents(seatMap));
            result.putAll(buildSignWindowPayload(courseId));
            return result;
        }
        result.putAll(course);
        result.put("courseId", course.get("courseId") == null ? courseId : course.get("courseId"));

        if ("GROUP".equalsIgnoreCase(String.valueOf(result.get("teachMode"))))
        {
            result.put("groupRoomConfig", buildGroupRoomConfigJson(courseId));
        }

        Object className = course.get("className");
        Object inferredClassName = course.get("inferredClassName");
        if ((className == null || StringUtils.isEmpty(String.valueOf(className))) && inferredClassName != null)
        {
            result.put("className", inferredClassName);
            result.put("classId", course.get("inferredClassId"));
            result.put("classSource", "inferredFromStudents");
        }
        else if (className != null && StringUtils.isNotEmpty(String.valueOf(className)))
        {
            result.put("classSource", "course");
        }
        else
        {
            result.put("classSource", "none");
        }
        int boundStudentCount = countBoundStudents(seatMap);
        if (boundStudentCount == 0)
        {
            boundStudentCount = toInt(course.get("boundStudentCount"));
        }
        result.put("boundStudentCount", boundStudentCount);
        result.putAll(buildSignWindowPayload(courseId));
        return result;
    }

    private String buildGroupRoomConfigJson(Long courseId)
    {
        if (courseId == null)
        {
            return "[]";
        }
        List<Map<String, Object>> configs = new ArrayList<>();
        List<com.ruoyi.projects.domain.BusCourseGroupRoom> rows = busCourseMapper.selectCourseGroupRooms(courseId);
        if (rows != null)
        {
            for (com.ruoyi.projects.domain.BusCourseGroupRoom row : rows)
            {
                if (row == null)
                {
                    continue;
                }
                Map<String, Object> item = new HashMap<>();
                item.put("groupId", row.getGroupId());
                item.put("groupCode", row.getGroupCode());
                item.put("groupName", row.getGroupName());
                item.put("roomId", row.getRoomId());
                item.put("roomName", row.getRoomName());
                item.put("teacherId", row.getTeacherId());
                item.put("teacherName", row.getTeacherName());
                configs.add(item);
            }
        }
        return JSONObject.toJSONString(configs);
    }

    private void applySeatCourseInfoToCourses(List<Map<String, Object>> courses, Long courseId, Long roomId,
                                              Map<String, Object> seatCourse)
    {
        if (courses == null || courseId == null || seatCourse == null)
        {
            return;
        }
        Object teacherName = seatCourse.get("teacherName");
        Object teacherId = seatCourse.get("teacherId");
        Object groupCode = seatCourse.get("groupCode");
        Object groupName = seatCourse.get("groupName");
        Object boundStudentCount = seatCourse.get("boundStudentCount");
        for (Map<String, Object> course : courses)
        {
            if (course == null || !courseId.equals(toLong(course.get("courseId"))))
            {
                continue;
            }
            Long itemRoomId = toLong(course.get("roomId"));
            if (roomId != null && itemRoomId != null && !roomId.equals(itemRoomId))
            {
                continue;
            }
            if (teacherName != null && StringUtils.isNotEmpty(String.valueOf(teacherName)))
            {
                course.put("teacher", teacherName);
                course.put("teacherName", teacherName);
            }
            if (teacherId != null)
            {
                course.put("teacherId", teacherId);
            }
            if (groupCode != null)
            {
                course.put("groupCode", groupCode);
            }
            if (groupName != null)
            {
                course.put("groupName", groupName);
            }
            if (boundStudentCount != null)
            {
                course.put("boundStudentCount", boundStudentCount);
                course.put("studentCount", boundStudentCount);
                course.put("groupStudentCount", boundStudentCount);
            }
        }
    }

    private Map<String, Object> firstNonEmptyTeacher(List<Map<String, Object>> seatMap)
    {
        if (seatMap == null)
        {
            return null;
        }
        for (Map<String, Object> row : seatMap)
        {
            if (row == null)
            {
                continue;
            }
            Object teacherName = row.get("teacherName");
            if (teacherName != null && StringUtils.isNotEmpty(String.valueOf(teacherName)))
            {
                Map<String, Object> result = new HashMap<>();
                result.put("teacherId", row.get("teacherId"));
                result.put("teacherName", teacherName);
                result.put("groupCode", row.get("groupCode"));
                result.put("groupName", row.get("groupName"));
                return result;
            }
        }
        return null;
    }

    private Map<String, Object> buildSignWindowPayload(Long courseId)
    {
        SignWindow window = resolveSignWindow(courseId);
        Map<String, Object> result = new HashMap<>();
        result.put("canSignIn", window.canSignIn);
        result.put("nextSignStatus", window.nextStatus);
        result.put("signWindowStatus", window.status);
        result.put("signWindowMessage", window.message);
        result.put("signStartTime", window.startTime);
        result.put("signEndTime", window.endTime);
        result.put("previousCourseEndTime", window.previousEndTime);
        return result;
    }

    private SignWindow resolveSignWindow(Long courseId)
    {
        SignWindow result = new SignWindow();
        if (courseId == null)
        {
            result.status = "NO_COURSE";
            result.message = "course not found";
            return result;
        }
        BusCourse course = busCourseMapper.selectBusCourseByCourseId(courseId);
        if (course == null || course.getStartTime() == null)
        {
            result.status = "NO_COURSE";
            result.message = "course not found";
            return result;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = toLocalDateTime(course.getStartTime());
        LocalDateTime end = toLocalDateTime(course.getEndTime());
        LocalDateTime previousEnd = null;
        if (course.getRoomId() != null)
        {
            Date previousEndDate = busCourseMapper.selectPreviousCourseEndTime(courseId, course.getRoomId(), course.getStartTime());
            previousEnd = toLocalDateTime(previousEndDate);
        }

        result.startTime = formatDateTime(start);
        result.endTime = formatDateTime(end);
        result.previousEndTime = formatDateTime(previousEnd);

        if (previousEnd != null && now.isBefore(previousEnd))
        {
            result.status = "WAIT_PREVIOUS_COURSE_END";
            result.message = "previous course has not ended";
            return result;
        }
        if (end != null && !now.isBefore(end))
        {
            result.status = "COURSE_ENDED";
            result.message = "course has ended";
            return result;
        }
        LocalDateTime signOpenTime = start.minusMinutes(SIGN_IN_ADVANCE_MINUTES);
        if (now.isBefore(signOpenTime))
        {
            result.status = "NOT_OPEN";
            result.message = "sign-in is not open yet";
            return result;
        }

        result.canSignIn = true;
        if (now.isBefore(start))
        {
            result.nextStatus = "1";
            result.status = "EARLY_SIGN";
            result.message = "sign-in is open";
        }
        else
        {
            result.nextStatus = "2";
            result.status = "LATE_SIGN";
            result.message = "late sign-in is open";
        }
        return result;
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
        if (value == null)
        {
            return "";
        }
        return value.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    private int countBoundStudents(List<Map<String, Object>> seatMap)
    {
        int count = 0;
        if (seatMap == null)
        {
            return count;
        }
        for (Map<String, Object> row : seatMap)
        {
            Object studentId = row == null ? null : row.get("studentId");
            Object studentName = row == null ? null : row.get("studentName");
            if (studentId != null || (studentName != null && StringUtils.isNotEmpty(String.valueOf(studentName))))
            {
                count++;
            }
        }
        return count;
    }

    private Map<String, Object> buildAttendanceStats(List<Map<String, Object>> seatMap)
    {
        int total = 0;
        int signed = 0;
        int late = 0;
        for (Map<String, Object> row : seatMap)
        {
            if (row == null)
            {
                continue;
            }
            total++;
            String value = row.get("status") == null ? "" : String.valueOf(row.get("status")).trim();
            if ("1".equals(value))
            {
                signed++;
            }
            else if ("2".equals(value))
            {
                late++;
            }
        }
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", total);
        stats.put("signed", signed);
        stats.put("late", late);
        stats.put("absent", Math.max(0, total - signed - late));
        return stats;
    }

    private Map<String, Object> buildAttendanceStatsFromCourse(Long courseId, Long roomId)
    {
        Map<String, Object> stats = busAttendanceMapper.selectCourseSignSummaryByRoom(courseId, roomId);
        if (stats == null)
        {
            stats = new HashMap<>();
        }
        int total = toInt(stats.get("total"));
        int signed = toInt(stats.get("signed"));
        int late = toInt(stats.get("late"));
        int absent = stats.containsKey("absent") ? toInt(stats.get("absent")) : Math.max(0, total - signed - late);
        stats.put("total", total);
        stats.put("signed", signed);
        stats.put("late", late);
        stats.put("absent", absent);
        return stats;
    }

    private int toInt(Object value)
    {
        if (value == null)
        {
            return 0;
        }
        if (value instanceof Number)
        {
            return ((Number) value).intValue();
        }
        try
        {
            return Integer.parseInt(String.valueOf(value));
        }
        catch (Exception e)
        {
            return 0;
        }
    }

    private Long toLong(Object value)
    {
        if (value == null)
        {
            return null;
        }
        if (value instanceof Number)
        {
            return ((Number) value).longValue();
        }
        try
        {
            return Long.parseLong(String.valueOf(value));
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private void pushLatestNoticeToTerminal(Long terminalId, String macAddress)
    {
        List<BusNotice> notices = busNoticeMapper.selectActiveNoticeList(terminalId, 10);
        if (notices == null || notices.isEmpty())
        {
            return;
        }
        BusNotice notice = notices.get(0);
        Map<String, Object> data = buildNoticeMap(notice);
        List<Map<String, Object>> noticeItems = new ArrayList<>();
        for (BusNotice item : notices)
        {
            noticeItems.add(buildNoticeMap(item));
        }
        data.put("notices", noticeItems);

        Map<String, Object> payload = new HashMap<>();
        payload.put("cmd", "UPDATE_NOTICE");
        payload.put("time", System.currentTimeMillis());
        payload.put("data", data);
        String text = JSONObject.toJSONString(payload);
        if (!sendToTerminalByTerminalId(terminalId, text) && StringUtils.isNotEmpty(macAddress))
        {
            sendToTerminal(macAddress, text);
        }
    }

    private Map<String, Object> buildNoticeMap(BusNotice notice)
    {
        Map<String, Object> data = new HashMap<>();
        data.put("noticeId", notice.getNoticeId());
        data.put("noticeTitle", notice.getNoticeTitle());
        data.put("noticeContent", notice.getNoticeContent());
        data.put("noticeType", notice.getNoticeType());
        data.put("targetType", notice.getTargetType());
        data.put("targetTerminalId", notice.getTargetTerminalId());
        data.put("imageUrl", notice.getImageUrl());
        data.put("remark", notice.getRemark());
        data.put("createTime", notice.getCreateTime());
        data.put("updateTime", notice.getUpdateTime());
        return data;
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
                    for (String item : String.valueOf(url).split(","))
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

    private String buildMediaUpdatePayload(Long terminalId)
    {
        Map<String, Object> data = new HashMap<>();
        data.put("terminalId", terminalId);
        data.put("media", buildMediaPayload(terminalId));

        Map<String, Object> payload = new HashMap<>();
        payload.put("cmd", "UPDATE_MEDIA");
        payload.put("data", data);
        payload.put("time", System.currentTimeMillis());
        return JSONObject.toJSONString(payload);
    }

    private Map<String, Object> buildSeatLayoutPayload(BusRoom room)
    {
        Map<String, Object> layout = new HashMap<>();
        String type = room == null || StringUtils.isEmpty(room.getSeatLayoutType()) ? "STANDARD" : room.getSeatLayoutType();
        if ("NONE".equalsIgnoreCase(type))
        {
            layout.put("seatLayoutType", "NONE");
            layout.put("seatLayoutName", "\u65e0\u5ea7\u4f4d\u4fe1\u606f");
            layout.put("seatRows", 0);
            layout.put("seatColumns", 0);
            layout.put("seatGroupGapAfter", "");
            return layout;
        }
        boolean large = "LARGE".equalsIgnoreCase(type) || "COMPREHENSIVE".equalsIgnoreCase(type);
        Long rows = room == null ? null : room.getSeatRows();
        Long columns = room == null ? null : room.getSeatColumns();
        layout.put("seatLayoutType", type);
        layout.put("seatLayoutName", room == null || StringUtils.isEmpty(room.getSeatLayoutName())
            ? (large ? "\u7efc\u5408\u697c\u5ea7\u4f4d\u56fe" : "\u6807\u51c6\u5ea7\u4f4d\u56fe") : room.getSeatLayoutName());
        layout.put("seatRows", rows == null ? (large ? 20 : 6) : rows);
        layout.put("seatColumns", columns == null ? (large ? 15 : 8) : columns);
        layout.put("seatGroupGapAfter", room == null || StringUtils.isEmpty(room.getSeatGroupGapAfter())
            ? (large ? "3,6,9,12" : "") : room.getSeatGroupGapAfter());
        return layout;
    }

    private boolean isNoSeatLayout(BusRoom room)
    {
        return room != null && "NONE".equalsIgnoreCase(room.getSeatLayoutType());
    }

    private void registerSession(WebSocketSession session, String macAddress, Long terminalId)
    {
        WebSocketSession oldMacSession = sessionsByMac.get(macAddress);
        if (oldMacSession != null && !oldMacSession.getId().equals(session.getId()))
        {
            unregisterSession(oldMacSession);
        }
        if (terminalId != null)
        {
            WebSocketSession oldTerminalSession = sessionsByTerminalId.get(terminalId);
            if (oldTerminalSession != null && !oldTerminalSession.getId().equals(session.getId()))
            {
                unregisterSession(oldTerminalSession);
            }
        }
        String previousMac = macBySessionId.get(session.getId());
        if (StringUtils.isNotEmpty(previousMac) && !previousMac.equals(macAddress))
        {
            sessionsByMac.remove(previousMac, session);
        }
        Long previousTerminalId = terminalIdBySessionId.get(session.getId());
        if (previousTerminalId != null && (terminalId == null || !previousTerminalId.equals(terminalId)))
        {
            sessionsByTerminalId.remove(previousTerminalId, session);
        }
        sessionsByMac.put(macAddress, session);
        macBySessionId.put(session.getId(), macAddress);
        lastSeenBySessionId.put(session.getId(), System.currentTimeMillis());
        if (terminalId != null)
        {
            sessionsByTerminalId.put(terminalId, session);
            terminalIdBySessionId.put(session.getId(), terminalId);
        }
        else
        {
            terminalIdBySessionId.remove(session.getId());
        }
    }

    private void unregisterSession(WebSocketSession session)
    {
        if (session == null)
        {
            return;
        }
        String macAddress = macBySessionId.remove(session.getId());
        Long terminalId = terminalIdBySessionId.remove(session.getId());
        lastSeenBySessionId.remove(session.getId());
        if (StringUtils.isNotEmpty(macAddress))
        {
            sessionsByMac.remove(macAddress, session);
            if (!isTerminalOnline(terminalId, macAddress))
            {
                syncTerminalOffline(macAddress);
            }
        }
        if (terminalId != null)
        {
            sessionsByTerminalId.remove(terminalId, session);
            if (!isTerminalOnline(terminalId, macAddress))
            {
                syncTerminalOffline(terminalId);
            }
        }
        sendLocksBySessionId.remove(session.getId());
    }

    private boolean sendToSession(WebSocketSession session, String payload)
    {
        if (session == null || !session.isOpen())
        {
            return false;
        }
        try
        {
            Object sendLock = sendLocksBySessionId.computeIfAbsent(session.getId(), key -> new Object());
            synchronized (sendLock)
            {
                if (!session.isOpen())
                {
                    return false;
                }
                session.sendMessage(new TextMessage(payload));
            }
            return true;
        }
        catch (IOException | IllegalStateException e)
        {
            log.warn("Terminal websocket send failed, sessionId={}, message={}", session.getId(), e.getMessage());
            return false;
        }
    }

    private void syncTerminalOnline(String macAddress, String ipAddress, Long terminalId)
    {
        if (terminalId != null && bindOnlineTerminalByReportedId(macAddress, ipAddress, terminalId))
        {
            return;
        }
        BusTerminal query = new BusTerminal();
        query.setMacAddress(macAddress);
        List<BusTerminal> exists = busTerminalService.selectBusTerminalList(query);
        if (exists == null || exists.isEmpty())
        {
            BusTerminal terminal = new BusTerminal();
            terminal.setMacAddress(macAddress);
            terminal.setIpAddress(ipAddress);
            terminal.setDeviceName(defaultDeviceName(macAddress));
            terminal.setStatus("0");
            terminal.setRemark("WebSocket auto registered");
            insertTerminalInternal(terminal);
            return;
        }
        BusTerminal target = exists.get(0);
        target.setIpAddress(ipAddress);
        if (StringUtils.isEmpty(target.getDeviceName()))
        {
            target.setDeviceName(defaultDeviceName(macAddress));
        }
        target.setStatus("0");
        updateTerminalInternal(target);
    }

    private boolean bindOnlineTerminalByReportedId(String macAddress, String ipAddress, Long terminalId)
    {
        BusTerminal target = busTerminalService.selectBusTerminalByTerminalId(terminalId);
        if (target != null)
        {
            target.setMacAddress(macAddress);
            target.setIpAddress(ipAddress);
            if (StringUtils.isEmpty(target.getDeviceName()))
            {
                target.setDeviceName(defaultDeviceName(macAddress));
            }
            target.setStatus("0");
            target.setRemark("WebSocket registered");
            updateTerminalInternal(target);
            removeDuplicateMacRecords(macAddress, terminalId);
            return true;
        }
        BusTerminal terminal = new BusTerminal();
        terminal.setTerminalId(terminalId);
        terminal.setMacAddress(macAddress);
        terminal.setIpAddress(ipAddress);
        terminal.setDeviceName(defaultDeviceName(macAddress));
        terminal.setStatus("0");
        terminal.setRemark("WebSocket auto registered with reported id");
        insertTerminalInternal(terminal);
        removeDuplicateMacRecords(macAddress, terminalId);
        return true;
    }

    private BusTerminal findTerminalByMac(String macAddress)
    {
        BusTerminal query = new BusTerminal();
        query.setMacAddress(macAddress);
        List<BusTerminal> exists = busTerminalService.selectBusTerminalList(query);
        if (exists == null || exists.isEmpty())
        {
            return null;
        }
        return exists.get(0);
    }

    private void syncTerminalOffline(String macAddress)
    {
        BusTerminal terminal = findTerminalByMac(macAddress);
        if (terminal != null)
        {
            terminal.setStatus("1");
            updateTerminalInternal(terminal);
        }
    }

    private void syncTerminalOffline(Long terminalId)
    {
        if (terminalId == null)
        {
            return;
        }
        BusTerminal terminal = busTerminalService.selectBusTerminalByTerminalId(terminalId);
        if (terminal != null)
        {
            terminal.setStatus("1");
            terminal.setRemark("WebSocket offline");
            updateTerminalInternal(terminal);
        }
    }

    private void cleanupClosedSessions()
    {
        for (Map.Entry<String, WebSocketSession> entry : sessionsByMac.entrySet())
        {
            WebSocketSession session = entry.getValue();
            if (session == null || !session.isOpen())
            {
                if (session == null)
                {
                    sessionsByMac.remove(entry.getKey());
                    syncTerminalOffline(entry.getKey());
                }
                else
                {
                    unregisterSession(session);
                }
            }
        }
        for (Map.Entry<Long, WebSocketSession> entry : sessionsByTerminalId.entrySet())
        {
            WebSocketSession session = entry.getValue();
            if (session == null || !session.isOpen())
            {
                if (session == null)
                {
                    sessionsByTerminalId.remove(entry.getKey());
                    syncTerminalOffline(entry.getKey());
                }
                else
                {
                    unregisterSession(session);
                }
            }
        }
    }

    @Scheduled(fixedDelay = 30000)
    public void cleanupInactiveSessions()
    {
        cleanupClosedSessions();
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Long> entry : lastSeenBySessionId.entrySet())
        {
            Long lastSeen = entry.getValue();
            if (lastSeen != null && now - lastSeen <= SESSION_INACTIVE_TIMEOUT_MS)
            {
                continue;
            }
            String sessionId = entry.getKey();
            WebSocketSession session = findSessionBySessionId(sessionId);
            log.info("Terminal websocket inactive, sessionId={}, lastSeen={}", sessionId, lastSeen);
            if (session != null)
            {
                closeQuietly(session);
                unregisterSession(session);
            }
            else
            {
                removeSessionMappings(sessionId);
            }
        }
    }

    private WebSocketSession findSessionBySessionId(String sessionId)
    {
        String macAddress = macBySessionId.get(sessionId);
        if (StringUtils.isNotEmpty(macAddress))
        {
            WebSocketSession session = sessionsByMac.get(macAddress);
            if (session != null && sessionId.equals(session.getId()))
            {
                return session;
            }
        }
        Long terminalId = terminalIdBySessionId.get(sessionId);
        if (terminalId != null)
        {
            WebSocketSession session = sessionsByTerminalId.get(terminalId);
            if (session != null && sessionId.equals(session.getId()))
            {
                return session;
            }
        }
        return null;
    }

    private void removeSessionMappings(String sessionId)
    {
        String macAddress = macBySessionId.remove(sessionId);
        Long terminalId = terminalIdBySessionId.remove(sessionId);
        lastSeenBySessionId.remove(sessionId);
        sendLocksBySessionId.remove(sessionId);
        if (StringUtils.isNotEmpty(macAddress))
        {
            WebSocketSession session = sessionsByMac.get(macAddress);
            if (session != null && sessionId.equals(session.getId()))
            {
                sessionsByMac.remove(macAddress, session);
            }
        }
        if (terminalId != null)
        {
            WebSocketSession session = sessionsByTerminalId.get(terminalId);
            if (session != null && sessionId.equals(session.getId()))
            {
                sessionsByTerminalId.remove(terminalId, session);
            }
        }
        if (!isTerminalOnline(terminalId, macAddress))
        {
            if (terminalId != null)
            {
                syncTerminalOffline(terminalId);
            }
            else if (StringUtils.isNotEmpty(macAddress))
            {
                syncTerminalOffline(macAddress);
            }
        }
    }

    private void closeQuietly(WebSocketSession session)
    {
        try
        {
            if (session != null && session.isOpen())
            {
                session.close(CloseStatus.SESSION_NOT_RELIABLE);
            }
        }
        catch (IOException e)
        {
            log.warn("Close inactive terminal websocket failed, sessionId={}, message={}",
                session == null ? null : session.getId(), e.getMessage());
        }
    }

    private String resolveClientIp(WebSocketSession session, JSONObject json)
    {
        String ipInPayload = json.getString("ipAddress");
        if (StringUtils.isNotEmpty(ipInPayload))
        {
            return ipInPayload;
        }
        if (session.getRemoteAddress() == null || session.getRemoteAddress().getAddress() == null)
        {
            return null;
        }
        return session.getRemoteAddress().getAddress().getHostAddress();
    }

    private String defaultDeviceName(String macAddress)
    {
        if (StringUtils.isEmpty(macAddress))
        {
            return "Terminal";
        }
        int len = macAddress.length();
        String suffix = len > 6 ? macAddress.substring(len - 6) : macAddress;
        return "Terminal-" + suffix;
    }

    private Long resolveDefaultRoomId()
    {
        try
        {
            Long defaultRoomId = busRoomMapper.selectDefaultRoomId();
            if (defaultRoomId != null)
            {
                return defaultRoomId;
            }
            return busRoomMapper.selectAnyRoomId();
        }
        catch (Exception e)
        {
            log.warn("Resolve default room failed: {}", e.getMessage());
            return null;
        }
    }

    private int insertTerminalInternal(BusTerminal terminal)
    {
        if (terminal == null)
        {
            return 0;
        }
        if (terminal.getTerminalId() == null)
        {
            Long maxId = busTerminalMapper.selectMaxTerminalId();
            terminal.setTerminalId(maxId == null ? 100001L : maxId + 1L);
        }
        applyTerminalDeptFromRoom(terminal);
        if (terminal.getCreateTime() == null)
        {
            terminal.setCreateTime(new Date());
        }
        return busTerminalMapper.insertBusTerminal(terminal);
    }

    private int updateTerminalInternal(BusTerminal terminal)
    {
        if (terminal == null || terminal.getTerminalId() == null)
        {
            return 0;
        }
        applyTerminalDeptFromRoom(terminal);
        return busTerminalMapper.updateBusTerminal(terminal);
    }

    private void applyTerminalDeptFromRoom(BusTerminal terminal)
    {
        if (terminal == null || terminal.getRoomId() == null)
        {
            return;
        }
        BusRoom room = busRoomMapper.selectBusRoomByRoomId(terminal.getRoomId());
        if (room != null && room.getDeptId() != null)
        {
            terminal.setDeptId(room.getDeptId());
        }
    }

    private void removeDuplicateMacRecords(String macAddress, Long keepTerminalId)
    {
        if (StringUtils.isEmpty(macAddress) || keepTerminalId == null)
        {
            return;
        }
        BusTerminal query = new BusTerminal();
        query.setMacAddress(macAddress);
        List<BusTerminal> exists = busTerminalService.selectBusTerminalList(query);
        if (exists == null)
        {
            return;
        }
        for (BusTerminal terminal : exists)
        {
            if (terminal != null && terminal.getTerminalId() != null && !keepTerminalId.equals(terminal.getTerminalId()))
            {
                busTerminalMapper.deleteBusTerminalByTerminalId(terminal.getTerminalId());
            }
        }
    }

    private void handleTerminalCommand(WebSocketSession session, JSONObject json, String cmd, String macAddress, Long terminalId)
    {
        String resolvedMac = StringUtils.isNotEmpty(macAddress) ? macAddress : macBySessionId.get(session.getId());
        Long resolvedTerminalId = terminalId == null ? terminalIdBySessionId.get(session.getId()) : terminalId;
        if (StringUtils.isNotEmpty(resolvedMac))
        {
            registerSession(session, resolvedMac, resolvedTerminalId);
            syncTerminalOnline(resolvedMac, resolveClientIp(session, json), resolvedTerminalId);
            BusTerminal syncedTerminal = findTerminalByMac(resolvedMac);
            if (syncedTerminal != null && syncedTerminal.getTerminalId() != null)
            {
                resolvedTerminalId = syncedTerminal.getTerminalId();
                registerSession(session, resolvedMac, resolvedTerminalId);
                if ("REGISTER_TERMINAL".equalsIgnoreCase(cmd))
                {
                    sendRegisterResult(session, syncedTerminal);
                    pushCurrentCoursesToTerminalByTerminalId(resolvedTerminalId);
                    return;
                }
            }
        }
        if ("PULL_CURRENT_DATA".equalsIgnoreCase(cmd))
        {
            if (resolvedTerminalId != null && pushCurrentCoursesToTerminalByTerminalId(resolvedTerminalId))
            {
                return;
            }
            if (StringUtils.isNotEmpty(resolvedMac))
            {
                pushCurrentCoursesToTerminal(resolvedMac);
            }
            return;
        }
        if ("UPDATE_APP_STATUS".equalsIgnoreCase(cmd))
        {
            Long taskId = json.getLong("taskId");
            String updateStatus = json.getString("updateStatus");
            Integer progress = json.getInteger("progress");
            String message = json.getString("message");
            if (taskId != null && StringUtils.isNotEmpty(updateStatus))
            {
                appUpdateTaskMapper.updateTaskStatus(taskId, updateStatus, progress, message);
                log.info("Application update status, terminalId={}, taskId={}, status={}, progress={}",
                    resolvedTerminalId, taskId, updateStatus, progress);
            }
            return;
        }
        if ("REPORT_APP_VERSION".equalsIgnoreCase(cmd))
        {
            Long versionCode = json.getLong("versionCode");
            String versionName = json.getString("versionName");
            if (resolvedTerminalId != null && versionCode != null)
            {
                busTerminalMapper.updateAppVersionReport(resolvedTerminalId, versionCode, versionName);
                appUpdateTaskMapper.confirmTaskSuccess(resolvedTerminalId, versionCode,
                    "\u7ec8\u7aef\u5df2\u4e0a\u62a5\u5b89\u88c5\u540e\u7684\u8f6f\u4ef6\u7248\u672c");
                log.info("Application version reported, terminalId={}, versionCode={}, versionName={}",
                    resolvedTerminalId, versionCode, versionName);
            }
            return;
        }
        if ("SCREEN_BACKLIGHT_STATUS".equalsIgnoreCase(cmd))
        {
            Long commandId = json.getLong("commandId");
            Boolean enabled = json.getBoolean("enabled");
            Integer resultCode = json.getInteger("resultCode");
            String message = json.getString("message");
            if (resolvedTerminalId != null && enabled != null && resultCode != null)
            {
                busTerminalMapper.updateScreenBacklightReport(resolvedTerminalId, enabled, resultCode, message);
                if (commandId != null)
                {
                    String commandStatus = resultCode == 0 ? "SUCCESS" : "FAILED";
                    terminalScreenCommandMapper.updateExecutionResult(commandId, resolvedTerminalId,
                        commandStatus, resultCode, message);
                }
                log.info("Screen backlight status, terminalId={}, commandId={}, enabled={}, resultCode={}",
                    resolvedTerminalId, commandId, enabled, resultCode);
            }
            return;
        }
        if ("CARD_SIGN".equalsIgnoreCase(cmd))
        {
            // 新刷卡签到入口：卡号 -> 宿舍床铺 -> 本期学员 -> bus_attendance。
            // 这条链路服务于外部接口推送模式，不再依赖旧的 bus_course_student 座位绑定表。
            CardSignRequest request = new CardSignRequest();
            request.setCourseId(json.getLong("courseId"));
            request.setClassId(json.getLong("classId"));
            request.setClassroomId(json.getLong("classroomId"));
            request.setTerminalId(json.getLong("terminalId"));
            request.setCardNumber(firstNonEmpty(
                json.getString("cardNumber"),
                json.getString("physicalCode"),
                json.getString("cardNo"),
                json.getString("cardId")
            ));
            request.setSignSource(StringUtils.isNotEmpty(json.getString("signSource"))
                ? json.getString("signSource") : "ANDROID_DOORPLATE_CARD");

            if (request.getTerminalId() == null)
            {
                request.setTerminalId(resolvedTerminalId);
            }
            if (request.getClassroomId() == null)
            {
                request.setClassroomId(resolveTerminalRoomId(request.getTerminalId()));
            }

            CardSignResult result;
            try
            {
                result = cardSignService.sign(request);
            }
            catch (Exception e)
            {
                log.warn("Card sign failed, terminalId={}, cardNumber={}, message={}",
                    request.getTerminalId(), request.getCardNumber(), e.getMessage());
                result = CardSignResult.fail(e.getMessage());
                result.setCourseId(request.getCourseId());
                result.setClassId(request.getClassId());
                result.setClassroomId(request.getClassroomId());
                result.setTerminalId(request.getTerminalId());
                result.setCardNumber(request.getCardNumber());
            }

            sendCardSignResult(session, result);
            if (result.isSuccess() && !result.isDuplicate())
            {
                if (request.getTerminalId() != null)
                {
                    pushCurrentCoursesToTerminalByTerminalId(request.getTerminalId());
                }
                else if (StringUtils.isNotEmpty(resolvedMac))
                {
                    pushCurrentCoursesToTerminal(resolvedMac);
                }
            }
            return;
        }
        if ("UPDATE_SEAT_STATUS".equalsIgnoreCase(cmd))
        {
            Long courseId = json.getLong("courseId");
            String seatNumber = json.getString("seatNumber");
            Integer seatRow = json.getInteger("seatRow");
            Integer seatCol = json.getInteger("seatCol");
            String seatStatus = json.getString("status");
            Long signTerminalId = json.getLong("terminalId");
            if (signTerminalId == null)
            {
                signTerminalId = resolvedTerminalId;
            }
            String signSource = StringUtils.isNotEmpty(json.getString("signSource")) ? json.getString("signSource") : "ANDROID_DOORPLATE";
            try
            {
                SeatPositionUtils.SeatPosition seatPosition = SeatPositionUtils.normalizeSeatPosition(seatRow, seatCol, seatNumber);
                seatRow = seatPosition.getSeatRow();
                seatCol = seatPosition.getSeatCol();
                seatNumber = seatPosition.getSeatNumber();
            }
            catch (Exception e)
            {
                sendSignResult(session, false, courseId, seatNumber, 0, e.getMessage());
                return;
            }
            if (courseId == null || StringUtils.isEmpty(seatNumber) || StringUtils.isEmpty(seatStatus))
            {
                sendSignResult(session, false, courseId, seatNumber, 0, "missing required sign fields");
                return;
            }
            SignWindow signWindow = resolveSignWindow(courseId);
            if (!signWindow.canSignIn)
            {
                log.info("Seat status update rejected, courseId={}, seatNumber={}, status={}, reason={}",
                    courseId, seatNumber, seatStatus, signWindow.status);
                sendSignResult(session, false, courseId, seatNumber, 0, signWindow.message);
                return;
            }
            seatStatus = signWindow.nextStatus;
            Long signRoomId = resolveTerminalRoomId(signTerminalId);
            int updated = busAttendanceMapper.updateAttendanceStatusByCourseAndSeat(
                courseId, signRoomId, seatNumber, seatRow, seatCol, seatStatus, signTerminalId, signSource);
            if (updated <= 0)
            {
                updated = busAttendanceMapper.insertAttendanceFromCourseSeat(
                    courseId, signRoomId, seatNumber, seatRow, seatCol, seatStatus, signTerminalId, signSource);
            }
            log.info("Seat status update, courseId={}, seatNumber={}, status={}, terminalId={}, updated={}", courseId, seatNumber, seatStatus, signTerminalId, updated);
            sendSignResult(session, updated > 0, courseId, seatNumber, updated, updated > 0 ? "saved" : "seat binding not found");
            if (updated > 0)
            {
                if (resolvedTerminalId != null)
                {
                    pushCurrentCoursesToTerminalByTerminalId(resolvedTerminalId);
                }
                else if (StringUtils.isNotEmpty(resolvedMac))
                {
                    pushCurrentCoursesToTerminal(resolvedMac);
                }
            }
        }
    }

    /**
     * 从多个候选字段中取第一个非空字符串。
     *
     * <p>不同读卡器/安卓版本可能把物理卡号命名为 cardNumber、physicalCode、cardNo 等，
     * 这里统一收敛成后端使用的 cardNumber。</p>
     */
    private String firstNonEmpty(String... values)
    {
        if (values == null)
        {
            return null;
        }
        for (String value : values)
        {
            if (StringUtils.isNotEmpty(value))
            {
                return value;
            }
        }
        return null;
    }

    private Long resolveTerminalRoomId(Long terminalId)
    {
        if (terminalId == null)
        {
            return null;
        }
        BusTerminal terminal = busTerminalService.selectBusTerminalByTerminalId(terminalId);
        return terminal == null ? null : terminal.getRoomId();
    }

    private static class SignWindow
    {
        private boolean canSignIn = false;
        private String nextStatus = "0";
        private String status = "NOT_READY";
        private String message = "sign-in is not available";
        private String startTime = "";
        private String endTime = "";
        private String previousEndTime = "";
    }

    private enum CoursePeriod
    {
        MORNING,
        AFTERNOON,
        EVENING
    }

    private void sendSignResult(WebSocketSession session, boolean success, Long courseId, String seatNumber, int affectedRows, String message)
    {
        Map<String, Object> data = new HashMap<>();
        data.put("success", success);
        data.put("courseId", courseId);
        data.put("seatNumber", seatNumber);
        data.put("affectedRows", affectedRows);
        data.put("message", message);

        Map<String, Object> payload = new HashMap<>();
        payload.put("cmd", "SIGN_RESULT");
        payload.put("time", System.currentTimeMillis());
        payload.put("data", data);
        sendToSession(session, JSONObject.toJSONString(payload));
    }

    /**
     * 发送刷卡签到结果。
     *
     * <p>命令仍然使用 SIGN_RESULT，保持安卓端已有处理入口不变；
     * data 中额外返回 cardNumber、studentId、dormRoomId、bedType 等新链路字段。</p>
     */
    private void sendCardSignResult(WebSocketSession session, CardSignResult result)
    {
        if (result == null)
        {
            result = CardSignResult.fail("签到处理结果为空");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("success", result.isSuccess());
        data.put("duplicate", result.isDuplicate());
        data.put("courseId", result.getCourseId());
        data.put("classId", result.getClassId());
        data.put("classroomId", result.getClassroomId());
        data.put("terminalId", result.getTerminalId());
        data.put("studentId", result.getStudentId());
        data.put("studentName", result.getStudentName());
        data.put("cardNumber", result.getCardNumber());
        data.put("dormRoomId", result.getDormRoomId());
        data.put("bedType", result.getBedType());
        data.put("seatNumber", result.getSeatNumber());
        data.put("status", result.getStatus());
        data.put("affectedRows", result.getAffectedRows());
        data.put("message", result.getMessage());

        Map<String, Object> payload = new HashMap<>();
        payload.put("cmd", "SIGN_RESULT");
        payload.put("time", System.currentTimeMillis());
        payload.put("data", data);
        sendToSession(session, JSONObject.toJSONString(payload));
    }

    private void sendRegisterResult(WebSocketSession session, BusTerminal terminal)
    {
        if (session == null || terminal == null)
        {
            return;
        }
        Map<String, Object> data = new HashMap<>();
        data.put("terminalId", terminal.getTerminalId());
        data.put("macAddress", terminal.getMacAddress());
        data.put("deviceName", terminal.getDeviceName());
        data.put("roomId", terminal.getRoomId());
        data.put("status", terminal.getStatus());

        Map<String, Object> payload = new HashMap<>();
        payload.put("cmd", "REGISTER_RESULT");
        payload.put("time", System.currentTimeMillis());
        payload.put("data", data);
        sendToSession(session, JSONObject.toJSONString(payload));
    }
}
