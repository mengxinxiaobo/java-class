package com.ruoyi.projects.mapper;

import com.ruoyi.projects.domain.BusTerminalDisplayState;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

public interface BusTerminalDisplayStateMapper
{
    BusTerminalDisplayState selectByTerminalId(Long terminalId);
    List<BusTerminalDisplayState> selectStateList(BusTerminalDisplayState state);
    int insertState(BusTerminalDisplayState state);
    int updateState(BusTerminalDisplayState state);
    Long selectNextVersion(Long terminalId);
    List<Map<String, Object>> selectPayloadItems(@Param("playlistId") Long playlistId);
}
