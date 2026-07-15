package com.ruoyi.projects.controller;

import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.projects.domain.BusNotice;
import com.ruoyi.projects.service.IBusNoticeService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import java.util.List;
import javax.servlet.http.HttpServletResponse;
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

/**
 * 通知公告Controller
 */
@RestController
@RequestMapping("/projects/notice")
public class BusNoticeController extends BaseController
{
    @Autowired
    private IBusNoticeService busNoticeService;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    /**
     * 查询通知公告列表
     */
    @PreAuthorize("@ss.hasPermi('projects:notice:list')")
    @DataScope(deptAlias = "n")
    @GetMapping("/list")
    public TableDataInfo list(BusNotice busNotice)
    {
        startPage();
        List<BusNotice> list = busNoticeService.selectBusNoticeList(busNotice);
        return getDataTable(list);
    }

    /**
     * 导出通知公告列表
     */
    @PreAuthorize("@ss.hasPermi('projects:notice:export')")
    @DataScope(deptAlias = "n")
    @Log(title = "通知公告", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BusNotice busNotice)
    {
        List<BusNotice> list = busNoticeService.selectBusNoticeList(busNotice);
        ExcelUtil<BusNotice> util = new ExcelUtil<BusNotice>(BusNotice.class);
        util.exportExcel(response, list, "通知公告数据");
    }

    /**
     * 获取通知公告详细信息
     */
    @PreAuthorize("@ss.hasPermi('projects:notice:query')")
    @GetMapping(value = "/{noticeId}")
    public AjaxResult getInfo(@PathVariable("noticeId") Long noticeId)
    {
        BusNotice notice = busNoticeService.selectBusNoticeByNoticeId(noticeId);
        if (notice != null)
        {
            dataScopeService.checkDeptInScope(notice.getDeptId());
        }
        return success(notice);
    }

    /**
     * 新增通知公告
     */
    @PreAuthorize("@ss.hasPermi('projects:notice:add')")
    @Log(title = "通知公告", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody BusNotice busNotice)
    {
        return toAjax(busNoticeService.insertBusNotice(busNotice));
    }

    /**
     * 修改通知公告
     */
    @PreAuthorize("@ss.hasPermi('projects:notice:edit')")
    @Log(title = "通知公告", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody BusNotice busNotice)
    {
        return toAjax(busNoticeService.updateBusNotice(busNotice));
    }

    /**
     * 删除通知公告
     */
    @PreAuthorize("@ss.hasPermi('projects:notice:remove')")
    @Log(title = "通知公告", businessType = BusinessType.DELETE)
    @DeleteMapping("/{noticeIds}")
    public AjaxResult remove(@PathVariable Long[] noticeIds)
    {
        return toAjax(busNoticeService.deleteBusNoticeByNoticeIds(noticeIds));
    }

    /**
     * 手动推送公告（可按配置推送到指定设备或全局）
     */
    @PreAuthorize("@ss.hasPermi('projects:notice:push')")
    @PostMapping("/pushNow/{noticeId}")
    public AjaxResult pushNow(@PathVariable("noticeId") Long noticeId)
    {
        return busNoticeService.pushNoticeNow(noticeId);
    }
}
