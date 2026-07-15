package com.ruoyi.projects.mapper;

import java.util.List;
import com.ruoyi.projects.domain.BusClassGroup;
import org.apache.ibatis.annotations.Param;

public interface BusClassGroupMapper
{
    public BusClassGroup selectBusClassGroupByGroupId(Long groupId);
    public BusClassGroup selectBusClassGroupByClassAndCode(@Param("classId") Long classId, @Param("groupCode") String groupCode);
    public BusClassGroup selectLeastStudentClassGroupByClassId(Long classId);
    public List<BusClassGroup> selectBusClassGroupList(BusClassGroup busClassGroup);
    public Long selectMaxGroupId();
    public int insertBusClassGroup(BusClassGroup busClassGroup);
    public int updateBusClassGroup(BusClassGroup busClassGroup);
    public int deleteBusClassGroupByGroupId(Long groupId);
    public int deleteBusClassGroupByGroupIds(Long[] groupIds);
    public int deleteBusClassGroupByClassId(Long classId);
}
