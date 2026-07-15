package com.ruoyi.projects.service.impl;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.mapper.BusAttendanceMapper;
import com.ruoyi.projects.mapper.BusCourseMapper;
import com.ruoyi.projects.service.IAttendanceDetailService;

@Service
public class AttendanceDetailServiceImpl implements IAttendanceDetailService
{
    private static final Logger log = LoggerFactory.getLogger(AttendanceDetailServiceImpl.class);
    private static final String LOGIC_VERSION = "attendance-detail-v2-course-student-source";
    private static final long TOKEN_TTL_MS = 5 * 60 * 1000L;

    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, Long> tokenExpiresAt = new ConcurrentHashMap<>();

    @Value("${attendance.detail-view-password:123456}")
    private String detailViewPassword;

    @Autowired
    private BusAttendanceMapper busAttendanceMapper;

    @Autowired
    private BusCourseMapper busCourseMapper;

    @Override
    public Map<String, Object> verifyViewPassword(String password)
    {
        if (StringUtils.isEmpty(password) || !password.equals(detailViewPassword))
        {
            throw new ServiceException("密码错误，无权查看签到明细");
        }
        cleanupExpiredTokens();
        String token = createToken();
        long expiresAt = System.currentTimeMillis() + TOKEN_TTL_MS;
        tokenExpiresAt.put(token, expiresAt);

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);

        result.put("expiresInSeconds", TOKEN_TTL_MS / 1000L);
        return result;
    }

    @Override
    public Map<String, Object> selectCourseSignDetail(Long courseId, String status, String token)
    {
        if (courseId == null)
        {
            throw new ServiceException("课程ID不能为空");
        }
        if (!isTokenValid(token))
        {
            throw new ServiceException("查看凭证已失效，请重新输入密码");
        }
        String normalizedStatus = normalizeStatus(status);
        Map<String, Object> course = busCourseMapper.selectSeatCourseMeta(courseId, null);
        List<Map<String, Object>> list = busAttendanceMapper.selectCourseSignDetail(courseId, normalizedStatus);
        Map<String, Object> summary = busAttendanceMapper.selectCourseSignSummary(courseId);

        Map<String, Object> result = new HashMap<>();
        result.put("logicVersion", LOGIC_VERSION);
        result.put("courseId", courseId);
        result.put("courseName", course == null ? "" : course.get("courseName"));
        result.put("roomName", course == null ? "" : course.get("roomName"));
        result.put("className", course == null ? "" : course.get("className"));
        result.put("startTime", course == null ? null : course.get("startTime"));
        result.put("endTime", course == null ? null : course.get("endTime"));
        result.put("status", normalizedStatus);
        result.put("statusName", statusName(normalizedStatus));
        result.put("total", list == null ? 0 : list.size());
        result.put("summary", summary == null ? new HashMap<>() : summary);
        result.put("list", list);
        log.info("Attendance detail query, version={}, courseId={}, status={}, listSize={}, summary={}",
            LOGIC_VERSION, courseId, normalizedStatus, list == null ? 0 : list.size(), summary);
        return result;
    }

    private boolean isTokenValid(String token)
    {
        cleanupExpiredTokens();
        Long expiresAt = tokenExpiresAt.get(token);
        return StringUtils.isNotEmpty(token) && expiresAt != null && expiresAt > System.currentTimeMillis();
    }

    private String normalizeStatus(String status)
    {
        if ("1".equals(status) || "2".equals(status))
        {
            return status;
        }
        return "0";
    }

    private String statusName(String status)
    {
        if ("1".equals(status))
        {
            return "已签到";
        }
        if ("2".equals(status))
        {
            return "迟到";
        }
        return "未签到";
    }

    private String createToken()
    {
        byte[] bytes = new byte[24];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private void cleanupExpiredTokens()
    {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, Long>> iterator = tokenExpiresAt.entrySet().iterator();
        while (iterator.hasNext())
        {
            if (iterator.next().getValue() <= now)
            {
                iterator.remove();
            }
        }
    }
}
