package com.ruoyi.projects.service;

import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.projects.domain.BusTerminalDisplayState;
import com.ruoyi.projects.domain.TerminalDisplayControlRequest;
import java.util.List;
import java.util.Map;

public interface IBusTerminalDisplayService
{
    List<BusTerminalDisplayState> selectStateList(BusTerminalDisplayState state);
    BusTerminalDisplayState selectByTerminalId(Long terminalId);
    AjaxResult switchDisplayMode(TerminalDisplayControlRequest request);
    Map<String, Object> buildDisplayModeData(Long terminalId);
    String buildDisplayModePayload(Long terminalId);
}
