package com.ruoyi.projects.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.projects.domain.BusTerminal;
import com.ruoyi.projects.domain.BusTerminalScreenCommand;
import com.ruoyi.projects.domain.TerminalScreenControlRequest;
import com.ruoyi.projects.mapper.BusTerminalScreenCommandMapper;
import com.ruoyi.projects.service.IBusTerminalScreenService;
import com.ruoyi.projects.service.IBusTerminalService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import com.ruoyi.projects.websocket.TerminalWebSocketHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class BusTerminalScreenServiceImpl implements IBusTerminalScreenService
{
    private static final int MAIN_SCREEN_ID = 0;

    @Autowired
    private BusTerminalScreenCommandMapper commandMapper;

    @Autowired
    private IBusTerminalService terminalService;

    @Autowired
    private TerminalWebSocketHandler webSocketHandler;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Override
    public synchronized AjaxResult sendBacklightCommand(TerminalScreenControlRequest request)
    {
        if (request == null || request.getTerminalIds() == null || request.getTerminalIds().isEmpty())
        {
            return AjaxResult.error("请选择至少一台目标终端");
        }
        if (request.getEnabled() == null)
        {
            return AjaxResult.error("请选择亮屏或熄屏操作");
        }
        int screenId = request.getScreenId() == null ? MAIN_SCREEN_ID : request.getScreenId();
        if (screenId != MAIN_SCREEN_ID)
        {
            return AjaxResult.error("当前仅支持控制主屏背光");
        }

        LinkedHashSet<Long> terminalIds = new LinkedHashSet<>(request.getTerminalIds());
        Long nextCommandId = commandMapper.selectMaxCommandId();
        long commandId = nextCommandId == null ? 1L : nextCommandId + 1L;
        int pushedCount = 0;
        int failedCount = 0;
        List<Map<String, Object>> results = new ArrayList<>();
        String actionName = request.getEnabled() ? "亮屏" : "熄屏";

        for (Long terminalId : terminalIds)
        {
            Map<String, Object> item = new HashMap<>();
            item.put("terminalId", terminalId);
            BusTerminal terminal = terminalId == null ? null : terminalService.selectBusTerminalByTerminalId(terminalId);
            if (terminal == null)
            {
                item.put("success", false);
                item.put("message", "目标终端不存在");
                results.add(item);
                failedCount++;
                continue;
            }
            dataScopeService.checkDeptInScope(terminal.getDeptId());

            BusTerminalScreenCommand command = new BusTerminalScreenCommand();
            command.setCommandId(commandId++);
            command.setTerminalId(terminalId);
            command.setScreenId(screenId);
            command.setTargetEnabled(request.getEnabled());
            command.setCommandStatus("CREATED");
            command.setCommandTime(DateUtils.getNowDate());
            command.setCreateBy(SecurityUtils.getUsername());
            command.setCreateTime(DateUtils.getNowDate());
            commandMapper.insertCommand(command);

            Map<String, Object> data = new HashMap<>();
            data.put("commandId", command.getCommandId());
            data.put("screenId", screenId);
            data.put("enabled", request.getEnabled());
            Map<String, Object> payload = new HashMap<>();
            payload.put("cmd", "SCREEN_BACKLIGHT");
            payload.put("data", data);

            boolean pushed = webSocketHandler.sendToTerminalByTerminalId(terminalId, JSONObject.toJSONString(payload));
            String status = pushed ? "PUSHED" : "OFFLINE";
            String message = pushed ? actionName + "命令已下发" : "终端离线，" + actionName + "命令未下发";
            commandMapper.updateDispatchStatus(command.getCommandId(), status, message);
            item.put("success", pushed);
            item.put("message", message);
            results.add(item);
            if (pushed)
            {
                pushedCount++;
            }
            else
            {
                failedCount++;
            }
        }

        AjaxResult result = AjaxResult.success(actionName + "命令下发完成，成功 " + pushedCount + " 台，未下发 " + failedCount + " 台");
        result.put("pushedCount", pushedCount);
        result.put("failedCount", failedCount);
        result.put("results", results);
        return result;
    }
}
