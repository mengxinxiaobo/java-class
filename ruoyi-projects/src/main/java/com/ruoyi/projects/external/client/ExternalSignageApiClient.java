package com.ruoyi.projects.external.client;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.external.config.ExternalSignageApiProperties;
import com.ruoyi.projects.external.domain.ExternalClassroomDto;
import com.ruoyi.projects.external.domain.ExternalCourseScheduleDto;
import com.ruoyi.projects.external.domain.ExternalStudentSeatDto;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.ruoyi.projects.service.ExternalSignageHttpClient;

/**
 * 新外部接口客户端：只负责取数和基础校验，不落库、不推送。
 */
@Component
public class ExternalSignageApiClient
{
    @Autowired
    private ExternalSignageApiProperties properties;

    @Autowired
    private ExternalSignageHttpClient httpClient;

    public List<ExternalClassroomDto> listClassrooms()
    {
        String body = get(resolveUrl(properties.getClassroomUrl(), properties.getClassroomPath()), "classroom");
        return parseRows(body, ExternalClassroomDto.class, "classroom");
    }

    public List<ExternalCourseScheduleDto> listCoursesInClassroom(String beginDate, String endDate, Long classroomId)
    {
        if (classroomId == null)
        {
            throw new ServiceException("external course query requires classroomId");
        }
        String base = resolveUrl(firstNonBlank(properties.getCourseScheduleUrl(), properties.getCourseUrl()),
            properties.getCoursePath());
        String url = base + "?beginDate=" + encode(beginDate)
            + "&endDate=" + encode(endDate)
            + "&classroomId=" + encode(String.valueOf(classroomId));
        String body = get(url, "course");
        return parseRows(body, ExternalCourseScheduleDto.class, "course");
    }

    public List<ExternalStudentSeatDto> listStudentSeats(Long classroomId, Long classId)
    {
        if (classroomId == null || classId == null)
        {
            return new ArrayList<>();
        }
        String base = resolveUrl(properties.getStudentSeatUrl(), properties.getStudentSeatPath());
        String url = base + "?classroomId=" + encode(String.valueOf(classroomId))
            + "&classId=" + encode(String.valueOf(classId));
        String body = get(url, "student seat");
        return parseRows(body, ExternalStudentSeatDto.class, "student seat");
    }

    private String get(String urlText, String apiName)
    {
        return httpClient.get(urlText, properties.getAuthorization(), apiName);
    }

    private <T> List<T> parseRows(String responseText, Class<T> clazz, String apiName)
    {
        JSONObject response = JSONObject.parseObject(responseText);
        if (response == null)
        {
            throw new ServiceException("external " + apiName + " response is empty");
        }
        Integer code = response.getInteger("code");
        if (code == null || code != 200)
        {
            throw new ServiceException("external " + apiName + " api failed: " + response.getString("msg"));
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
        return rows.toJavaList(clazz);
    }

    private String resolveUrl(String absoluteUrl, String path)
    {
        if (StringUtils.isNotBlank(absoluteUrl))
        {
            return absoluteUrl.trim();
        }
        String base = StringUtils.isBlank(properties.getBaseUrl()) ? "" : properties.getBaseUrl().trim();
        String suffix = StringUtils.isBlank(path) ? "" : path.trim();
        if (base.endsWith("/") && suffix.startsWith("/"))
        {
            return base + suffix.substring(1);
        }
        if (!base.endsWith("/") && !suffix.startsWith("/"))
        {
            return base + "/" + suffix;
        }
        return base + suffix;
    }

    private String encode(String value)
    {
        try
        {
            return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8.name());
        }
        catch (Exception e)
        {
            throw new ServiceException("encode external api parameter failed: " + e.getMessage());
        }
    }

    private String firstNonBlank(String first, String second)
    {
        return StringUtils.isNotBlank(first) ? first : second;
    }
}
