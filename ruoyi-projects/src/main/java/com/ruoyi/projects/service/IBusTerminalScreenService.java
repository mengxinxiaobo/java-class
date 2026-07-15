package com.ruoyi.projects.service;

import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.projects.domain.TerminalScreenControlRequest;

public interface IBusTerminalScreenService
{
    AjaxResult sendBacklightCommand(TerminalScreenControlRequest request);
}
