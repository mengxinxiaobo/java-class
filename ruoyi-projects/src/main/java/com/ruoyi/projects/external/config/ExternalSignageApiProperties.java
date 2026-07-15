package com.ruoyi.projects.external.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 外部门牌接口配置。
 *
 * <p>这套配置服务于“接口取数后直接推送终端”的新链路，不依赖旧的外部同步 Controller。</p>
 */
@Component
@ConfigurationProperties(prefix = "external.signage")
public class ExternalSignageApiProperties
{
    /** Apifox 或真实接口基础地址，例如：http://localhost:81/dev-api */
    private String baseUrl = "http://localhost:81/dev-api";

    /** 教室列表接口完整地址；优先级高于 baseUrl + classroomPath */
    private String classroomUrl;

    /** 教室排课接口完整地址；优先级高于 baseUrl + coursePath */
    private String courseUrl;

    /** 兼容旧配置名：教室排课接口完整地址；优先级高于 courseUrl */
    private String courseScheduleUrl;

    /** 学员座位接口完整地址；优先级高于 baseUrl + studentSeatPath */
    private String studentSeatUrl;

    private String classroomPath = "/signageService/selectClassroom";

    private String coursePath = "/signageService/coursesInClassroom";

    private String studentSeatPath = "/signageService/studentInClassroom";


    private String authorization;

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public String getClassroomUrl() { return classroomUrl; }
    public void setClassroomUrl(String classroomUrl) { this.classroomUrl = classroomUrl; }

    public String getCourseUrl() { return courseUrl; }
    public void setCourseUrl(String courseUrl) { this.courseUrl = courseUrl; }

    public String getCourseScheduleUrl() { return courseScheduleUrl; }
    public void setCourseScheduleUrl(String courseScheduleUrl) { this.courseScheduleUrl = courseScheduleUrl; }

    public String getStudentSeatUrl() { return studentSeatUrl; }
    public void setStudentSeatUrl(String studentSeatUrl) { this.studentSeatUrl = studentSeatUrl; }

    public String getClassroomPath() { return classroomPath; }
    public void setClassroomPath(String classroomPath) { this.classroomPath = classroomPath; }

    public String getCoursePath() { return coursePath; }
    public void setCoursePath(String coursePath) { this.coursePath = coursePath; }

    public String getStudentSeatPath() { return studentSeatPath; }
    public void setStudentSeatPath(String studentSeatPath) { this.studentSeatPath = studentSeatPath; }

    public String getAuthorization() { return authorization; }
    public void setAuthorization(String authorization) { this.authorization = authorization; }
}
