package com.ruoyi.projects.service;

import java.util.List;
import com.ruoyi.projects.domain.BusRoom;

/**
 * 教室管理Service接口
 * 
 * @author ruoyi
 * @date 2026-04-16
 */
public interface IBusRoomService 
{
    /**
     * 查询教室管理
     * 
     * @param roomId 教室管理主键
     * @return 教室管理
     */
    public BusRoom selectBusRoomByRoomId(Long roomId);

    /**
     * 查询教室管理列表
     * 
     * @param busRoom 教室管理
     * @return 教室管理集合
     */
    public List<BusRoom> selectBusRoomList(BusRoom busRoom);

    /**
     * 新增教室管理
     * 
     * @param busRoom 教室管理
     * @return 结果
     */
    public int insertBusRoom(BusRoom busRoom);

    /**
     * 修改教室管理
     * 
     * @param busRoom 教室管理
     * @return 结果
     */
    public int updateBusRoom(BusRoom busRoom);

    /**
     * 批量删除教室管理
     * 
     * @param roomIds 需要删除的教室管理主键集合
     * @return 结果
     */
    public int deleteBusRoomByRoomIds(Long[] roomIds);

    /**
     * 删除教室管理信息
     * 
     * @param roomId 教室管理主键
     * @return 结果
     */
    public int deleteBusRoomByRoomId(Long roomId);
}
