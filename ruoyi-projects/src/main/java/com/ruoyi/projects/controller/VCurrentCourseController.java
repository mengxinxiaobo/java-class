package com.ruoyi.projects.controller;

import java.util.HashMap;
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
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.projects.domain.VCurrentCourse;
import com.ruoyi.projects.service.IVCurrentCourseService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import com.ruoyi.projects.websocket.TerminalWebSocketHandler;

@RestController
@RequestMapping("/projects/course")
public class VCurrentCourseController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(VCurrentCourseController.class);

    @Autowired
    private IVCurrentCourseService vCurrentCourseService;

    @Autowired
    private TerminalWebSocketHandler terminalWebSocketHandler;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @PreAuthorize("@ss.hasPermi('projects:course:list')")
    @DataScope(deptAlias = "t")
    @GetMapping("/list")
    public TableDataInfo list(VCurrentCourse vCurrentCourse)
    {
        startPage();
        List<VCurrentCourse> list = vCurrentCourseService.selectVCurrentCourseList(vCurrentCourse);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('projects:course:list')")
    @PostMapping("/pushNow")
    public AjaxResult pushNow()
    {
        int pushed = pushLatestCoursesToAndroid();
        Map<String, Object> result = new HashMap<>();
        result.put("onlineCount", terminalWebSocketHandler.onlineCount());
        result.put("pushedCount", pushed);
        return AjaxResult.success("已推送当前课程", result);
    }

    @PreAuthorize("@ss.hasPermi('projects:course:export')")
    @DataScope(deptAlias = "t")
    @Log(title = "当前课程", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, VCurrentCourse vCurrentCourse)
    {
        List<VCurrentCourse> list = vCurrentCourseService.selectVCurrentCourseList(vCurrentCourse);
        ExcelUtil<VCurrentCourse> util = new ExcelUtil<VCurrentCourse>(VCurrentCourse.class);
        util.exportExcel(response, list, "当前课程数据");
    }

    @PreAuthorize("@ss.hasPermi('projects:course:query')")
    @GetMapping(value = "/{terminalId}")
    public AjaxResult getInfo(@PathVariable("terminalId") Long terminalId)
    {
        dataScopeService.checkTerminalScope(terminalId);
        return success(vCurrentCourseService.selectVCurrentCourseByTerminalId(terminalId));
    }

    @PreAuthorize("@ss.hasPermi('projects:course:add')")
    @Log(title = "当前课程", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody VCurrentCourse vCurrentCourse)
    {
        int rows = vCurrentCourseService.insertVCurrentCourse(vCurrentCourse);
        if (rows > 0)
        {
            pushLatestCoursesToAndroid();
        }
        return toAjax(rows);
    }

    @PreAuthorize("@ss.hasPermi('projects:course:edit')")
    @Log(title = "当前课程", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody VCurrentCourse vCurrentCourse)
    {
        int rows = vCurrentCourseService.updateVCurrentCourse(vCurrentCourse);
        if (rows > 0)
        {
            pushLatestCoursesToAndroid();
        }
        return toAjax(rows);
    }

    @PreAuthorize("@ss.hasPermi('projects:course:remove')")
    @Log(title = "当前课程", businessType = BusinessType.DELETE)
    @DeleteMapping("/{terminalIds}")
    public AjaxResult remove(@PathVariable Long[] terminalIds)
    {
        int rows = vCurrentCourseService.deleteVCurrentCourseByTerminalIds(terminalIds);
        if (rows > 0)
        {
            pushLatestCoursesToAndroid();
        }
        return toAjax(rows);
    }

    private int pushLatestCoursesToAndroid()
    {
        try
        {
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
