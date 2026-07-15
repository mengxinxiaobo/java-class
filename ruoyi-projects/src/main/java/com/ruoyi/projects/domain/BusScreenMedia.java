package com.ruoyi.projects.domain;

import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * Screen media resource object: bus_screen_media.
 */
public class BusScreenMedia extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long mediaId;

    @Excel(name = "Media Type")
    private String mediaType;

    @Excel(name = "Title")
    private String mediaTitle;

    @Excel(name = "Image URL")
    private String mediaUrl;

    @Excel(name = "Target Type", readConverterExp = "1=All,2=Terminal")
    private String targetType;

    @Excel(name = "Target Terminal ID")
    private Long targetTerminalId;

    @Excel(name = "Sort No")
    private Integer sortNo;

    @Excel(name = "Status", readConverterExp = "0=Enabled,1=Disabled")
    private String status;

    private Long deptId;

    public Long getMediaId()
    {
        return mediaId;
    }

    public void setMediaId(Long mediaId)
    {
        this.mediaId = mediaId;
    }

    public String getMediaType()
    {
        return mediaType;
    }

    public void setMediaType(String mediaType)
    {
        this.mediaType = mediaType;
    }

    public String getMediaTitle()
    {
        return mediaTitle;
    }

    public void setMediaTitle(String mediaTitle)
    {
        this.mediaTitle = mediaTitle;
    }

    public String getMediaUrl()
    {
        return mediaUrl;
    }

    public void setMediaUrl(String mediaUrl)
    {
        this.mediaUrl = mediaUrl;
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

    public Integer getSortNo()
    {
        return sortNo;
    }

    public void setSortNo(Integer sortNo)
    {
        this.sortNo = sortNo;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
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
            .append("mediaId", getMediaId())
            .append("mediaType", getMediaType())
            .append("mediaTitle", getMediaTitle())
            .append("mediaUrl", getMediaUrl())
            .append("targetType", getTargetType())
            .append("targetTerminalId", getTargetTerminalId())
            .append("sortNo", getSortNo())
            .append("status", getStatus())
            .append("deptId", getDeptId())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
