package com.ruoyi.projects.external.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.projects.external.client.ExternalSignageApiClient;
import com.ruoyi.projects.external.domain.AttendanceManualUpdateRequest;
import com.ruoyi.projects.external.domain.AttendanceBatchUpdateRequest;
import com.ruoyi.projects.external.mapper.ExternalTerminalPushMapper;
import com.ruoyi.projects.external.service.ExternalAttendanceService;
import com.ruoyi.projects.websocket.TerminalWebSocketHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 管理员签到查询和手动修改接口。 */
@RestController
@RequestMapping("/external/attendance")
public class ExternalAttendanceController
{
    @Autowired
    private ExternalTerminalPushMapper pushMapper;

    @Autowired
    private ExternalSignageApiClient apiClient;

    @Autowired
    private ExternalAttendanceService attendanceService;

    @Autowired
    private TerminalWebSocketHandler terminalWebSocketHandler;

    /** 读取本地 PX 教室，用于管理页的教室选择。 */
    @PreAuthorize("@ss.hasPermi('projects:attendance:list')")
    @GetMapping("/classrooms")
    public AjaxResult classrooms()
    {
        return AjaxResult.success(pushMapper.selectPxClassroomList());
    }

    /** 按日期和教室实时读取对方排课，不落库。 */
    @PreAuthorize("@ss.hasPermi('projects:attendance:list')")
    @GetMapping("/courses")
    public AjaxResult courses(@RequestParam("beginDate") String beginDate,
                              @RequestParam("endDate") String endDate,
                              @RequestParam("classroomId") Long classroomId)
    {
        return AjaxResult.success(apiClient.listCoursesInClassroom(beginDate, endDate, classroomId));
    }

    /** 以班级应到学员为基准，合并本地 bus_attendance 的签到结果。 */
    @PreAuthorize("@ss.hasPermi('projects:attendance:list')")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam("courseId") Long courseId,
                           @RequestParam("classId") Long classId,
                           @RequestParam("classroomId") Long classroomId)
    {
        return AjaxResult.success(attendanceService.listAttendance(courseId, classId, classroomId));
    }

    /** 手动补签或修改签到状态；成功后刷新该教室已在线终端。 */
    @PreAuthorize("@ss.hasPermi('projects:attendance:edit')")
    @Log(title = "签到管理", businessType = BusinessType.UPDATE)
    @PostMapping("/manualUpdate")
    public AjaxResult manualUpdate(@RequestBody AttendanceManualUpdateRequest request)
    {
        int affected = attendanceService.manualUpdate(request, SecurityUtils.getUsername());
        int pushed = terminalWebSocketHandler.pushCurrentCoursesToTerminalsByRoomId(request.getClassroomId());
        return AjaxResult.success("签到信息已保存").put("affectedRows", affected).put("pushedCount", pushed);
    }

    /** 批量统一修改当前课程选中学员的签到状态；成功后仅刷新一次该教室在线终端。 */
    @PreAuthorize("@ss.hasPermi('projects:attendance:edit')")
    @Log(title = "签到管理", businessType = BusinessType.UPDATE)
    @PostMapping("/manualBatchUpdate")
    public AjaxResult manualBatchUpdate(@RequestBody AttendanceBatchUpdateRequest request)
    {
        int affected = attendanceService.manualBatchUpdate(request, SecurityUtils.getUsername());
        int pushed = terminalWebSocketHandler.pushCurrentCoursesToTerminalsByRoomId(request.getClassroomId());
        return AjaxResult.success("批量签到信息已保存").put("affectedRows", affected).put("pushedCount", pushed);
    }
}
