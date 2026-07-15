package com.ruoyi.projects.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import java.util.Date;

/**
 * Execution record for a terminal APK update command.
 */
public class BusAppUpdateTask extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long taskId;
    private Long terminalId;
    private String terminalName;
    private Long versionId;
    private Long fromVersionCode;
    private Long targetVersionCode;
    private String targetVersionName;
    private String taskStatus;
    private Integer downloadProgress;
    private String resultMessage;
    private Date commandTime;
    private Date finishTime;

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public Long getTerminalId() { return terminalId; }
    public void setTerminalId(Long terminalId) { this.terminalId = terminalId; }
    public String getTerminalName() { return terminalName; }
    public void setTerminalName(String terminalName) { this.terminalName = terminalName; }
    public Long getVersionId() { return versionId; }
    public void setVersionId(Long versionId) { this.versionId = versionId; }
    public Long getFromVersionCode() { return fromVersionCode; }
    public void setFromVersionCode(Long fromVersionCode) { this.fromVersionCode = fromVersionCode; }
    public Long getTargetVersionCode() { return targetVersionCode; }
    public void setTargetVersionCode(Long targetVersionCode) { this.targetVersionCode = targetVersionCode; }
    public String getTargetVersionName() { return targetVersionName; }
    public void setTargetVersionName(String targetVersionName) { this.targetVersionName = targetVersionName; }
    public String getTaskStatus() { return taskStatus; }
    public void setTaskStatus(String taskStatus) { this.taskStatus = taskStatus; }
    public Integer getDownloadProgress() { return downloadProgress; }
    public void setDownloadProgress(Integer downloadProgress) { this.downloadProgress = downloadProgress; }
    public String getResultMessage() { return resultMessage; }
    public void setResultMessage(String resultMessage) { this.resultMessage = resultMessage; }
    public Date getCommandTime() { return commandTime; }
    public void setCommandTime(Date commandTime) { this.commandTime = commandTime; }
    public Date getFinishTime() { return finishTime; }
    public void setFinishTime(Date finishTime) { this.finishTime = finishTime; }
}

