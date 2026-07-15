package com.ruoyi.projects.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import java.util.Date;

/**
 * Backlight control command executed by an Android terminal.
 */
public class BusTerminalScreenCommand extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long commandId;
    private Long terminalId;
    private Integer screenId;
    private Boolean targetEnabled;
    private String commandStatus;
    private Integer resultCode;
    private String resultMessage;
    private Date commandTime;
    private Date finishTime;

    public Long getCommandId() { return commandId; }
    public void setCommandId(Long commandId) { this.commandId = commandId; }
    public Long getTerminalId() { return terminalId; }
    public void setTerminalId(Long terminalId) { this.terminalId = terminalId; }
    public Integer getScreenId() { return screenId; }
    public void setScreenId(Integer screenId) { this.screenId = screenId; }
    public Boolean getTargetEnabled() { return targetEnabled; }
    public void setTargetEnabled(Boolean targetEnabled) { this.targetEnabled = targetEnabled; }
    public String getCommandStatus() { return commandStatus; }
    public void setCommandStatus(String commandStatus) { this.commandStatus = commandStatus; }
    public Integer getResultCode() { return resultCode; }
    public void setResultCode(Integer resultCode) { this.resultCode = resultCode; }
    public String getResultMessage() { return resultMessage; }
    public void setResultMessage(String resultMessage) { this.resultMessage = resultMessage; }
    public Date getCommandTime() { return commandTime; }
    public void setCommandTime(Date commandTime) { this.commandTime = commandTime; }
    public Date getFinishTime() { return finishTime; }
    public void setFinishTime(Date finishTime) { this.finishTime = finishTime; }
}
