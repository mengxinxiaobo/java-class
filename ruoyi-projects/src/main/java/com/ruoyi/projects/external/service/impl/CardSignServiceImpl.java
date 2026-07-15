package com.ruoyi.projects.external.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.external.client.ExternalSignageApiClient;
import com.ruoyi.projects.external.domain.CardSignRequest;
import com.ruoyi.projects.external.domain.CardSignResult;
import com.ruoyi.projects.external.domain.ExternalCourseScheduleDto;
import com.ruoyi.projects.external.mapper.CardSignMapper;
import com.ruoyi.projects.external.service.CardSignService;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 刷卡签到服务实现。
 *
 * <p>这个服务是新外部接口链路下的签到入口，刻意不依赖 bus_course_student。
 * 旧逻辑是“课程 + 教室座位 -> 学员”，新逻辑是“卡号 -> 宿舍床铺 -> 本期学员”。</p>
 */
@Service
public class CardSignServiceImpl implements CardSignService
{
    /** 签到提前开放分钟数：开课前 30 分钟允许刷卡。 */
    private static final long SIGN_IN_ADVANCE_MINUTES = 30L;

    /** 本系统中正常签到状态。 */
    private static final String STATUS_SIGNED = "1";

    /** 本系统中迟到签到状态。 */
    private static final String STATUS_LATE = "2";

    @Autowired
    private CardSignMapper cardSignMapper;

    @Autowired
    private ExternalSignageApiClient apiClient;

    @Override
    public CardSignResult sign(CardSignRequest request)
    {
        // 1. 基础参数校验。刷卡签到必须能确定课程、班级、教室、卡号。
        validateRequest(request);
        String cardNumber = normalizeCardNumber(request.getCardNumber());

        // 2. 校验课程是否存在，并根据课程时间判断本次签到应记为正常/迟到。
        SignWindow window = resolveSignWindow(request);
        if (!window.canSignIn)
        {
            return failWithBase(request, cardNumber, window.message);
        }

        // 3. 校验卡主表。这里确认“这张卡在系统中存在且启用”。
        Map<String, Object> card = cardSignMapper.selectCardByNumber(cardNumber);
        if (card == null || card.isEmpty())
        {
            return failWithBase(request, cardNumber, "卡不存在");
        }
        String cardStatus = safe(card.get("status"));
        if (StringUtils.isNotBlank(cardStatus) && !"1".equals(cardStatus))
        {
            return failWithBase(request, cardNumber, "卡已停用");
        }

        // 4. 查询卡与宿舍床铺的固定绑定关系。
        Map<String, Object> bed = cardSignMapper.selectActiveCardBedByNumber(cardNumber);
        if (bed == null || bed.isEmpty())
        {
            return failWithBase(request, cardNumber, "卡未绑定床铺");
        }
        Long dormRoomId = toLong(bed.get("roomId"));
        String bedType = safe(bed.get("bedType"));
        if (dormRoomId == null || StringUtils.isBlank(bedType))
        {
            return failWithBase(request, cardNumber, "卡绑定的床铺信息不完整");
        }

        // 5. 根据当前班级 + 宿舍床铺，找到本期实际住在该床铺的学员。
        Map<String, Object> student = cardSignMapper.selectStudentByClassAndBed(request.getClassId(), dormRoomId, bedType);
        if (student == null || student.isEmpty())
        {
            return failWithBase(request, cardNumber, "当前班级没有学员绑定该床铺");
        }
        Long studentId = toLong(student.get("studentId"));
        String studentName = safe(student.get("studentName"));
        String seatNumber = safe(student.get("seatNumber"));
        if (studentId == null)
        {
            return failWithBase(request, cardNumber, "床铺对应的学员信息不完整");
        }

        // 6. 按 courseId + studentId 写本地签到记录。外部学员 ID 就是本地签到 student_id。
        Map<String, Object> existing = cardSignMapper.selectAttendanceByCourseAndStudent(
            request.getCourseId(), request.getClassId(), request.getClassroomId(), studentId);
        if (isAlreadySigned(existing))
        {
            CardSignResult duplicate = buildBaseSuccess(request, cardNumber, dormRoomId, bedType, studentId, studentName, seatNumber);
            duplicate.setDuplicate(true);
            duplicate.setStatus(safe(existing.get("status")));
            duplicate.setMessage("已签到");
            duplicate.setAffectedRows(0);
            return duplicate;
        }

        String remark = buildRemark(cardNumber, dormRoomId, bedType, request.getTerminalId());
        int affected = 0;
        if (existing != null && !existing.isEmpty())
        {
            affected = cardSignMapper.updateUnsignedAttendanceByCourseAndStudent(
                request.getCourseId(), request.getClassId(), request.getClassroomId(), studentId,
                window.nextStatus, seatNumber,
                request.getTerminalId(), defaultSignSource(request.getSignSource()), remark);
        }
        if (affected <= 0)
        {
            affected = cardSignMapper.insertAttendanceByCourseAndStudent(
                request.getCourseId(), request.getClassId(), request.getClassroomId(), studentId,
                window.nextStatus, seatNumber,
                request.getTerminalId(), defaultSignSource(request.getSignSource()), remark);
        }

        CardSignResult result = buildBaseSuccess(request, cardNumber, dormRoomId, bedType, studentId, studentName, seatNumber);
        result.setSuccess(affected > 0);
        result.setStatus(window.nextStatus);
        result.setMessage(affected > 0 ? window.successMessage : "签到保存失败");
        result.setAffectedRows(affected);
        return result;
    }

    /**
     * 校验请求基础字段。
     */
    private void validateRequest(CardSignRequest request)
    {
        if (request == null)
        {
            throw new ServiceException("刷卡签到请求不能为空");
        }
        if (request.getCourseId() == null)
        {
            throw new ServiceException("缺少课程ID");
        }
        if (request.getClassId() == null)
        {
            throw new ServiceException("缺少班级ID");
        }
        if (request.getClassroomId() == null)
        {
            throw new ServiceException("缺少教室ID");
        }
        if (StringUtils.isBlank(request.getCardNumber()))
        {
            throw new ServiceException("缺少刷卡号");
        }
    }

    /**
     * 根据外部排课接口确认课程时间，并判断签到窗口。
     */
    private SignWindow resolveSignWindow(CardSignRequest request)
    {
        String today = LocalDate.now(ZoneId.systemDefault()).format(DateTimeFormatter.ISO_LOCAL_DATE);
        List<ExternalCourseScheduleDto> courses = apiClient.listCoursesInClassroom(today, today, request.getClassroomId());
        ExternalCourseScheduleDto target = null;
        if (courses != null)
        {
            for (ExternalCourseScheduleDto course : courses)
            {
                if (course == null || course.getCourseId() == null)
                {
                    continue;
                }
                if (!course.getCourseId().equals(request.getCourseId()))
                {
                    continue;
                }
                if (course.getClassId() != null && !course.getClassId().equals(request.getClassId()))
                {
                    continue;
                }
                target = course;
                break;
            }
        }
        if (target == null)
        {
            return SignWindow.reject("未找到当前课程");
        }
        LocalDateTime start = toLocalDateTime(target.getCourseTime());
        if (start == null || target.getClassHour() == null || target.getClassHour() <= 0)
        {
            return SignWindow.reject("课程时间无效");
        }
        LocalDateTime end = start.plusMinutes(target.getClassHour());
        LocalDateTime now = LocalDateTime.now();
        if (!now.isBefore(end))
        {
            return SignWindow.reject("课程已结束");
        }
        if (now.isBefore(start.minusMinutes(SIGN_IN_ADVANCE_MINUTES)))
        {
            return SignWindow.reject("签到尚未开放");
        }
        if (now.isBefore(start))
        {
            return SignWindow.allow(STATUS_SIGNED, "签到成功");
        }
        return SignWindow.allow(STATUS_LATE, "迟到签到成功");
    }

    /**
     * 尝试解析外部接口常见时间格式。
     */
    private LocalDateTime toLocalDateTime(String value)
    {
        if (StringUtils.isBlank(value))
        {
            return null;
        }
        String text = value.trim();
        String[] patterns = {
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy/MM/dd HH:mm:ss",
            "yyyy/MM/dd HH:mm"
        };
        for (String pattern : patterns)
        {
            try
            {
                Date date = new SimpleDateFormat(pattern).parse(text);
                return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
            }
            catch (Exception ignored)
            {
                // 尝试下一个格式。
            }
        }
        return null;
    }

    private boolean isAlreadySigned(Map<String, Object> row)
    {
        if (row == null || row.isEmpty())
        {
            return false;
        }
        String status = safe(row.get("status"));
        return row.get("signTime") != null && ("1".equals(status) || "2".equals(status));
    }

    private CardSignResult buildBaseSuccess(CardSignRequest request, String cardNumber, Long dormRoomId, String bedType,
                                            Long studentId, String studentName, String seatNumber)
    {
        CardSignResult result = new CardSignResult();
        result.setSuccess(true);
        result.setCourseId(request.getCourseId());
        result.setClassId(request.getClassId());
        result.setClassroomId(request.getClassroomId());
        result.setTerminalId(request.getTerminalId());
        result.setCardNumber(cardNumber);
        result.setDormRoomId(dormRoomId);
        result.setBedType(bedType);
        result.setStudentId(studentId);
        result.setStudentName(studentName);
        result.setSeatNumber(seatNumber);
        return result;
    }

    private CardSignResult failWithBase(CardSignRequest request, String cardNumber, String message)
    {
        CardSignResult result = CardSignResult.fail(message);
        if (request != null)
        {
            result.setCourseId(request.getCourseId());
            result.setClassId(request.getClassId());
            result.setClassroomId(request.getClassroomId());
            result.setTerminalId(request.getTerminalId());
        }
        result.setCardNumber(cardNumber);
        return result;
    }

    private String buildRemark(String cardNumber, Long roomId, String bedType, Long terminalId)
    {
        return "card sign, cardNumber=" + cardNumber
            + ", dormRoomId=" + roomId
            + ", bedType=" + bedType
            + ", terminalId=" + (terminalId == null ? "unknown" : terminalId);
    }

    private String defaultSignSource(String signSource)
    {
        return StringUtils.isBlank(signSource) ? "ANDROID_DOORPLATE_CARD" : signSource;
    }

    private String normalizeCardNumber(String value)
    {
        return value == null ? "" : value.trim();
    }

    private String safe(Object value)
    {
        return value == null ? "" : String.valueOf(value).trim();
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
            return Long.valueOf(String.valueOf(value));
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /**
     * 内部签到窗口判断结果。
     */
    private static class SignWindow
    {
        private boolean canSignIn;
        private String nextStatus;
        private String message;
        private String successMessage;

        private static SignWindow allow(String nextStatus, String successMessage)
        {
            SignWindow window = new SignWindow();
            window.canSignIn = true;
            window.nextStatus = nextStatus;
            window.successMessage = successMessage;
            return window;
        }

        private static SignWindow reject(String message)
        {
            SignWindow window = new SignWindow();
            window.canSignIn = false;
            window.nextStatus = "0";
            window.message = message;
            return window;
        }
    }
}
