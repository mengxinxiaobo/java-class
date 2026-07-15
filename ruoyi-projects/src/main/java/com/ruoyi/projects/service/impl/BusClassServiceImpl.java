package com.ruoyi.projects.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.projects.domain.BusClass;
import com.ruoyi.projects.mapper.BusClassGroupMapper;
import com.ruoyi.projects.mapper.BusClassMapper;
import com.ruoyi.projects.service.IBusClassService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class BusClassServiceImpl implements IBusClassService
{
    @Autowired
    private BusClassMapper busClassMapper;

    @Autowired
    private BusClassGroupMapper busClassGroupMapper;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Override
    public BusClass selectBusClassByClassId(Long classId)
    {
        return busClassMapper.selectBusClassByClassId(classId);
    }

    @Override
    public List<BusClass> selectBusClassList(BusClass busClass)
    {
        return busClassMapper.selectBusClassList(busClass);
    }

    @Override
    public int insertBusClass(BusClass busClass)
    {
        busClass.setDeptId(dataScopeService.deptForInsert(busClass.getDeptId()));
        busClass.setCreateTime(DateUtils.getNowDate());
        return busClassMapper.insertBusClass(busClass);
    }

    @Override
    public int updateBusClass(BusClass busClass)
    {
        BusClass old = busClassMapper.selectBusClassByClassId(busClass.getClassId());
        if (old != null) dataScopeService.checkDeptInScope(old.getDeptId());
        if (busClass.getDeptId() != null)
            busClass.setDeptId(dataScopeService.deptForInsert(busClass.getDeptId()));
        busClass.setUpdateTime(DateUtils.getNowDate());
        return busClassMapper.updateBusClass(busClass);
    }

    @Override
    public int deleteBusClassByClassIds(Long[] classIds)
    {
        if (classIds != null)
            for (Long classId : classIds)
            {
                BusClass cls = busClassMapper.selectBusClassByClassId(classId);
                if (cls != null) dataScopeService.checkDeptInScope(cls.getDeptId());
                busClassGroupMapper.deleteBusClassGroupByClassId(classId);
            }
        return busClassMapper.deleteBusClassByClassIds(classIds);
    }

    @Override
    public int deleteBusClassByClassId(Long classId)
    {
        BusClass cls = busClassMapper.selectBusClassByClassId(classId);
        if (cls != null) dataScopeService.checkDeptInScope(cls.getDeptId());
        busClassGroupMapper.deleteBusClassGroupByClassId(classId);
        return busClassMapper.deleteBusClassByClassId(classId);
    }
}
