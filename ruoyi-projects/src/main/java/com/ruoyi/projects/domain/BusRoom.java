package com.ruoyi.projects.domain;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 教室管理对象 bus_room
 * 
 * @author ruoyi
 * @date 2026-04-16
 */
public class BusRoom extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** $column.columnComment */
    private Long roomId;

    /** $column.columnComment */
    @Excel(name = "${comment}", readConverterExp = "$column.readConverterExp()")
    private String roomName;

    /** $column.columnComment */
    @Excel(name = "${comment}", readConverterExp = "$column.readConverterExp()")
    private String roomCode;

    /** $column.columnComment */
    @Excel(name = "${comment}", readConverterExp = "$column.readConverterExp()")
    private String roomType;

    /** $column.columnComment */
    @Excel(name = "${comment}", readConverterExp = "$column.readConverterExp()")
    private String department;

    /** $column.columnComment */
    @Excel(name = "${comment}", readConverterExp = "$column.readConverterExp()")
    private Long capacity;

    /** 座位图类型：STANDARD 标准图，LARGE 大座位图 */
    @Excel(name = "座位图类型")
    private String seatLayoutType;

    /** 座位图名称 */
    @Excel(name = "座位图名称")
    private String seatLayoutName;

    /** 座位排数 */
    @Excel(name = "座位排数")
    private Long seatRows;

    /** 座位列数 */
    @Excel(name = "座位列数")
    private Long seatColumns;

    /** 列分组间隔，例如 3,6,9,12 */
    @Excel(name = "列分组间隔")
    private String seatGroupGapAfter;

    /** $column.columnComment */
    @Excel(name = "${comment}", readConverterExp = "$column.readConverterExp()")
    private String status;

    private Long deptId;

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

    public void setRoomCode(String roomCode) 
    {
        this.roomCode = roomCode;
    }

    public String getRoomCode() 
    {
        return roomCode;
    }

    public void setRoomType(String roomType) 
    {
        this.roomType = roomType;
    }

    public String getRoomType() 
    {
        return roomType;
    }

    public void setDepartment(String department) 
    {
        this.department = department;
    }

    public String getDepartment() 
    {
        return department;
    }

    public void setCapacity(Long capacity) 
    {
        this.capacity = capacity;
    }

    public Long getCapacity() 
    {
        return capacity;
    }

    public void setSeatLayoutType(String seatLayoutType)
    {
        this.seatLayoutType = seatLayoutType;
    }

    public String getSeatLayoutType()
    {
        return seatLayoutType;
    }

    public void setSeatLayoutName(String seatLayoutName)
    {
        this.seatLayoutName = seatLayoutName;
    }

    public String getSeatLayoutName()
    {
        return seatLayoutName;
    }

    public void setSeatRows(Long seatRows)
    {
        this.seatRows = seatRows;
    }

    public Long getSeatRows()
    {
        return seatRows;
    }

    public void setSeatColumns(Long seatColumns)
    {
        this.seatColumns = seatColumns;
    }

    public Long getSeatColumns()
    {
        return seatColumns;
    }

    public void setSeatGroupGapAfter(String seatGroupGapAfter)
    {
        this.seatGroupGapAfter = seatGroupGapAfter;
    }

    public String getSeatGroupGapAfter()
    {
        return seatGroupGapAfter;
    }

    public void setStatus(String status) 
    {
        this.status = status;
    }

    public String getStatus() 
    {
        return status;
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
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("roomId", getRoomId())
            .append("roomName", getRoomName())
            .append("roomCode", getRoomCode())
            .append("roomType", getRoomType())
            .append("department", getDepartment())
            .append("capacity", getCapacity())
            .append("seatLayoutType", getSeatLayoutType())
            .append("seatLayoutName", getSeatLayoutName())
            .append("seatRows", getSeatRows())
            .append("seatColumns", getSeatColumns())
            .append("seatGroupGapAfter", getSeatGroupGapAfter())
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
