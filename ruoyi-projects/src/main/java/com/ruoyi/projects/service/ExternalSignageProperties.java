package com.ruoyi.projects.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "external.signage")
public class ExternalSignageProperties
{
    private String loginUrl;
    private String classroomUrl;
    private String courseUrl;
    private String courseScheduleUrl;
    private String studentSeatUrl;
    private String studentCardUrl;
    private String authorization;
    private String sn;
    private String campusDeptMap;
    private Integer authorizationRefreshMinutes = 14;

    public String getLoginUrl()
    {
        return loginUrl;
    }

    public void setLoginUrl(String loginUrl)
    {
        this.loginUrl = loginUrl;
    }

    public String getClassroomUrl()
    {
        return classroomUrl;
    }

    public void setClassroomUrl(String classroomUrl)
    {
        this.classroomUrl = classroomUrl;
    }

    public String getCourseUrl()
    {
        return courseUrl;
    }

    public void setCourseUrl(String courseUrl)
    {
        this.courseUrl = courseUrl;
    }

    public String getCourseScheduleUrl()
    {
        return courseScheduleUrl;
    }

    public void setCourseScheduleUrl(String courseScheduleUrl)
    {
        this.courseScheduleUrl = courseScheduleUrl;
    }

    public String getStudentSeatUrl()
    {
        return studentSeatUrl;
    }

    public void setStudentSeatUrl(String studentSeatUrl)
    {
        this.studentSeatUrl = studentSeatUrl;
    }

    public String getStudentCardUrl()
    {
        return studentCardUrl;
    }

    public void setStudentCardUrl(String studentCardUrl)
    {
        this.studentCardUrl = studentCardUrl;
    }

    public String getAuthorization()
    {
        return authorization;
    }

    public void setAuthorization(String authorization)
    {
        this.authorization = authorization;
    }

    public String getSn()
    {
        return sn;
    }

    public void setSn(String sn)
    {
        this.sn = sn;
    }

    public String getCampusDeptMap()
    {
        return campusDeptMap;
    }

    public void setCampusDeptMap(String campusDeptMap)
    {
        this.campusDeptMap = campusDeptMap;
    }

    public Integer getAuthorizationRefreshMinutes()
    {
        return authorizationRefreshMinutes;
    }

    public void setAuthorizationRefreshMinutes(Integer authorizationRefreshMinutes)
    {
        this.authorizationRefreshMinutes = authorizationRefreshMinutes;
    }

    public String getResolvedCourseUrl()
    {
        return courseScheduleUrl != null && !courseScheduleUrl.trim().isEmpty()
            ? courseScheduleUrl
            : courseUrl;
    }
}
