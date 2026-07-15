package com.ruoyi.projects.external.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.external.client.ExternalSignageApiClient;
import com.ruoyi.projects.external.domain.AttendanceBatchUpdateRequest;
import com.ruoyi.projects.external.domain.AttendanceManualUpdateRequest;
import com.ruoyi.projects.external.domain.ExternalStudentSeatDto;
import com.ruoyi.projects.external.mapper.ExternalAttendanceMapper;
import com.ruoyi.projects.external.service.ExternalAttendanceService;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 签到管理服务实现。 */
@Service
public class ExternalAttendanceServiceImpl implements ExternalAttendanceService
{
    private static final List<String> ALLOWED_STATUS = Arrays.asList("0", "1", "2", "3", "4");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private ExternalAttendanceMapper attendanceMapper;

    @Autowired
    private ExternalSignageApiClient apiClient;

    @Override
    public List<Map<String, Object>> listAttendance(Long courseId, Long classId, Long classroomId)
    {
        if (courseId == null || classId == null || classroomId == null)
        {
            throw new ServiceException("缺少课程 ID、班级 ID 或教室 ID");
        }
        // 应到名单必须以对方系统的实际教室座位数据为准。
        List<ExternalStudentSeatDto> seats = apiClient.listStudentSeats(classroomId, classId).stream()
            .filter(this::isRealStudentSeat)
            .collect(Collectors.toList());
        if (seats.isEmpty())
        {
            return new ArrayList<>();
        }

        List<Long> studentIds = seats.stream().map(ExternalStudentSeatDto::getStuId)
            .distinct().collect(Collectors.toList());
        Map<Long, Map<String, Object>> attendanceByStudent = indexByStudent(
            attendanceMapper.selectLatestAttendances(courseId, classId, classroomId, studentIds));
        // 仅补充本地已维护的卡、宿舍和床位；没有本地绑定也必须显示外部学员。
        Map<Long, Map<String, Object>> cardBedByStudent = indexByStudent(
            attendanceMapper.selectLocalCardBedBindings(classId, studentIds));

        List<Map<String, Object>> result = new ArrayList<>();
        for (ExternalStudentSeatDto seat : seats)
        {
            Long studentId = seat.getStuId();
            Map<String, Object> attendance = attendanceByStudent.get(studentId);
            Map<String, Object> cardBed = cardBedByStudent.get(studentId);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("studentId", studentId);
            row.put("studentName", StringUtils.defaultIfBlank(seat.getStudentName(), "Student" + studentId));
            row.put("seatNumber", StringUtils.defaultIfBlank(seat.getSeatNumber(), seat.getSeat()));
            row.put("dormRoomId", value(cardBed, "dormRoomId"));
            row.put("bedType", value(cardBed, "bedType"));
            row.put("cardNumber", value(cardBed, "cardNumber"));
            row.put("attendanceId", value(attendance, "attendanceId"));
            row.put("status", attendance == null ? "0" : StringUtils.defaultIfBlank(stringValue(attendance.get("status")), "0"));
            row.put("signTime", value(attendance, "signTime"));
            row.put("terminalId", value(attendance, "terminalId"));
            row.put("signSource", value(attendance, "signSource"));
            row.put("remark", value(attendance, "remark"));
            result.add(row);
        }
        return result;
    }

    @Override
    public int manualUpdate(AttendanceManualUpdateRequest request, String operatorName)
    {
        validate(request);
        ExternalStudentSeatDto student = findExternalStudentSeat(
            request.getClassroomId(), request.getClassId(), request.getStudentId());
        if (student == null)
        {
            throw new ServiceException("该学员不属于当前班级，不能修改签到记录");
        }

        LocalDateTime signTime = resolveSignTime(request);
        String remark = buildRemark(request.getRemark(), operatorName);
        Map<String, Object> existing = attendanceMapper.selectAttendance(
            request.getCourseId(), request.getClassId(), request.getClassroomId(), request.getStudentId());
        if (existing != null && existing.get("attendanceId") != null)
        {
            return attendanceMapper.updateAttendanceById(toLong(existing.get("attendanceId")),
                request.getStatus(), signTime, remark);
        }

        return attendanceMapper.insertManualAttendance(request.getCourseId(), request.getClassId(), request.getClassroomId(),
            request.getStudentId(), StringUtils.defaultIfBlank(student.getSeatNumber(), student.getSeat()),
            request.getStatus(), signTime, remark);
    }

    /**
     * 对选中学员统一修改签到状态。外部座位接口只请求一次，保证批量名单与当前教室应到名单一致。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int manualBatchUpdate(AttendanceBatchUpdateRequest request, String operatorName)
    {
        validateBatch(request);
        Set<Long> requestedIds = new HashSet<>(request.getStudentIds());
        Map<Long, ExternalStudentSeatDto> seatsByStudentId = apiClient
            .listStudentSeats(request.getClassroomId(), request.getClassId()).stream()
            .filter(this::isRealStudentSeat)
            .collect(Collectors.toMap(ExternalStudentSeatDto::getStuId, item -> item, (left, right) -> left));
        if (!seatsByStudentId.keySet().containsAll(requestedIds))
        {
            throw new ServiceException("选中学员中存在不属于当前教室、班级应到名单的数据");
        }

        AttendanceManualUpdateRequest timeRequest = new AttendanceManualUpdateRequest();
        timeRequest.setStatus(request.getStatus());
        timeRequest.setSignTime(request.getSignTime());
        LocalDateTime signTime = resolveSignTime(timeRequest);
        String remark = buildRemark(request.getRemark(), operatorName);
        int affected = 0;
        for (Long studentId : requestedIds)
        {
            Map<String, Object> existing = attendanceMapper.selectAttendance(
                request.getCourseId(), request.getClassId(), request.getClassroomId(), studentId);
            if (existing != null && existing.get("attendanceId") != null)
            {
                affected += attendanceMapper.updateAttendanceById(toLong(existing.get("attendanceId")),
                    request.getStatus(), signTime, remark);
            }
            else
            {
                ExternalStudentSeatDto seat = seatsByStudentId.get(studentId);
                affected += attendanceMapper.insertManualAttendance(request.getCourseId(), request.getClassId(),
                    request.getClassroomId(), studentId, StringUtils.defaultIfBlank(seat.getSeatNumber(), seat.getSeat()),
                    request.getStatus(), signTime, remark);
            }
        }
        return affected;
    }

    private ExternalStudentSeatDto findExternalStudentSeat(Long classroomId, Long classId, Long studentId)
    {
        return apiClient.listStudentSeats(classroomId, classId).stream()
            .filter(this::isRealStudentSeat)
            .filter(item -> studentId.equals(item.getStuId()))
            .findFirst()
            .orElse(null);
    }

    private boolean isRealStudentSeat(ExternalStudentSeatDto seat)
    {
        return seat != null && !Integer.valueOf(1).equals(seat.getCanceled()) && seat.getStuId() != null;
    }

    private Map<Long, Map<String, Object>> indexByStudent(List<Map<String, Object>> rows)
    {
        Map<Long, Map<String, Object>> result = new HashMap<>();
        for (Map<String, Object> row : rows)
        {
            if (row.get("studentId") != null)
            {
                result.put(toLong(row.get("studentId")), row);
            }
        }
        return result;
    }

    private Object value(Map<String, Object> row, String key)
    {
        return row == null ? null : row.get(key);
    }

    private void validate(AttendanceManualUpdateRequest request)
    {
        if (request == null || request.getCourseId() == null || request.getClassId() == null
            || request.getClassroomId() == null || request.getStudentId() == null)
        {
            throw new ServiceException("课程、班级、教室和学员不能为空");
        }
        if (!ALLOWED_STATUS.contains(request.getStatus()))
        {
            throw new ServiceException("无效的签到状态");
        }
    }

    private void validateBatch(AttendanceBatchUpdateRequest request)
    {
        if (request == null || request.getCourseId() == null || request.getClassId() == null
            || request.getClassroomId() == null || request.getStudentIds() == null || request.getStudentIds().isEmpty())
        {
            throw new ServiceException("课程、班级、教室和选中学员不能为空");
        }
        if (!ALLOWED_STATUS.contains(request.getStatus()))
        {
            throw new ServiceException("无效的签到状态");
        }
    }

    /** 未签到、请假不保留签到时间；其他状态默认使用当前时间。 */
    private LocalDateTime resolveSignTime(AttendanceManualUpdateRequest request)
    {
        if ("0".equals(request.getStatus()) || "3".equals(request.getStatus()))
        {
            return null;
        }
        if (StringUtils.isBlank(request.getSignTime()))
        {
            return LocalDateTime.now();
        }
        String rawTime = request.getSignTime().trim();
        // 兼容前端日期组件、Kingbase timestamp 小数秒和 ISO 本地时间三种常见格式。
        String normalizedTime = rawTime.replace('T', ' ');
        int fractionIndex = normalizedTime.indexOf('.');
        if (fractionIndex >= 0)
        {
            normalizedTime = normalizedTime.substring(0, fractionIndex);
        }
        try
        {
            return LocalDateTime.parse(normalizedTime, DATE_TIME);
        }
        catch (Exception e)
        {
            try
            {
                // Kingbase 读取 timestamp 时可能返回 2026-07-10 16:35:31.0，
                // Timestamp.valueOf 可兼容秒后的小数部分。
                return Timestamp.valueOf(rawTime.replace('T', ' ')).toLocalDateTime();
            }
            catch (Exception ignored)
            {
                throw new ServiceException("签到时间格式应为 yyyy-MM-dd HH:mm:ss");
            }
        }
    }

    private String buildRemark(String remark, String operatorName)
    {
        String prefix = "管理员手动修改" + (StringUtils.isBlank(operatorName) ? "" : "，操作人=" + operatorName);
        return StringUtils.isBlank(remark) ? prefix : prefix + "，备注=" + remark.trim();
    }

    private Long toLong(Object value)
    {
        return value instanceof Number ? ((Number) value).longValue() : Long.valueOf(String.valueOf(value));
    }

    private String stringValue(Object value)
    {
        return value == null ? null : String.valueOf(value);
    }
}
