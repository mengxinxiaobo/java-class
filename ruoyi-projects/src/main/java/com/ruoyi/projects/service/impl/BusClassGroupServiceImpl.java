package com.ruoyi.projects.service.impl;

import java.util.List;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.projects.domain.BusClass;
import com.ruoyi.projects.domain.BusClassGroup;
import com.ruoyi.projects.mapper.BusClassGroupMapper;
import com.ruoyi.projects.mapper.BusClassMapper;
import com.ruoyi.projects.mapper.BusStudentMapper;
import com.ruoyi.projects.service.IBusClassGroupService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BusClassGroupServiceImpl implements IBusClassGroupService
{
    @Autowired
    private BusClassGroupMapper busClassGroupMapper;

    @Autowired
    private BusClassMapper busClassMapper;

    @Autowired
    private BusStudentMapper busStudentMapper;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Override
    public BusClassGroup selectBusClassGroupByGroupId(Long groupId)
    {
        return busClassGroupMapper.selectBusClassGroupByGroupId(groupId);
    }

    @Override
    public BusClassGroup selectBusClassGroupByClassAndCode(Long classId, String groupCode)
    {
        return busClassGroupMapper.selectBusClassGroupByClassAndCode(classId, groupCode);
    }

    @Override
    public List<BusClassGroup> selectBusClassGroupList(BusClassGroup busClassGroup)
    {
        return busClassGroupMapper.selectBusClassGroupList(busClassGroup);
    }

    @Override
    public int insertBusClassGroup(BusClassGroup busClassGroup)
    {
        BusClass cls = requireClassInScope(busClassGroup.getClassId());
        BusClassGroup exists = busClassGroupMapper.selectBusClassGroupByClassAndCode(
                busClassGroup.getClassId(), busClassGroup.getGroupCode());
        if (exists != null)
        {
            throw new ServiceException("同一班级下小组编码不能重复");
        }
        if (busClassGroup.getGroupId() == null)
        {
            Long maxId = busClassGroupMapper.selectMaxGroupId();
            busClassGroup.setGroupId(maxId == null ? 1L : maxId + 1L);
        }
        busClassGroup.setDeptId(cls.getDeptId());
        busClassGroup.setCreateTime(DateUtils.getNowDate());
        return busClassGroupMapper.insertBusClassGroup(busClassGroup);
    }

    @Override
    @Transactional
    public int updateBusClassGroup(BusClassGroup busClassGroup)
    {
        BusClassGroup old = busClassGroupMapper.selectBusClassGroupByGroupId(busClassGroup.getGroupId());
        if (old == null)
        {
            throw new ServiceException("小组不存在");
        }
        requireClassInScope(old.getClassId());
        busClassGroup.setClassId(old.getClassId());
        busClassGroup.setGroupCode(old.getGroupCode());
        busClassGroup.setDeptId(old.getDeptId());
        busClassGroup.setUpdateTime(DateUtils.getNowDate());
        return busClassGroupMapper.updateBusClassGroup(busClassGroup);
    }

    @Override
    @Transactional
    public int deleteBusClassGroupByGroupIds(Long[] groupIds)
    {
        int rows = 0;
        if (groupIds != null)
        {
            for (Long groupId : groupIds)
            {
                rows += deleteBusClassGroupByGroupId(groupId);
            }
        }
        return rows;
    }

    @Override
    @Transactional
    public int deleteBusClassGroupByGroupId(Long groupId)
    {
        BusClassGroup group = busClassGroupMapper.selectBusClassGroupByGroupId(groupId);
        if (group == null)
        {
            return 0;
        }
        requireClassInScope(group.getClassId());
        int studentCount = busStudentMapper.countStudentsByGroupId(groupId);
        if (studentCount > 0)
        {
            throw new ServiceException("该小组下还有学员，请先调整学员小组后再删除");
        }
        return busClassGroupMapper.deleteBusClassGroupByGroupId(groupId);
    }

    private BusClass requireClassInScope(Long classId)
    {
        BusClass cls = busClassMapper.selectBusClassByClassId(classId);
        if (cls == null)
        {
            throw new ServiceException("班级不存在");
        }
        dataScopeService.checkDeptInScope(cls.getDeptId());
        return cls;
    }
}
