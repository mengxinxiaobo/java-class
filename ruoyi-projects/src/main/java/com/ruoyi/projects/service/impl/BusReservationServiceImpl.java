package com.ruoyi.projects.service.impl;

import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.domain.BusReservation;
import com.ruoyi.projects.domain.BusTerminal;
import com.ruoyi.projects.mapper.BusReservationMapper;
import com.ruoyi.projects.service.IBusReservationService;
import com.ruoyi.projects.service.IBusTerminalService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import com.ruoyi.projects.websocket.TerminalWebSocketHandler;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 预约信息Service业务层处理
 */
@Service
public class BusReservationServiceImpl implements IBusReservationService
{
    @Autowired
    private BusReservationMapper busReservationMapper;

    @Autowired
    private IBusTerminalService busTerminalService;

    @Autowired
    private TerminalWebSocketHandler terminalWebSocketHandler;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Override
    public BusReservation selectBusReservationByReservationId(Long reservationId)
    {
        return busReservationMapper.selectBusReservationByReservationId(reservationId);
    }

    @Override
    public java.util.List<BusReservation> selectBusReservationList(BusReservation busReservation)
    {
        return busReservationMapper.selectBusReservationList(busReservation);
    }

    @Override
    public int insertBusReservation(BusReservation busReservation)
    {
        if (busReservation.getReservationId() == null)
        {
            Long maxId = busReservationMapper.selectMaxReservationId();
            busReservation.setReservationId(maxId == null ? 1L : maxId + 1L);
        }
        if (StringUtils.isEmpty(busReservation.getTargetType()))
        {
            busReservation.setTargetType("1");
        }
        if (StringUtils.isEmpty(busReservation.getStatus()))
        {
            busReservation.setStatus("0");
        }
        if (StringUtils.isEmpty(busReservation.getIsPushed()))
        {
            busReservation.setIsPushed("0");
        }
        if ("2".equals(busReservation.getTargetType()))
        {
            dataScopeService.checkTerminalScope(busReservation.getTargetTerminalId());
        }
        busReservation.setDeptId(dataScopeService.deptForInsert(busReservation.getDeptId()));
        busReservation.setCreateTime(DateUtils.getNowDate());
        return busReservationMapper.insertBusReservation(busReservation);
    }

    @Override
    public int updateBusReservation(BusReservation busReservation)
    {
        BusReservation old = busReservationMapper.selectBusReservationByReservationId(busReservation.getReservationId());
        if (old != null)
        {
            dataScopeService.checkDeptInScope(old.getDeptId());
        }
        if ("2".equals(busReservation.getTargetType()))
        {
            dataScopeService.checkTerminalScope(busReservation.getTargetTerminalId());
        }
        if (busReservation.getDeptId() != null)
        {
            busReservation.setDeptId(dataScopeService.deptForInsert(busReservation.getDeptId()));
        }
        busReservation.setUpdateTime(DateUtils.getNowDate());
        return busReservationMapper.updateBusReservation(busReservation);
    }

    @Override
    public int deleteBusReservationByReservationIds(Long[] reservationIds)
    {
        if (reservationIds != null)
        {
            for (Long reservationId : reservationIds)
            {
                BusReservation reservation = busReservationMapper.selectBusReservationByReservationId(reservationId);
                if (reservation != null)
                {
                    dataScopeService.checkDeptInScope(reservation.getDeptId());
                }
            }
        }
        return busReservationMapper.deleteBusReservationByReservationIds(reservationIds);
    }

    @Override
    public int deleteBusReservationByReservationId(Long reservationId)
    {
        BusReservation reservation = busReservationMapper.selectBusReservationByReservationId(reservationId);
        if (reservation != null)
        {
            dataScopeService.checkDeptInScope(reservation.getDeptId());
        }
        return busReservationMapper.deleteBusReservationByReservationId(reservationId);
    }

    @Override
    public AjaxResult pushReservationNow(Long reservationId)
    {
        BusReservation reservation = busReservationMapper.selectBusReservationByReservationId(reservationId);
        if (reservation == null)
        {
            return AjaxResult.error("预约信息不存在");
        }
        if ("1".equals(reservation.getStatus()))
        {
            return AjaxResult.error("预约信息已停用，无法推送");
        }
        dataScopeService.checkDeptInScope(reservation.getDeptId());

        int pushedCount = 0;
        String pushResult;
        if ("2".equals(reservation.getTargetType()))
        {
            if (reservation.getTargetTerminalId() == null)
            {
                return AjaxResult.error("指定设备推送时，设备ID不能为空");
            }
            dataScopeService.checkTerminalScope(reservation.getTargetTerminalId());
            BusTerminal terminal = busTerminalService.selectBusTerminalByTerminalId(reservation.getTargetTerminalId());
            if (terminal == null || StringUtils.isEmpty(terminal.getMacAddress()))
            {
                return AjaxResult.error("指定设备不存在或未绑定MAC地址");
            }
            boolean success = terminalWebSocketHandler.pushCurrentCoursesToTerminal(terminal.getMacAddress());
            if (!success)
            {
                pushResult = "设备未在线或推送失败";
                busReservationMapper.updatePushResult(reservation.getReservationId(), "0", new Date(), pushResult);
                return AjaxResult.error("推送失败：" + pushResult);
            }
            pushedCount = 1;
            pushResult = "已推送到设备ID=" + reservation.getTargetTerminalId();
        }
        else
        {
            pushedCount = terminalWebSocketHandler.pushCurrentCoursesToOnlineTerminals(dataScopeService.restrictedDeptId());
            if (pushedCount <= 0)
            {
                pushResult = "暂无在线设备";
                busReservationMapper.updatePushResult(reservation.getReservationId(), "0", new Date(), pushResult);
                return AjaxResult.error("推送失败：" + pushResult);
            }
            pushResult = "全局推送成功，设备数=" + pushedCount;
        }

        busReservationMapper.updatePushResult(reservation.getReservationId(), "1", new Date(), pushResult);
        Map<String, Object> result = new HashMap<>();
        result.put("reservationId", reservation.getReservationId());
        result.put("pushedCount", pushedCount);
        result.put("pushResult", pushResult);
        return AjaxResult.success("推送成功", result);
    }
}
