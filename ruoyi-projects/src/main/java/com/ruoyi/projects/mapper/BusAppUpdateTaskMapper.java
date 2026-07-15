package com.ruoyi.projects.mapper;

import com.ruoyi.projects.domain.BusAppUpdateTask;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface BusAppUpdateTaskMapper
{
    Long selectMaxTaskId();
    BusAppUpdateTask selectBusAppUpdateTaskByTaskId(Long taskId);
    List<BusAppUpdateTask> selectBusAppUpdateTaskList(BusAppUpdateTask task);
    int insertBusAppUpdateTask(BusAppUpdateTask task);
    int updateTaskStatus(@Param("taskId") Long taskId, @Param("status") String status,
        @Param("progress") Integer progress, @Param("message") String message);
    int confirmTaskSuccess(@Param("terminalId") Long terminalId, @Param("versionCode") Long versionCode,
        @Param("message") String message);
}
