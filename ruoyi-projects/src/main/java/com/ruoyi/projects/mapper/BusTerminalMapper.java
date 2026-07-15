package com.ruoyi.projects.mapper;

import java.util.List;
import com.ruoyi.projects.domain.BusTerminal;
import org.apache.ibatis.annotations.Param;

/**
 * 终端设备Mapper接口
 * 
 * @author DING
 * @date 2026-04-05
 */
public interface BusTerminalMapper 
{
    /**
     * 查询终端设备
     * 
     * @param terminalId 终端设备主键
     * @return 终端设备
     */
    public BusTerminal selectBusTerminalByTerminalId(Long terminalId);

    public Long selectMaxTerminalId();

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

    public int updateAppVersionReport(@Param("terminalId") Long terminalId,
        @Param("versionCode") Long versionCode, @Param("versionName") String versionName);

    public int updateScreenBacklightReport(@Param("terminalId") Long terminalId,
        @Param("enabled") Boolean enabled, @Param("resultCode") Integer resultCode,
        @Param("message") String message);

    /**
     * 删除终端设备
     * 
     * @param terminalId 终端设备主键
     * @return 结果
     */
    public int deleteBusTerminalByTerminalId(Long terminalId);

    /**
     * 批量删除终端设备
     * 
     * @param terminalIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteBusTerminalByTerminalIds(Long[] terminalIds);
}
