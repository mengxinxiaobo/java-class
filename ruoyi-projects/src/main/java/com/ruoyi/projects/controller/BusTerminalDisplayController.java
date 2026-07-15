package com.ruoyi.projects.controller;

import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.projects.domain.BusTerminalDisplayState;
import com.ruoyi.projects.domain.TerminalDisplayControlRequest;
import com.ruoyi.projects.service.IBusTerminalDisplayService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/projects/terminalDisplay")
public class BusTerminalDisplayController extends BaseController
{
    @Autowired
    private IBusTerminalDisplayService displayService;

    @PreAuthorize("@ss.hasPermi('projects:terminalDisplay:list')")
    @DataScope(deptAlias = "t")
    @GetMapping("/list")
    public TableDataInfo list(BusTerminalDisplayState state)
    {
        startPage();
        List<BusTerminalDisplayState> list = displayService.selectStateList(state);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('projects:terminalDisplay:query')")
    @GetMapping("/{terminalId}")
    public AjaxResult getInfo(@PathVariable Long terminalId)
    {
        return success(displayService.selectByTerminalId(terminalId));
    }

    @PreAuthorize("@ss.hasPermi('projects:terminalDisplay:edit')")
    @Log(title = "Terminal Display Mode", businessType = BusinessType.OTHER)
    @PostMapping("/mode")
    public AjaxResult switchMode(@RequestBody TerminalDisplayControlRequest request)
    {
        return displayService.switchDisplayMode(request);
    }
}
