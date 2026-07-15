package com.ruoyi.projects.domain;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 当前课程对象 v_current_course
 * 
 * @author ruoyi
 * @date 2026-04-16
 */
public class VCurrentCourse extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 终端ID */
    @Excel(name = "终端ID")
    private Long terminalId;

    /** 终端名称 */
    @Excel(name = "终端名称")
    private String deviceName;

    /** 教室ID */
    @Excel(name = "教室ID")
    private Long roomId;

    /** 教室名称 */
    @Excel(name = "教室名称")
    private String roomName;

    /** 课程ID */
    @Excel(name = "课程ID")
    private Long courseId;

    /** 课程名称 */
    @Excel(name = "课程名称")
    private String courseName;

    @Excel(name = "Class name")
    private String className;

    /** 开始时间 */
    @Excel(name = "开始时间")
    private String startTime;

    /** 结束时间 */
    @Excel(name = "结束时间")
    private String endTime;

    /** 讲师 */
    @Excel(name = "讲师")
    private String teacherName;

    private Long teacherId;

    private String groupCode;

    private String groupName;

    /** 课程状态 */
    @Excel(name = "课程状态", readConverterExp = "0=停用,1=启用")
    private String courseStatus;

    private Long deptId;

    public void setTerminalId(Long terminalId) 
    {
        this.terminalId = terminalId;
    }

    public Long getTerminalId() 
    {
        return terminalId;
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

    public void setCourseId(Long courseId) 
    {
        this.courseId = courseId;
    }

    public Long getCourseId() 
    {
        return courseId;
    }

    public void setCourseName(String courseName) 
    {
        this.courseName = courseName;
    }

    public String getCourseName() 
    {
        return courseName;
    }

    public void setClassName(String className)
    {
        this.className = className;
    }

    public String getClassName()
    {
        return className;
    }

    public void setStartTime(String startTime) 
    {
        this.startTime = startTime;
    }

    public String getStartTime() 
    {
        return startTime;
    }

    public void setEndTime(String endTime) 
    {
        this.endTime = endTime;
    }

    public String getEndTime() 
    {
        return endTime;
    }

    public void setTeacherName(String teacherName) 
    {
        this.teacherName = teacherName;
    }

    public String getTeacherName() 
    {
        return teacherName;
    }

    public Long getTeacherId()
    {
        return teacherId;
    }

    public void setTeacherId(Long teacherId)
    {
        this.teacherId = teacherId;
    }

    public String getGroupCode()
    {
        return groupCode;
    }

    public void setGroupCode(String groupCode)
    {
        this.groupCode = groupCode;
    }

    public String getGroupName()
    {
        return groupName;
    }

    public void setGroupName(String groupName)
    {
        this.groupName = groupName;
    }

    public void setCourseStatus(String courseStatus) 
    {
        this.courseStatus = courseStatus;
    }

    public String getCourseStatus() 
    {
        return courseStatus;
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
            .append("terminalId", getTerminalId())
            .append("deviceName", getDeviceName())
            .append("roomId", getRoomId())
            .append("roomName", getRoomName())
            .append("courseId", getCourseId())
            .append("courseName", getCourseName())
            .append("className", getClassName())
            .append("startTime", getStartTime())
            .append("endTime", getEndTime())
            .append("teacherName", getTeacherName())
            .append("teacherId", getTeacherId())
            .append("groupCode", getGroupCode())
            .append("groupName", getGroupName())
            .append("courseStatus", getCourseStatus())
            .append("deptId", getDeptId())
            .toString();
    }
}
