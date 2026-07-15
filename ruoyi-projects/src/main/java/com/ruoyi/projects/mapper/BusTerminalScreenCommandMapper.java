package com.ruoyi.projects.mapper;

import com.ruoyi.projects.domain.BusTerminalScreenCommand;
import org.apache.ibatis.annotations.Param;

public interface BusTerminalScreenCommandMapper
{
    Long selectMaxCommandId();
    int insertCommand(BusTerminalScreenCommand command);
    int updateDispatchStatus(@Param("commandId") Long commandId, @Param("status") String status,
        @Param("message") String message);
    int updateExecutionResult(@Param("commandId") Long commandId, @Param("terminalId") Long terminalId,
        @Param("status") String status, @Param("resultCode") Integer resultCode, @Param("message") String message);
}
