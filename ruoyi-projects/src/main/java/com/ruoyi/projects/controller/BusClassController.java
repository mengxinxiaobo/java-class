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
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.projects.domain.BusClass;
import com.ruoyi.projects.service.IBusClassService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

@RestController
@RequestMapping("/projects/class")
/**
 * 班级主数据管理入口。
 *
 * 说明：
 * 1. 这里只维护“当前班级定义”，不直接维护课程快照；
 * 2. 班级是学员、小组、课程的上层归属实体；
 * 3. 班级主数据稳定后，再处理课程与学员等下游业务会更安全。
 */
public class BusClassController extends BaseController
{
    @Autowired
    private IBusClassService busClassService;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @PreAuthorize("@ss.hasPermi('projects:class:list')")
    @DataScope(deptAlias = "c")
    @GetMapping("/list")
    /** 查询班级列表。 */
    public TableDataInfo list(BusClass busClass)
    {
        startPage();
        List<BusClass> list = busClassService.selectBusClassList(busClass);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('projects:class:export')")
    @Log(title = "班级管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BusClass busClass)
    {
        List<BusClass> list = busClassService.selectBusClassList(busClass);
        ExcelUtil<BusClass> util = new ExcelUtil<>(BusClass.class);
        util.exportExcel(response, list, "班级数据");
    }

    @PreAuthorize("@ss.hasPermi('projects:class:query')")
    @GetMapping(value = "/{classId}")
    /** 查询单个班级详情。 */
    public AjaxResult getInfo(@PathVariable("classId") Long classId)
    {
        return success(busClassService.selectBusClassByClassId(classId));
    }

    @PreAuthorize("@ss.hasPermi('projects:class:add')")
    @Log(title = "班级管理", businessType = BusinessType.INSERT)
    @PostMapping
    /** 新增班级主数据。 */
    public AjaxResult add(@RequestBody BusClass busClass)
    {
        return toAjax(busClassService.insertBusClass(busClass));
    }

    @PreAuthorize("@ss.hasPermi('projects:class:edit')")
    @Log(title = "班级管理", businessType = BusinessType.UPDATE)
    @PutMapping
    /** 修改班级主数据。 */
    public AjaxResult edit(@RequestBody BusClass busClass)
    {
        return toAjax(busClassService.updateBusClass(busClass));
    }

    @PreAuthorize("@ss.hasPermi('projects:class:remove')")
    @Log(title = "班级管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{classIds}")
    /** 删除班级。建议先做引用检查，再决定是否允许删除。 */
    public AjaxResult remove(@PathVariable Long[] classIds)
    {
        return toAjax(busClassService.deleteBusClassByClassIds(classIds));
    }
}
