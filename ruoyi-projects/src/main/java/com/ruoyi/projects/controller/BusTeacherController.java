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
import com.ruoyi.projects.domain.BusTeacher;
import com.ruoyi.projects.service.IBusTeacherService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

@RestController
@RequestMapping("/projects/teacher")
/**
 * 教师主数据管理入口。
 *
 * 说明：
 * 1. 本表保存教师当前主档；
 * 2. 课程现场展示所用的教师姓名，应以课程快照为准；
 * 3. 教师主档修改与课程快照刷新策略建议分开设计。
 */
public class BusTeacherController extends BaseController
{
    @Autowired
    private IBusTeacherService busTeacherService;

    @PreAuthorize("@ss.hasPermi('projects:teacher:list')")
    @DataScope(deptAlias = "t")
    @GetMapping("/list")
    /** 查询教师列表。 */
    public TableDataInfo list(BusTeacher busTeacher)
    {
        startPage();
        List<BusTeacher> list = busTeacherService.selectBusTeacherList(busTeacher);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('projects:teacher:export')")
    @Log(title = "教师管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BusTeacher busTeacher)
    {
        List<BusTeacher> list = busTeacherService.selectBusTeacherList(busTeacher);
        ExcelUtil<BusTeacher> util = new ExcelUtil<>(BusTeacher.class);
        util.exportExcel(response, list, "教师数据");
    }

    @PreAuthorize("@ss.hasPermi('projects:teacher:query')")
    @GetMapping(value = "/{teacherId}")
    /** 查询单个教师详情。 */
    public AjaxResult getInfo(@PathVariable("teacherId") Long teacherId)
    {
        return success(busTeacherService.selectBusTeacherByTeacherId(teacherId));
    }

    @PreAuthorize("@ss.hasPermi('projects:teacher:add')")
    @Log(title = "教师管理", businessType = BusinessType.INSERT)
    @PostMapping
    /** 新增教师主数据。 */
    public AjaxResult add(@RequestBody BusTeacher busTeacher)
    {
        return toAjax(busTeacherService.insertBusTeacher(busTeacher));
    }

    @PreAuthorize("@ss.hasPermi('projects:teacher:edit')")
    @Log(title = "教师管理", businessType = BusinessType.UPDATE)
    @PutMapping
    /** 修改教师主数据。 */
    public AjaxResult edit(@RequestBody BusTeacher busTeacher)
    {
        return toAjax(busTeacherService.updateBusTeacher(busTeacher));
    }

    @PreAuthorize("@ss.hasPermi('projects:teacher:remove')")
    @Log(title = "教师管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{teacherIds}")
    /** 删除教师前，业务上应确认课程配置与课程快照是否允许失去主档关联。 */
    public AjaxResult remove(@PathVariable Long[] teacherIds)
    {
        return toAjax(busTeacherService.deleteBusTeacherByTeacherIds(teacherIds));
    }
}
