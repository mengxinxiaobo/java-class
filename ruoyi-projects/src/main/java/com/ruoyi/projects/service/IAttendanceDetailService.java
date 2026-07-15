package com.ruoyi.projects.service;

import java.util.Map;

public interface IAttendanceDetailService
{
    Map<String, Object> verifyViewPassword(String password);

    Map<String, Object> selectCourseSignDetail(Long courseId, String status, String token);
}
