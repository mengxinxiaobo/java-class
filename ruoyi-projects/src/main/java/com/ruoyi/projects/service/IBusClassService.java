package com.ruoyi.projects.service;

import java.util.List;
import com.ruoyi.projects.domain.BusClass;

public interface IBusClassService
{
    public BusClass selectBusClassByClassId(Long classId);
    public List<BusClass> selectBusClassList(BusClass busClass);
    public int insertBusClass(BusClass busClass);
    public int updateBusClass(BusClass busClass);
    public int deleteBusClassByClassIds(Long[] classIds);
    public int deleteBusClassByClassId(Long classId);
}
