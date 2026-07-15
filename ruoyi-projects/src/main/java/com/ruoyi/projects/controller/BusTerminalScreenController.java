package com.ruoyi.projects.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.projects.domain.TerminalScreenControlRequest;
import com.ruoyi.projects.service.IBusTerminalScreenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administrator screen backlight control for online terminals.
 */
@RestController
@RequestMapping("/system/terminal/screen")
public class BusTerminalScreenController
{
    @Autowired
    private IBusTerminalScreenService screenService;

    @PreAuthorize("@ss.hasPermi('system:terminal:edit')")
    @Log(title = "终端屏幕控制", businessType = BusinessType.OTHER)
    @PostMapping("/command")
    public AjaxResult command(@RequestBody TerminalScreenControlRequest request)
    {
        return screenService.sendBacklightCommand(request);
    }
}
