package com.ruoyi.projects.service;

import java.util.List;
import com.ruoyi.projects.domain.BusClassGroup;

public interface IBusClassGroupService
{
    public BusClassGroup selectBusClassGroupByGroupId(Long groupId);
    public BusClassGroup selectBusClassGroupByClassAndCode(Long classId, String groupCode);
    public List<BusClassGroup> selectBusClassGroupList(BusClassGroup busClassGroup);
    public int insertBusClassGroup(BusClassGroup busClassGroup);
    public int updateBusClassGroup(BusClassGroup busClassGroup);
    public int deleteBusClassGroupByGroupIds(Long[] groupIds);
    public int deleteBusClassGroupByGroupId(Long groupId);
}
