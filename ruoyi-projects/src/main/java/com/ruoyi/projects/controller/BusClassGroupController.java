package com.ruoyi.projects.controller;

import java.util.List;
import javax.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.projects.domain.BusClassGroup;
import com.ruoyi.projects.service.IBusClassGroupService;
import com.ruoyi.projects.websocket.TerminalWebSocketHandler;

@RestController
@RequestMapping("/projects/class/group")
/**
 * 班级小组管理入口。
 *
 * 说明：
 * 1. 小组定义是分组课程的基础；
 * 2. 小组必须隶属于某个班级；
 * 3. 学员当前 group_id、分组课程配置、课程快照都会依赖这里的数据。
 */
public class BusClassGroupController extends BaseController
{
    @Autowired
    private IBusClassGroupService busClassGroupService;

    @Autowired
    private TerminalWebSocketHandler terminalWebSocketHandler;

    @PreAuthorize("@ss.hasPermi('projects:class:list') or @ss.hasPermi('projects:student:list')")
    @DataScope(deptAlias = "g")
    @GetMapping("/list")
    /** 查询班级小组列表。 */
    public TableDataInfo list(BusClassGroup busClassGroup)
    {
        List<BusClassGroup> list = busClassGroupService.selectBusClassGroupList(busClassGroup);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('projects:class:export')")
    @Log(title = "班级小组管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BusClassGroup busClassGroup)
    {
        List<BusClassGroup> list = busClassGroupService.selectBusClassGroupList(busClassGroup);
        ExcelUtil<BusClassGroup> util = new ExcelUtil<>(BusClassGroup.class);
        util.exportExcel(response, list, "班级小组数据");
    }

    @PreAuthorize("@ss.hasPermi('projects:class:query')")
    @GetMapping(value = "/{groupId}")
    /** 查询单个小组详情。 */
    public AjaxResult getInfo(@PathVariable("groupId") Long groupId)
    {
        return success(busClassGroupService.selectBusClassGroupByGroupId(groupId));
    }

    @PreAuthorize("@ss.hasPermi('projects:class:add') or @ss.hasPermi('projects:class:edit')")
    @Log(title = "班级小组管理", businessType = BusinessType.INSERT)
    @PostMapping
    /** 新增小组后，会触发在线终端课程数据刷新。 */
    public AjaxResult add(@RequestBody BusClassGroup busClassGroup)
    {
        int rows = busClassGroupService.insertBusClassGroup(busClassGroup);
        AjaxResult result = toAjax(rows);
        if (rows > 0)
        {
            result.put("pushedCount", pushLatestCoursesToAndroid());
        }
        return result;
    }

    @PreAuthorize("@ss.hasPermi('projects:class:edit')")
    @Log(title = "班级小组管理", businessType = BusinessType.UPDATE)
    @PutMapping
    /** 修改小组后，会影响分组课程展开结果。 */
    public AjaxResult edit(@RequestBody BusClassGroup busClassGroup)
    {
        int rows = busClassGroupService.updateBusClassGroup(busClassGroup);
        AjaxResult result = toAjax(rows);
        if (rows > 0)
        {
            result.put("pushedCount", pushLatestCoursesToAndroid());
        }
        return result;
    }

    @PreAuthorize("@ss.hasPermi('projects:class:remove')")
    @Log(title = "班级小组管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{groupIds}")
    /** 删除小组前，业务上应确认没有被学员或课程配置继续引用。 */
    public AjaxResult remove(@PathVariable Long[] groupIds)
    {
        int rows = busClassGroupService.deleteBusClassGroupByGroupIds(groupIds);
        AjaxResult result = toAjax(rows);
        if (rows > 0)
        {
            result.put("pushedCount", pushLatestCoursesToAndroid());
        }
        return result;
    }

    private int pushLatestCoursesToAndroid()
    {
        try
        {
            // 小组变化会影响分组课程，因此直接刷新在线终端当前课程数据。
            return terminalWebSocketHandler.pushCurrentCoursesToOnlineTerminals();
        }
        catch (Exception e)
        {
            logger.error("Push courses after class group change failed", e);
            return 0;
        }
    }
}
