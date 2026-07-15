package com.ruoyi.projects.websocket;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
/**
 * 安卓终端 WebSocket 接入配置。
 *
 * 终端统一连接 /websocket/terminal，后续课程推送、媒体推送、
 * 签到回写、屏幕状态回传等都基于该长连接完成。
 */
public class TerminalWebSocketConfig implements WebSocketConfigurer
{
    @Autowired
    private TerminalWebSocketHandler terminalWebSocketHandler;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry)
    {
        // 这里是终端唯一的长连接入口。
        registry.addHandler(terminalWebSocketHandler, "/websocket/terminal")
                .setAllowedOrigins("*");
    }
}
