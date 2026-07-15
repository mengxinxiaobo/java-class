package com.ruoyi.projects.mapper;

import java.util.List;
import java.util.Map;
import com.ruoyi.projects.domain.BusRoom;

/**
 * 教室管理Mapper接口
 * 
 * @author ruoyi
 * @date 2026-04-16
 */
public interface BusRoomMapper 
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

    public Long selectDefaultRoomId();

    public Long selectAnyRoomId();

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
     * 查询占用该教室的课程引用
     *
     * @param roomId 教室ID
     * @return 课程引用列表
     */
    public List<Map<String, Object>> selectCourseRoomReferences(Long roomId);

    /**
     * 删除教室管理
     * 
     * @param roomId 教室管理主键
     * @return 结果
     */
    public int deleteBusRoomByRoomId(Long roomId);

    /**
     * 批量删除教室管理
     * 
     * @param roomIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteBusRoomByRoomIds(Long[] roomIds);
}
