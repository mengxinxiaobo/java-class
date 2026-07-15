package com.ruoyi.projects.domain;

public class BusCourseGroupRoom
{
    private Long courseGroupRoomId;
    private Long courseId;
    private Long groupId;
    private String groupCode;
    private String groupName;
    private Long roomId;
    private String roomName;
    private Long teacherId;
    private String teacherName;

    public Long getCourseGroupRoomId() { return courseGroupRoomId; }
    public void setCourseGroupRoomId(Long courseGroupRoomId) { this.courseGroupRoomId = courseGroupRoomId; }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public Long getGroupId() { return groupId; }
    public void setGroupId(Long groupId) { this.groupId = groupId; }

    public String getGroupCode() { return groupCode; }
    public void setGroupCode(String groupCode) { this.groupCode = groupCode; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
}
