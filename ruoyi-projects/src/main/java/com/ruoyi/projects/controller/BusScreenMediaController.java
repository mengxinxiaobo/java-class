package com.ruoyi.projects.controller;

import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.projects.domain.BusScreenMedia;
import com.ruoyi.projects.service.IBusScreenMediaService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Navigation and scenery image controller.
 */
@RestController
@RequestMapping("/projects/screenMedia")
public class BusScreenMediaController extends BaseController
{
    @Autowired
    private IBusScreenMediaService busScreenMediaService;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @PreAuthorize("@ss.hasPermi('projects:screenMedia:list')")
    @DataScope(deptAlias = "m")
    @GetMapping("/list")
    public TableDataInfo list(BusScreenMedia busScreenMedia)
    {
        startPage();
        List<BusScreenMedia> list = busScreenMediaService.selectBusScreenMediaList(busScreenMedia);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('projects:screenMedia:export')")
    @DataScope(deptAlias = "m")
    @Log(title = "Screen Media", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BusScreenMedia busScreenMedia)
    {
        List<BusScreenMedia> list = busScreenMediaService.selectBusScreenMediaList(busScreenMedia);
        ExcelUtil<BusScreenMedia> util = new ExcelUtil<BusScreenMedia>(BusScreenMedia.class);
        util.exportExcel(response, list, "screen_media");
    }

    @PreAuthorize("@ss.hasPermi('projects:screenMedia:query')")
    @GetMapping(value = "/{mediaId}")
    public AjaxResult getInfo(@PathVariable("mediaId") Long mediaId)
    {
        BusScreenMedia media = busScreenMediaService.selectBusScreenMediaByMediaId(mediaId);
        if (media != null)
        {
            dataScopeService.checkDeptInScope(media.getDeptId());
        }
        return success(media);
    }

    @PreAuthorize("@ss.hasPermi('projects:screenMedia:add')")
    @Log(title = "Screen Media", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody BusScreenMedia busScreenMedia)
    {
        return toAjax(busScreenMediaService.insertBusScreenMedia(busScreenMedia));
    }

    @PreAuthorize("@ss.hasPermi('projects:screenMedia:edit')")
    @Log(title = "Screen Media", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody BusScreenMedia busScreenMedia)
    {
        return toAjax(busScreenMediaService.updateBusScreenMedia(busScreenMedia));
    }

    @PreAuthorize("@ss.hasPermi('projects:screenMedia:remove')")
    @Log(title = "Screen Media", businessType = BusinessType.DELETE)
    @DeleteMapping("/{mediaIds}")
    public AjaxResult remove(@PathVariable Long[] mediaIds)
    {
        int rows = busScreenMediaService.deleteBusScreenMediaByMediaIds(mediaIds);
        busScreenMediaService.pushMediaNow(null, null);
        return toAjax(rows);
    }

    @PreAuthorize("@ss.hasPermi('projects:screenMedia:push')")
    @PostMapping("/pushNow")
    public AjaxResult pushNow(@RequestParam(value = "mediaType", required = false) String mediaType,
        @RequestParam(value = "targetTerminalId", required = false) Long targetTerminalId)
    {
        return busScreenMediaService.pushMediaNow(mediaType, targetTerminalId);
    }
}
