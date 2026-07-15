package com.ruoyi.projects.controller;

import java.util.List;
import javax.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.projects.domain.BusTerminal;
import com.ruoyi.projects.service.IBusTerminalService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import com.ruoyi.projects.websocket.TerminalWebSocketHandler;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
/**
 * 终端设备Controller
 * 
 * @author DING
 * @date 2026-04-05
 */
@RestController
@RequestMapping("/system/terminal")
public class BusTerminalController extends BaseController
{
    private static final Logger logger = LoggerFactory.getLogger(BusTerminalController.class);
    @Autowired
    private IBusTerminalService busTerminalService;

    @Autowired
    private TerminalWebSocketHandler terminalWebSocketHandler;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Anonymous
    @PostMapping("/register")
    public AjaxResult register(@RequestBody BusTerminal busTerminal)
    {
        BusTerminal terminal = terminalWebSocketHandler.registerTerminalRecord(
            busTerminal.getMacAddress(),
            busTerminal.getIpAddress(),
            busTerminal.getTerminalId()
        );
        if (terminal == null)
        {
            return AjaxResult.error("register failed: macAddress is empty");
        }
        if (terminal.getTerminalId() != null)
        {
            terminalWebSocketHandler.pushCurrentCoursesToTerminalByTerminalId(terminal.getTerminalId());
        }
        return AjaxResult.success(terminal);
    }

    /**
     * 查询终端设备列表
     */
    @PreAuthorize("@ss.hasPermi('projects:terminal:list')")
    @DataScope(deptAlias = "t")
    @GetMapping("/list")
    public TableDataInfo list(BusTerminal busTerminal)
    {
        terminalWebSocketHandler.reconcileTerminalStatus();
        dataScopeService.includeUnassignedDataScope(busTerminal, "t");
        startPage();
        List<BusTerminal> list = busTerminalService.selectBusTerminalList(busTerminal);
        return getDataTable(list);
    }

    /**
     * 导出终端设备列表
     */
    @PreAuthorize("@ss.hasPermi('system:terminal:export')")
    @DataScope(deptAlias = "t")
    @Log(title = "终端设备", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BusTerminal busTerminal)
    {
        dataScopeService.includeUnassignedDataScope(busTerminal, "t");
        List<BusTerminal> list = busTerminalService.selectBusTerminalList(busTerminal);
        ExcelUtil<BusTerminal> util = new ExcelUtil<BusTerminal>(BusTerminal.class);
        util.exportExcel(response, list, "终端设备数据");
    }

    /**
     * 获取终端设备详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:terminal:query')")
    @GetMapping(value = "/{terminalId}")
    public AjaxResult getInfo(@PathVariable("terminalId") Long terminalId)
    {
        BusTerminal terminal = busTerminalService.selectBusTerminalByTerminalId(terminalId);
        if (terminal != null)
        {
            dataScopeService.checkDeptInScope(terminal.getDeptId());
        }
        return success(terminal);
    }

    /**
     * 新增终端设备
     */
    @PreAuthorize("@ss.hasPermi('system:terminal:add')")
    @Log(title = "终端设备", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody BusTerminal busTerminal)
    {
        return toAjax(busTerminalService.insertBusTerminal(busTerminal));
    }





    /**
     * 修改终端设备
     */
    @PreAuthorize("@ss.hasPermi('system:terminal:edit')")
    @Log(title = "终端设备", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody BusTerminal busTerminal)
    {
        int result = busTerminalService.updateBusTerminal(busTerminal);

        if (result > 0)
        {
            Long targetTerminalId = busTerminal.getTerminalId() == null ? busTerminal.getOldTerminalId() : busTerminal.getTerminalId();
            pushLatestDataToTerminal(targetTerminalId);
        }

        return toAjax(result);
    }

    /**
     * 手动同步课程/公告到指定终端。
     */
    @PreAuthorize("@ss.hasPermi('system:terminal:edit')")
    @PostMapping("/{terminalId}/sync")
    public AjaxResult sync(@PathVariable("terminalId") Long terminalId)
    {
        try
        {
            dataScopeService.checkTerminalScope(terminalId);
            boolean pushed = terminalWebSocketHandler.pushCurrentCoursesToTerminalByTerminalId(terminalId);
            if (pushed)
            {
                return AjaxResult.success("已同步课程信息到终端").put("pushed", true);
            }
            return AjaxResult.success("同步请求已执行，但终端可能不在线；设备下次连接或定时拉取时会获取最新课程")
                .put("pushed", false);
        }
        catch (Exception e)
        {
            logger.error("手动同步终端课程失败，terminalId={}", terminalId, e);
            return AjaxResult.error("同步失败：" + e.getMessage());
        }
    }

    /**
     * 手动同步课程/公告到所有在线终端。
     */
    @PreAuthorize("@ss.hasPermi('system:terminal:edit')")
    @PostMapping("/syncOnline")
    public AjaxResult syncOnline()
    {
        try
        {
            int pushed = terminalWebSocketHandler.pushCurrentCoursesToOnlineTerminals(dataScopeService.restrictedDeptId());
            AjaxResult result = AjaxResult.success("已同步在线终端课程信息");
            result.put("pushedCount", pushed);
            result.put("onlineCount", terminalWebSocketHandler.onlineCount());
            return result;
        }
        catch (Exception e)
        {
            logger.error("手动同步在线终端课程失败", e);
            return AjaxResult.error("同步失败：" + e.getMessage());
        }
    }

    /**
     * 绑定教室变更后，立即推送最新课程/公告到对应终端
     */
    private void pushLatestDataToTerminal(Long terminalId)
    {
        try
        {
            boolean pushed = terminalWebSocketHandler.pushCurrentCoursesToTerminalByTerminalId(terminalId);
            logger.info("Terminal binding changed, terminalId={}, pushResult={}", terminalId, pushed);
        }
        catch (Exception e)
        {
            logger.error("发送教室绑定更新通知失败", e);
        }
    }

    /**
     * 删除终端设备
     */
    @PreAuthorize("@ss.hasPermi('system:terminal:remove')")
    @Log(title = "终端设备", businessType = BusinessType.DELETE)
	@DeleteMapping("/{terminalIds}")
    public AjaxResult remove(@PathVariable Long[] terminalIds)
    {
        return toAjax(busTerminalService.deleteBusTerminalByTerminalIds(terminalIds));
    }
}
