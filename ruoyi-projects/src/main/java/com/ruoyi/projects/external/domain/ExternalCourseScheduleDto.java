package com.ruoyi.projects.external.domain;

public class ExternalCourseScheduleDto
{
    /** 明细行 ID；同一课程多教师时可能多行。 */
    private Long id;
    private Long classId;
    private Long courseId;
    private Long teacherId;
    private Long classroomId;
    /** 对方接口当前字段拼写为 couresName，先按原样接收。 */
    private String couresName;
    private String courseIntro;
    /** 课时，单位按分钟处理。 */
    private Long classHour;
    private Long isPublic;
    private String courseTime;
    private String teacherName;
    private String className;
    /** 分组课字段：普通课为空。 */
    private Long groupId;
    private String groupName;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public Long getClassroomId() { return classroomId; }
    public void setClassroomId(Long classroomId) { this.classroomId = classroomId; }

    public String getCouresName() { return couresName; }
    public void setCouresName(String couresName) { this.couresName = couresName; }

    public String getCourseIntro() { return courseIntro; }
    public void setCourseIntro(String courseIntro) { this.courseIntro = courseIntro; }

    public Long getClassHour() { return classHour; }
    public void setClassHour(Long classHour) { this.classHour = classHour; }

    public Long getIsPublic() { return isPublic; }
    public void setIsPublic(Long isPublic) { this.isPublic = isPublic; }

    public String getCourseTime() { return courseTime; }
    public void setCourseTime(String courseTime) { this.courseTime = courseTime; }

    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public Long getGroupId() { return groupId; }
    public void setGroupId(Long groupId) { this.groupId = groupId; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
