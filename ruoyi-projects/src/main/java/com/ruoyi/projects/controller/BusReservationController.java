package com.ruoyi.projects.controller;

import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.projects.domain.BusReservation;
import com.ruoyi.projects.service.IBusReservationService;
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
 * 预约信息Controller
 */
@RestController
@RequestMapping("/projects/reservation")
public class BusReservationController extends BaseController
{
    @Autowired
    private IBusReservationService busReservationService;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @PreAuthorize("@ss.hasPermi('projects:reservation:list')")
    @DataScope(deptAlias = "rv")
    @GetMapping("/list")
    public TableDataInfo list(BusReservation busReservation)
    {
        startPage();
        List<BusReservation> list = busReservationService.selectBusReservationList(busReservation);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('projects:reservation:export')")
    @DataScope(deptAlias = "rv")
    @Log(title = "预约信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, BusReservation busReservation)
    {
        List<BusReservation> list = busReservationService.selectBusReservationList(busReservation);
        ExcelUtil<BusReservation> util = new ExcelUtil<BusReservation>(BusReservation.class);
        util.exportExcel(response, list, "预约信息数据");
    }

    @PreAuthorize("@ss.hasPermi('projects:reservation:query')")
    @GetMapping(value = "/{reservationId}")
    public AjaxResult getInfo(@PathVariable("reservationId") Long reservationId)
    {
        BusReservation reservation = busReservationService.selectBusReservationByReservationId(reservationId);
        if (reservation != null)
        {
            dataScopeService.checkDeptInScope(reservation.getDeptId());
        }
        return success(reservation);
    }

    @PreAuthorize("@ss.hasPermi('projects:reservation:add')")
    @Log(title = "预约信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody BusReservation busReservation)
    {
        return toAjax(busReservationService.insertBusReservation(busReservation));
    }

    @PreAuthorize("@ss.hasPermi('projects:reservation:edit')")
    @Log(title = "预约信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody BusReservation busReservation)
    {
        return toAjax(busReservationService.updateBusReservation(busReservation));
    }

    @PreAuthorize("@ss.hasPermi('projects:reservation:remove')")
    @Log(title = "预约信息", businessType = BusinessType.DELETE)
    @DeleteMapping("/{reservationIds}")
    public AjaxResult remove(@PathVariable Long[] reservationIds)
    {
        return toAjax(busReservationService.deleteBusReservationByReservationIds(reservationIds));
    }

    /**
     * 手动推送预约（会同步到终端课表接口中的 reservations 字段）
     */
    @PreAuthorize("@ss.hasPermi('projects:reservation:push')")
    @PostMapping("/pushNow/{reservationId}")
    public AjaxResult pushNow(@PathVariable("reservationId") Long reservationId)
    {
        return busReservationService.pushReservationNow(reservationId);
    }
}
