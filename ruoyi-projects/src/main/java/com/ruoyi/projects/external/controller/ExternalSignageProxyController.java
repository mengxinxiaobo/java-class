package com.ruoyi.projects.external.controller;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.projects.domain.BusTerminal;
import com.ruoyi.projects.external.client.ExternalSignageApiClient;
import com.ruoyi.projects.external.mapper.ExternalTerminalPushMapper;
import com.ruoyi.projects.external.service.ExternalTerminalPushDataService;
import com.ruoyi.projects.service.IBusTerminalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 新外部接口只读代理/调试入口。
 *
 * <p>用于本地 Apifox 模拟接口验证，不做数据同步、不写本地课程/学员/教室表。</p>
 */
@RestController
@RequestMapping("/external/signage")
public class ExternalSignageProxyController
{
    @Autowired
    private ExternalSignageApiClient apiClient;

    @Autowired
    private ExternalTerminalPushDataService pushDataService;

    @Autowired
    private IBusTerminalService terminalService;

    @Autowired
    private ExternalTerminalPushMapper pushMapper;

    @PreAuthorize("@ss.hasAnyPermi('projects:terminal:list,projects:room:list')")
    @GetMapping("/classrooms")
    public AjaxResult classrooms()
    {
        return AjaxResult.success(pushMapper.selectPxClassroomList());
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:terminal:list,projects:room:list')")
    @GetMapping("/remoteClassrooms")
    public AjaxResult remoteClassrooms()
    {
        return AjaxResult.success(apiClient.listClassrooms());
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:terminal:list,projects:course:list')")
    @GetMapping("/courses")
    public AjaxResult courses(@RequestParam("beginDate") String beginDate,
                              @RequestParam("endDate") String endDate,
                              @RequestParam("classroomId") Long classroomId)
    {
        return AjaxResult.success(apiClient.listCoursesInClassroom(beginDate, endDate, classroomId));
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:terminal:list,projects:student:list')")
    @GetMapping("/studentSeats")
    public AjaxResult studentSeats(@RequestParam("classroomId") Long classroomId,
                                   @RequestParam("classId") Long classId)
    {
        return AjaxResult.success(apiClient.listStudentSeats(classroomId, classId));
    }

    @PreAuthorize("@ss.hasPermi('projects:terminal:list')")
    @GetMapping("/terminalPayload/{terminalId}")
    public AjaxResult terminalPayload(@PathVariable("terminalId") Long terminalId)
    {
        BusTerminal terminal = terminalService.selectBusTerminalByTerminalId(terminalId);
        if (terminal == null)
        {
            return AjaxResult.error("终端不存在：" + terminalId);
        }
        String payload = pushDataService.buildTodayPayload(terminal);
        AjaxResult result = AjaxResult.success();
        result.put("enabled", pushDataService.isEnabled());
        result.put("payload", JSONObject.parseObject(payload));
        return result;
    }
}
