package com.ruoyi.projects.domain;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * Course management object: bus_course.
 */
public class BusCourse extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long courseId;

    @Excel(name = "Course")
    private String courseName;

    private Long teacherId;

    @Excel(name = "Teacher")
    private String teacherName;

    private Long classId;

    @Excel(name = "Batch")
    private String className;

    private Long roomId;

    @Excel(name = "Room")
    private String roomName;

    @Excel(name = "Teach Mode")
    private String teachMode;

    private String groupRoomConfig;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "Start Time", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date startTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "End Time", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;

    /** Query-only course date, format: yyyy-MM-dd. */
    private String courseDate;

    private Date courseDateStart;

    private Date courseDateEnd;

    @Excel(name = "Status", readConverterExp = "0=Disabled,1=Enabled")
    private String status;

    private Long deptId;

    /** Used when manually binding students. Empty means bind all students of classId. */
    private List<Long> studentIds;

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }

    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }

    public String getTeachMode() { return teachMode; }
    public void setTeachMode(String teachMode) { this.teachMode = teachMode; }

    public String getGroupRoomConfig() { return groupRoomConfig; }
    public void setGroupRoomConfig(String groupRoomConfig) { this.groupRoomConfig = groupRoomConfig; }

    public Date getStartTime() { return startTime; }
    public void setStartTime(Date startTime) { this.startTime = startTime; }

    public Date getEndTime() { return endTime; }
    public void setEndTime(Date endTime) { this.endTime = endTime; }

    public String getCourseDate() { return courseDate; }
    public void setCourseDate(String courseDate)
    {
        this.courseDate = courseDate;
        this.courseDateStart = null;
        this.courseDateEnd = null;
        if (courseDate == null || courseDate.trim().isEmpty())
        {
            return;
        }
        try
        {
            Date start = new SimpleDateFormat("yyyy-MM-dd").parse(courseDate.trim());
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(start);
            calendar.add(Calendar.DATE, 1);
            this.courseDateStart = start;
            this.courseDateEnd = calendar.getTime();
        }
        catch (ParseException ignored)
        {
            this.courseDateStart = null;
            this.courseDateEnd = null;
        }
    }

    public Date getCourseDateStart() { return courseDateStart; }
    public Date getCourseDateEnd() { return courseDateEnd; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public List<Long> getStudentIds() { return studentIds; }
    public void setStudentIds(List<Long> studentIds) { this.studentIds = studentIds; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("courseId", getCourseId())
            .append("courseName", getCourseName())
            .append("teacherId", getTeacherId())
            .append("teacherName", getTeacherName())
            .append("classId", getClassId())
            .append("className", getClassName())
            .append("roomId", getRoomId())
            .append("roomName", getRoomName())
            .append("teachMode", getTeachMode())
            .append("groupRoomConfig", getGroupRoomConfig())
            .append("startTime", getStartTime())
            .append("endTime", getEndTime())
            .append("courseDate", getCourseDate())
            .append("status", getStatus())
            .append("deptId", getDeptId())
            .append("remark", getRemark())
            .toString();
    }
}
