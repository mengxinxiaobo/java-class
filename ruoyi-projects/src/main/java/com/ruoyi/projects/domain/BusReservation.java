package com.ruoyi.projects.domain;

import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 预约信息对象 bus_reservation
 */
public class BusReservation extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 预约ID */
    private Long reservationId;

    /** 预约标题 */
    @Excel(name = "预约标题")
    private String reserveTitle;

    /** 预约内容 */
    @Excel(name = "预约内容")
    private String reserveContent;

    /** 预约开始时间 */
    @Excel(name = "预约开始时间")
    private String reserveStartTime;

    /** 预约结束时间 */
    @Excel(name = "预约结束时间")
    private String reserveEndTime;

    /** 预约人 */
    @Excel(name = "预约人")
    private String applicant;

    /** 推送范围（1全局 2指定设备） */
    @Excel(name = "推送范围", readConverterExp = "1=全局,2=指定设备")
    private String targetType;

    /** 指定设备ID */
    @Excel(name = "指定设备ID")
    private Long targetTerminalId;

    /** 状态（0正常 1停用） */
    @Excel(name = "状态", readConverterExp = "0=正常,1=停用")
    private String status;

    /** 是否已推送（0未推送 1已推送） */
    @Excel(name = "已推送", readConverterExp = "0=否,1=是")
    private String isPushed;

    /** 最近推送结果 */
    private String lastPushResult;

    private Long deptId;

    public Long getReservationId()
    {
        return reservationId;
    }

    public void setReservationId(Long reservationId)
    {
        this.reservationId = reservationId;
    }

    public String getReserveTitle()
    {
        return reserveTitle;
    }

    public void setReserveTitle(String reserveTitle)
    {
        this.reserveTitle = reserveTitle;
    }

    public String getReserveContent()
    {
        return reserveContent;
    }

    public void setReserveContent(String reserveContent)
    {
        this.reserveContent = reserveContent;
    }

    public String getReserveStartTime()
    {
        return reserveStartTime;
    }

    public void setReserveStartTime(String reserveStartTime)
    {
        this.reserveStartTime = reserveStartTime;
    }

    public String getReserveEndTime()
    {
        return reserveEndTime;
    }

    public void setReserveEndTime(String reserveEndTime)
    {
        this.reserveEndTime = reserveEndTime;
    }

    public String getApplicant()
    {
        return applicant;
    }

    public void setApplicant(String applicant)
    {
        this.applicant = applicant;
    }

    public String getTargetType()
    {
        return targetType;
    }

    public void setTargetType(String targetType)
    {
        this.targetType = targetType;
    }

    public Long getTargetTerminalId()
    {
        return targetTerminalId;
    }

    public void setTargetTerminalId(Long targetTerminalId)
    {
        this.targetTerminalId = targetTerminalId;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getIsPushed()
    {
        return isPushed;
    }

    public void setIsPushed(String isPushed)
    {
        this.isPushed = isPushed;
    }

    public String getLastPushResult()
    {
        return lastPushResult;
    }

    public void setLastPushResult(String lastPushResult)
    {
        this.lastPushResult = lastPushResult;
    }

    public Long getDeptId()
    {
        return deptId;
    }

    public void setDeptId(Long deptId)
    {
        this.deptId = deptId;
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("reservationId", getReservationId())
            .append("reserveTitle", getReserveTitle())
            .append("reserveContent", getReserveContent())
            .append("reserveStartTime", getReserveStartTime())
            .append("reserveEndTime", getReserveEndTime())
            .append("applicant", getApplicant())
            .append("targetType", getTargetType())
            .append("targetTerminalId", getTargetTerminalId())
            .append("status", getStatus())
            .append("isPushed", getIsPushed())
            .append("lastPushResult", getLastPushResult())
            .append("deptId", getDeptId())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
