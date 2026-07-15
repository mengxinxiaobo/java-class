package com.ruoyi.projects.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.projects.mapper.BusTerminalMapper;
import com.ruoyi.projects.mapper.BusRoomMapper;
import com.ruoyi.projects.domain.BusTerminal;
import com.ruoyi.projects.domain.BusRoom;
import com.ruoyi.projects.service.IBusTerminalService;
import com.ruoyi.projects.service.ProjectDataScopeService;

/**
 * 终端设备Service业务层处理
 * 
 * @author DING
 * @date 2026-04-05
 */
@Service
public class BusTerminalServiceImpl implements IBusTerminalService 
{
    @Autowired
    private BusTerminalMapper busTerminalMapper;

    @Autowired
    private BusRoomMapper busRoomMapper;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    /**
     * 查询终端设备
     * 
     * @param terminalId 终端设备主键
     * @return 终端设备
     */
    @Override
    public BusTerminal selectBusTerminalByTerminalId(Long terminalId)
    {
        return busTerminalMapper.selectBusTerminalByTerminalId(terminalId);
    }

    /**
     * 查询终端设备列表
     * 
     * @param busTerminal 终端设备
     * @return 终端设备
     */
    @Override
    public List<BusTerminal> selectBusTerminalList(BusTerminal busTerminal)
    {
        return busTerminalMapper.selectBusTerminalList(busTerminal);
    }

    /**
     * 新增终端设备
     * 
     * @param busTerminal 终端设备
     * @return 结果
     */
    @Override
    public int insertBusTerminal(BusTerminal busTerminal)
    {
        if (busTerminal.getTerminalId() == null)
        {
            Long maxId = busTerminalMapper.selectMaxTerminalId();
            busTerminal.setTerminalId(maxId == null ? 100001L : maxId + 1L);
        }
        applyDept(busTerminal);
        busTerminal.setCreateTime(DateUtils.getNowDate());
        return busTerminalMapper.insertBusTerminal(busTerminal);
    }

    /**
     * 修改终端设备
     * 
     * @param busTerminal 终端设备
     * @return 结果
     */
    @Override
    public int updateBusTerminal(BusTerminal busTerminal)
    {
        Long targetTerminalId = busTerminal.getOldTerminalId() == null ? busTerminal.getTerminalId() : busTerminal.getOldTerminalId();
        BusTerminal old = busTerminalMapper.selectBusTerminalByTerminalId(targetTerminalId);
        if (old != null)
        {
            dataScopeService.checkDeptInScope(old.getDeptId());
        }
        applyDept(busTerminal);
        return busTerminalMapper.updateBusTerminal(busTerminal);
    }

    private void applyDept(BusTerminal busTerminal)
    {
        if (busTerminal.getRoomId() != null)
        {
            BusRoom room = busRoomMapper.selectBusRoomByRoomId(busTerminal.getRoomId());
            if (room != null && room.getDeptId() != null)
            {
                dataScopeService.checkDeptInScope(room.getDeptId());
                busTerminal.setDeptId(room.getDeptId());
                return;
            }
        }
        busTerminal.setDeptId(dataScopeService.deptForInsert(busTerminal.getDeptId()));
    }

    /**
     * 批量删除终端设备
     * 
     * @param terminalIds 需要删除的终端设备主键
     * @return 结果
     */
    @Override
    public int deleteBusTerminalByTerminalIds(Long[] terminalIds)
    {
        if (terminalIds != null)
        {
            for (Long terminalId : terminalIds)
            {
                BusTerminal terminal = busTerminalMapper.selectBusTerminalByTerminalId(terminalId);
                if (terminal != null)
                {
                    dataScopeService.checkDeptInScope(terminal.getDeptId());
                }
            }
        }
        return busTerminalMapper.deleteBusTerminalByTerminalIds(terminalIds);
    }

    /**
     * 删除终端设备信息
     * 
     * @param terminalId 终端设备主键
     * @return 结果
     */
    @Override
    public int deleteBusTerminalByTerminalId(Long terminalId)
    {
        BusTerminal terminal = busTerminalMapper.selectBusTerminalByTerminalId(terminalId);
        if (terminal != null)
        {
            dataScopeService.checkDeptInScope(terminal.getDeptId());
        }
        return busTerminalMapper.deleteBusTerminalByTerminalId(terminalId);
    }
}
