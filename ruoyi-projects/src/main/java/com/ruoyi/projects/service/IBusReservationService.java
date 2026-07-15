package com.ruoyi.projects.service;

import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.projects.domain.BusReservation;
import java.util.List;

/**
 * 预约信息Service接口
 */
public interface IBusReservationService
{
    public BusReservation selectBusReservationByReservationId(Long reservationId);

    public List<BusReservation> selectBusReservationList(BusReservation busReservation);

    public int insertBusReservation(BusReservation busReservation);

    public int updateBusReservation(BusReservation busReservation);

    public int deleteBusReservationByReservationIds(Long[] reservationIds);

    public int deleteBusReservationByReservationId(Long reservationId);

    public AjaxResult pushReservationNow(Long reservationId);
}
