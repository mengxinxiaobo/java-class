package com.ruoyi.projects.controller;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.projects.service.IAttendanceDetailService;

@RestController
@RequestMapping("/terminal/attendance/detail")
public class AttendanceDetailController
{
    @Autowired
    private IAttendanceDetailService attendanceDetailService;

    @PostMapping("/verify")
    public AjaxResult verify(@RequestBody Map<String, Object> body)
    {
        String password = body == null || body.get("password") == null ? "" : String.valueOf(body.get("password"));
        return AjaxResult.success("验证通过", attendanceDetailService.verifyViewPassword(password));
    }

    @GetMapping("/course")
    public AjaxResult courseDetail(
        @RequestParam("courseId") Long courseId,
        @RequestParam("status") String status,
        @RequestParam("token") String token)
    {
        return AjaxResult.success(attendanceDetailService.selectCourseSignDetail(courseId, status, token));
    }
}
