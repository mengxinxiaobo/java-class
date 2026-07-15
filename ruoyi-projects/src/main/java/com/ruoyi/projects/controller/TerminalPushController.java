package com.ruoyi.projects.controller;

import com.ruoyi.common.core.domain.AjaxResult;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.websocket.TerminalWebSocketHandler;

@RestController
@RequestMapping("/terminal/device/api/android")
public class TerminalPushController {

    @Autowired
    private TerminalWebSocketHandler terminalWebSocketHandler;

    @Anonymous
    @GetMapping("/ping")
    public AjaxResult ping()
    {
        Map<String, Object> result = new HashMap<>();
        result.put("msg", "后端WebSocket服务可用");
        result.put("onlineCount", terminalWebSocketHandler.onlineCount());
        return AjaxResult.success(result);
    }

    @Anonymous
    @PostMapping("/push")
    public AjaxResult pushDataToScreen(@RequestBody Map<String, Object> body)
    {
        String macAddress = body.get("macAddress") == null ? null : String.valueOf(body.get("macAddress"));

        Map<String, Object> payload = new HashMap<>();
        if (body.containsKey("cmd") || body.containsKey("data"))
        {
            payload.putAll(body);
            payload.remove("macAddress");
            payload.putIfAbsent("time", System.currentTimeMillis());
        }
        else
        {
            payload.put("type", body.getOrDefault("type", "terminal_update"));
            payload.put("title", body.getOrDefault("title", "后端推送"));
            payload.put("content", body.getOrDefault("content", "这是一条实时消息"));
            payload.put("time", System.currentTimeMillis());
        }

        String jsonMessage = JSONObject.toJSONString(payload);

        if (StringUtils.isNotEmpty(macAddress))
        {
            boolean success = terminalWebSocketHandler.sendToTerminal(macAddress, jsonMessage);
            if (!success)
            {
                return AjaxResult.error("推送失败，设备未在线或连接未注册");
            }
            return AjaxResult.success("推送成功");
        }

        int count = terminalWebSocketHandler.broadcast(jsonMessage);
        if (count <= 0)
        {
            return AjaxResult.error("推送失败，暂无在线设备");
        }
        return AjaxResult.success("推送成功，已推送设备数：" + count);
    }
}
