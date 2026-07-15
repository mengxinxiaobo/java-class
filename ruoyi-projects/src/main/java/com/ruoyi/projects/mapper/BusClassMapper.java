package com.ruoyi.projects.mapper;

import java.util.List;
import com.ruoyi.projects.domain.BusClass;

public interface BusClassMapper
{
    public BusClass selectBusClassByClassId(Long classId);
    public List<BusClass> selectBusClassList(BusClass busClass);
    public int insertBusClass(BusClass busClass);
    public int updateBusClass(BusClass busClass);
    public int deleteBusClassByClassId(Long classId);
    public int deleteBusClassByClassIds(Long[] classIds);
}
