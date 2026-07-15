package com.ruoyi.projects.mapper;

import org.apache.ibatis.annotations.Param;

public interface ProjectDataScopeMapper
{
    int isDeptInScope(@Param("currentDeptId") Long currentDeptId, @Param("targetDeptId") Long targetDeptId);
}
