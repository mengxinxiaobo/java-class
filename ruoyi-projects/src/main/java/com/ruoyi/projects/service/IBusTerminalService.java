package com.ruoyi.projects.service;

import java.util.List;
import com.ruoyi.projects.domain.BusTerminal;

/**
 * 终端设备Service接口
 * 
 * @author DING
 * @date 2026-04-05
 */
public interface IBusTerminalService 
{
    /**
     * 查询终端设备
     * 
     * @param terminalId 终端设备主键
     * @return 终端设备
     */
    public BusTerminal selectBusTerminalByTerminalId(Long terminalId);

    /**
     * 查询终端设备列表
     * 
     * @param busTerminal 终端设备
     * @return 终端设备集合
     */
    public List<BusTerminal> selectBusTerminalList(BusTerminal busTerminal);

    /**
     * 新增终端设备
     * 
     * @param busTerminal 终端设备
     * @return 结果
     */
    public int insertBusTerminal(BusTerminal busTerminal);

    /**
     * 修改终端设备
     * 
     * @param busTerminal 终端设备
     * @return 结果
     */
    public int updateBusTerminal(BusTerminal busTerminal);

    /**
     * 批量删除终端设备
     * 
     * @param terminalIds 需要删除的终端设备主键集合
     * @return 结果
     */
    public int deleteBusTerminalByTerminalIds(Long[] terminalIds);

    /**
     * 删除终端设备信息
     * 
     * @param terminalId 终端设备主键
     * @return 结果
     */
    public int deleteBusTerminalByTerminalId(Long terminalId);
}
