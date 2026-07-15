package com.ruoyi.projects.controller;

import java.util.HashMap;
import java.util.Date;
import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.format.annotation.DateTimeFormat;
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.projects.domain.BusCourse;
import com.ruoyi.projects.domain.BusCourseStudentBind;
import com.ruoyi.projects.service.IBusCourseService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import com.ruoyi.projects.websocket.TerminalWebSocketHandler;

@RestController
@RequestMapping("/projects/courseManage")
/**
 * 课程业务管理入口。
 *
 * 说明：
 * 1. 本控制器维护的是课程实例，而不是课程目录；
 * 2. 课程保存后，业务层会自动生成课程学员快照和考勤；
 * 3. 分组课程以 bus_course_group_room 作为正式配置来源；
 * 4. 课程变化后，需要同步刷新安卓终端当前课程数据。
 */
public class BusCourseController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(BusCourseController.class);

    @Autowired
    private IBusCourseService busCourseService;

    @Autowired
    private TerminalWebSocketHandler terminalWebSocketHandler;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @PreAuthorize("@ss.hasPermi('projects:course:list')")
    @DataScope(deptAlias = "c")
    @GetMapping("/list")
    /** 查询课程实例列表。 */
    public TableDataInfo list(BusCourse busCourse)
    {
        startPage();
        List<BusCourse> list = busCourseService.selectBusCourseList(busCourse);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('projects:course:export')")
    @DataScope(deptAlias = "c")
    @Log(title = "Course Management", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BusCourse busCourse)
    {
        List<BusCourse> list = busCourseService.selectBusCourseList(busCourse);
        ExcelUtil<BusCourse> util = new ExcelUtil<BusCourse>(BusCourse.class);
        util.exportExcel(response, list, "course_data");
    }

    @PreAuthorize("@ss.hasPermi('projects:course:query')")
    @GetMapping(value = "/{courseId}")
    /** 查询课程详情，返回时会带出分组课程兼容配置。 */
    public AjaxResult getInfo(@PathVariable("courseId") Long courseId)
    {
        BusCourse course = busCourseService.selectBusCourseByCourseId(courseId);
        if (course != null)
        {
            dataScopeService.checkDeptInScope(course.getDeptId());
        }
        return success(course);
    }

    @PreAuthorize("@ss.hasPermi('projects:course:list')")
    @GetMapping("/options")
    /** 查询课程编辑页面需要的候选项，如教室、教师、班级、学员、小组等。 */
    public AjaxResult options(
        Long classId,
        Long courseId,
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date startTime,
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date endTime)
    {
        return success(busCourseService.selectOptions(classId, courseId, startTime, endTime));
    }

    @PreAuthorize("@ss.hasPermi('projects:course:add')")
    @Log(title = "Course Management", businessType = BusinessType.INSERT)
    @PostMapping
    /** 新增课程后，会自动绑定学员、生成考勤并推送终端。 */
    public AjaxResult add(@RequestBody BusCourse busCourse)
    {
        int rows = busCourseService.insertBusCourse(busCourse);
        if (rows > 0)
        {
            pushLatestCoursesToAndroid();
        }
        return toAjax(rows);
    }

    @PreAuthorize("@ss.hasPermi('projects:course:edit')")
    @Log(title = "Course Management", businessType = BusinessType.UPDATE)
    @PutMapping
    /** 修改课程后，如影响上课班级/教室/分组配置，会重建课程快照。 */
    public AjaxResult edit(@RequestBody BusCourse busCourse)
    {
        int rows = busCourseService.updateBusCourse(busCourse);
        if (rows > 0)
        {
            pushLatestCoursesToAndroid();
        }
        return toAjax(rows);
    }

    @PreAuthorize("@ss.hasPermi('projects:course:edit')")
    @Log(title = "Course Student Binding", businessType = BusinessType.UPDATE)
    @PostMapping("/bindStudents")
    /** 手工重绑课程学员。整班课与分组课会走不同绑定逻辑。 */
    public AjaxResult bindStudents(@RequestBody BusCourseStudentBind bind)
    {
        int rows = busCourseService.bindStudents(bind);
        if (rows > 0)
        {
            pushLatestCoursesToAndroid();
        }
        return AjaxResult.success("Bound", rows);
    }

    @PreAuthorize("@ss.hasPermi('projects:course:remove')")
    @Log(title = "Course Management", businessType = BusinessType.DELETE)
    @DeleteMapping("/{courseIds}")
    /** 删除课程前，会先删除课程快照、考勤和分组课程配置。 */
    public AjaxResult remove(@PathVariable Long[] courseIds)
    {
        int rows = busCourseService.deleteBusCourseByCourseIds(courseIds);
        if (rows > 0)
        {
            pushLatestCoursesToAndroid();
        }
        return toAjax(rows);
    }

    @PreAuthorize("@ss.hasPermi('projects:course:list')")
    @PostMapping("/pushNow")
    /** 手工触发一次当前课程推送，便于检查安卓端显示效果。 */
    public AjaxResult pushNow()
    {
        int pushed = pushLatestCoursesToAndroid();
        Map<String, Object> result = new HashMap<>();
        result.put("onlineCount", terminalWebSocketHandler.onlineCount());
        result.put("pushedCount", pushed);
        return AjaxResult.success("已推送课程信息", result);
    }

    private int pushLatestCoursesToAndroid()
    {
        try
        {
            // 课程变化通常直接影响终端首页显示，因此统一触发在线终端刷新。
            int pushed = terminalWebSocketHandler.pushCurrentCoursesToOnlineTerminals(dataScopeService.restrictedDeptId());
            log.info("Auto push courses to android finished, online={}, pushed={}", terminalWebSocketHandler.onlineCount(), pushed);
            return pushed;
        }
        catch (Exception e)
        {
            log.error("Auto push courses to android failed", e);
            return 0;
        }
    }
}
