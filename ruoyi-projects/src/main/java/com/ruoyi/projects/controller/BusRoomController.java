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
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.projects.domain.BusRoom;
import com.ruoyi.projects.service.IBusRoomService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import com.ruoyi.projects.websocket.TerminalWebSocketHandler;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 教室管理Controller
 * 
 * @author ruoyi
 * @date 2026-04-16
 */
@RestController
@RequestMapping("/projects/room")
/**
 * 教室主数据管理入口。
 *
 * 说明：
 * 1. 教室不仅保存名称和容量，还保存终端展示所需的座位布局参数；
 * 2. 教室变更后，绑定该教室的终端需要重新拉取当前课程和座位图；
 * 3. 分组课程和当前课程展示都会依赖 room_id。
 */
public class BusRoomController extends BaseController
{
    @Autowired
    private IBusRoomService busRoomService;

    @Autowired
    private TerminalWebSocketHandler terminalWebSocketHandler;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    /**
     * 查询教室管理列表
     */
    @PreAuthorize("@ss.hasPermi('projects:room:list')")
    @DataScope(deptAlias = "r")
    @GetMapping("/list")
    /** 查询教室列表。 */
    public TableDataInfo list(BusRoom busRoom)
    {
        startPage();
        List<BusRoom> list = busRoomService.selectBusRoomList(busRoom);
        return getDataTable(list);
    }

    /**
     * 导出教室管理列表
     */
    @PreAuthorize("@ss.hasPermi('projects:room:export')")
    @DataScope(deptAlias = "r")
    @Log(title = "教室管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BusRoom busRoom)
    {
        List<BusRoom> list = busRoomService.selectBusRoomList(busRoom);
        ExcelUtil<BusRoom> util = new ExcelUtil<BusRoom>(BusRoom.class);
        util.exportExcel(response, list, "教室管理数据");
    }

    /**
     * 获取教室管理详细信息
     */
    @PreAuthorize("@ss.hasPermi('projects:room:query')")
    @GetMapping(value = "/{roomId}")
    /** 查询单个教室详情。 */
    public AjaxResult getInfo(@PathVariable("roomId") Long roomId)
    {
        BusRoom room = busRoomService.selectBusRoomByRoomId(roomId);
        if (room != null)
        {
            dataScopeService.checkDeptInScope(room.getDeptId());
        }
        return success(room);
    }

    /**
     * 新增教室管理
     */
    @PreAuthorize("@ss.hasPermi('projects:room:add')")
    @Log(title = "教室管理", businessType = BusinessType.INSERT)
    @PostMapping
    /** 新增教室主数据。 */
    public AjaxResult add(@RequestBody BusRoom busRoom)
    {
        return toAjax(busRoomService.insertBusRoom(busRoom));
    }

    /**
     * 修改教室管理
     */
    @PreAuthorize("@ss.hasPermi('projects:room:edit')")
    @Log(title = "教室管理", businessType = BusinessType.UPDATE)
    @PutMapping
    /** 修改教室后，立即通知绑定终端刷新。 */
    public AjaxResult edit(@RequestBody BusRoom busRoom)
    {
        int rows = busRoomService.updateBusRoom(busRoom);
        AjaxResult result = toAjax(rows);
        if (rows > 0)
        {
            result.put("pushedCount", pushLatestDataToBoundTerminals(busRoom.getRoomId()));
        }
        return result;
    }

    /**
     * 删除教室管理
     */
    @PreAuthorize("@ss.hasPermi('projects:room:remove')")
    @Log(title = "教室管理", businessType = BusinessType.DELETE)
	@DeleteMapping("/{roomIds}")
    /** 删除教室前，业务上应先检查课程、分组课和终端绑定引用。 */
    public AjaxResult remove(@PathVariable Long[] roomIds)
    {
        return toAjax(busRoomService.deleteBusRoomByRoomIds(roomIds));
    }

    /**
     * 教室座位图、名称等配置变更后，主动让在线终端重新获取绑定教室的最新展示数据。
     */
    private int pushLatestDataToBoundTerminals(Long roomId)
    {
        try
        {
            // 教室名称、布局、绑定信息变化后，只刷新该教室关联终端，避免全量广播。
            return terminalWebSocketHandler.pushCurrentCoursesToTerminalsByRoomId(roomId);
        }
        catch (Exception e)
        {
            logger.error("推送教室配置变更到在线终端失败", e);
            return 0;
        }
    }
}
