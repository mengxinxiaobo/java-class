package com.ruoyi.projects.external.service;

import com.ruoyi.projects.domain.BusTerminal;

/**
 * 外部接口数据 -> 终端 UPDATE_COURSES payload 组装服务。
 */
public interface ExternalTerminalPushDataService
{
    /**
     * 是否启用新外部接口推送链路。
     */
    boolean isEnabled();

    /**
     * 根据终端记录构建安卓现有 UPDATE_COURSES JSON。
     */
    String buildTodayPayload(BusTerminal terminal);
}
