package com.ruoyi.projects.controller;

import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.projects.domain.BusStudent;
import com.ruoyi.projects.service.IBusStudentService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import com.ruoyi.projects.websocket.TerminalWebSocketHandler;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

@RestController
@RequestMapping("/projects/student")
/**
 * 学员主数据管理入口。
 *
 * 说明：
 * 1. 这里维护的是学员“当前状态”；
 * 2. 当前状态变化后，业务层会同步刷新受影响课程的快照与考勤；
 * 3. 课程发生时的现场数据不直接保存在本表，而是在课程学员快照中固化。
 */
public class BusStudentController extends BaseController
{
    @Autowired
    private IBusStudentService busStudentService;

    @Autowired
    private TerminalWebSocketHandler terminalWebSocketHandler;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @PreAuthorize("@ss.hasPermi('projects:student:list')")
    @DataScope(deptAlias = "s")
    @GetMapping("/list")
    /** 查询学员当前主数据列表。 */
    public TableDataInfo list(BusStudent busStudent)
    {
        startPage();
        List<BusStudent> list = busStudentService.selectBusStudentList(busStudent);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('projects:student:export')")
    @Log(title = "学员管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BusStudent busStudent)
    {
        List<BusStudent> list = busStudentService.selectBusStudentList(busStudent);
        ExcelUtil<BusStudent> util = new ExcelUtil<>(BusStudent.class);
        util.exportExcel(response, list, "学员数据");
    }

    @PreAuthorize("@ss.hasPermi('projects:student:query')")
    @GetMapping(value = "/{studentId}")
    /** 查询单个学员详情。 */
    public AjaxResult getInfo(@PathVariable("studentId") Long studentId)
    {
        return success(busStudentService.selectBusStudentByStudentId(studentId));
    }

    @PreAuthorize("@ss.hasPermi('projects:student:add')")
    @Log(title = "学员管理", businessType = BusinessType.INSERT)
    @PostMapping
    /** 新增学员后，业务层会补建相关课程快照与考勤。 */
    public AjaxResult add(@RequestBody BusStudent busStudent)
    {
        int rows = busStudentService.insertBusStudent(busStudent);
        AjaxResult result = toAjax(rows);
        if (rows > 0)
        {
            result.put("pushedCount", pushLatestCoursesToAndroid());
        }
        return result;
    }

    @PreAuthorize("@ss.hasPermi('projects:student:edit')")
    @Log(title = "学员管理", businessType = BusinessType.UPDATE)
    @PutMapping
    /** 修改学员当前班级/小组/座位后，会刷新受影响课程的展示数据。 */
    public AjaxResult edit(@RequestBody BusStudent busStudent)
    {
        int rows = busStudentService.updateBusStudent(busStudent);
        AjaxResult result = toAjax(rows);
        if (rows > 0)
        {
            result.put("pushedCount", pushLatestCoursesToAndroid());
        }
        return result;
    }

    @PreAuthorize("@ss.hasPermi('projects:student:remove')")
    @Log(title = "学员管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{studentIds}")
    /** 删除学员前，会先清理课程学员快照与考勤引用。 */
    public AjaxResult remove(@PathVariable Long[] studentIds)
    {
        int rows = busStudentService.deleteBusStudentByStudentIds(studentIds);
        AjaxResult result = toAjax(rows);
        if (rows > 0)
        {
            result.put("pushedCount", pushLatestCoursesToAndroid());
        }
        return result;
    }

    @GetMapping("/groups")
    /** 按班级查询可选小组，用于前端表单联动。 */
    public AjaxResult groups(@RequestParam("classId") Long classId)
    {
        List<Map<String, Object>> groups = busStudentService.selectGroupOptionsByClassId(classId);
        return success(groups);
    }

    private int pushLatestCoursesToAndroid()
    {
        try
        {
            // 学员信息变化会直接影响终端展示的课程学员、座位图和签到状态。
            return terminalWebSocketHandler.pushCurrentCoursesToOnlineTerminals(dataScopeService.restrictedDeptId());
        }
        catch (Exception e)
        {
            logger.error("Push courses and seat map after student change failed", e);
            return 0;
        }
    }
}
