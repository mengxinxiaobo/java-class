package com.ruoyi.projects.domain;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;
import java.util.Date;

/**
 * Terminal device object: bus_terminal.
 */
public class BusTerminal extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long terminalId;

    /** Used when updating the primary key. */
    private Long oldTerminalId;

    @Excel(name = "MAC Address")
    private String macAddress;

    @Excel(name = "IP Address")
    private String ipAddress;

    @Excel(name = "Device Name")
    private String deviceName;

    private Long roomId;

    @Excel(name = "Room Name")
    private String roomName;

    private Long deptId;

    @Excel(name = "归属地")
    private String deptName;

    @Excel(name = "状态", readConverterExp = "0=已连接,1=未连接")
    private String status;

    @Excel(name = "App Version Code")
    private Long currentAppVersionCode;

    @Excel(name = "App Version")
    private String currentAppVersionName;

    private Date appVersionReportTime;

    private Boolean screenBacklightEnabled;

    private Date screenReportTime;

    private Integer screenResultCode;

    private String screenResultMessage;

    public void setTerminalId(Long terminalId)
    {
        this.terminalId = terminalId;
    }

    public Long getTerminalId()
    {
        return terminalId;
    }

    public void setOldTerminalId(Long oldTerminalId)
    {
        this.oldTerminalId = oldTerminalId;
    }

    public Long getOldTerminalId()
    {
        return oldTerminalId;
    }

    public void setMacAddress(String macAddress)
    {
        this.macAddress = macAddress;
    }

    public String getMacAddress()
    {
        return macAddress;
    }

    public void setIpAddress(String ipAddress)
    {
        this.ipAddress = ipAddress;
    }

    public String getIpAddress()
    {
        return ipAddress;
    }

    public void setDeviceName(String deviceName)
    {
        this.deviceName = deviceName;
    }

    public String getDeviceName()
    {
        return deviceName;
    }

    public void setRoomId(Long roomId)
    {
        this.roomId = roomId;
    }

    public Long getRoomId()
    {
        return roomId;
    }

    public void setRoomName(String roomName)
    {
        this.roomName = roomName;
    }

    public String getRoomName()
    {
        return roomName;
    }

    public Long getDeptId()
    {
        return deptId;
    }

    public void setDeptId(Long deptId)
    {
        this.deptId = deptId;
    }

    public String getDeptName()
    {
        return deptName;
    }

    public void setDeptName(String deptName)
    {
        this.deptName = deptName;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getStatus()
    {
        return status;
    }

    public Long getCurrentAppVersionCode()
    {
        return currentAppVersionCode;
    }

    public void setCurrentAppVersionCode(Long currentAppVersionCode)
    {
        this.currentAppVersionCode = currentAppVersionCode;
    }

    public String getCurrentAppVersionName()
    {
        return currentAppVersionName;
    }

    public void setCurrentAppVersionName(String currentAppVersionName)
    {
        this.currentAppVersionName = currentAppVersionName;
    }

    public Date getAppVersionReportTime()
    {
        return appVersionReportTime;
    }

    public void setAppVersionReportTime(Date appVersionReportTime)
    {
        this.appVersionReportTime = appVersionReportTime;
    }

    public Boolean getScreenBacklightEnabled()
    {
        return screenBacklightEnabled;
    }

    public void setScreenBacklightEnabled(Boolean screenBacklightEnabled)
    {
        this.screenBacklightEnabled = screenBacklightEnabled;
    }

    public Date getScreenReportTime()
    {
        return screenReportTime;
    }

    public void setScreenReportTime(Date screenReportTime)
    {
        this.screenReportTime = screenReportTime;
    }

    public Integer getScreenResultCode()
    {
        return screenResultCode;
    }

    public void setScreenResultCode(Integer screenResultCode)
    {
        this.screenResultCode = screenResultCode;
    }

    public String getScreenResultMessage()
    {
        return screenResultMessage;
    }

    public void setScreenResultMessage(String screenResultMessage)
    {
        this.screenResultMessage = screenResultMessage;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("terminalId", getTerminalId())
            .append("oldTerminalId", getOldTerminalId())
            .append("macAddress", getMacAddress())
            .append("ipAddress", getIpAddress())
            .append("deviceName", getDeviceName())
            .append("roomId", getRoomId())
            .append("roomName", getRoomName())
            .append("deptId", getDeptId())
            .append("deptName", getDeptName())
            .append("status", getStatus())
            .append("currentAppVersionCode", getCurrentAppVersionCode())
            .append("currentAppVersionName", getCurrentAppVersionName())
            .append("appVersionReportTime", getAppVersionReportTime())
            .append("screenBacklightEnabled", getScreenBacklightEnabled())
            .append("screenReportTime", getScreenReportTime())
            .append("screenResultCode", getScreenResultCode())
            .append("screenResultMessage", getScreenResultMessage())
            .append("createTime", getCreateTime())
            .append("remark", getRemark())
            .toString();
    }
}
