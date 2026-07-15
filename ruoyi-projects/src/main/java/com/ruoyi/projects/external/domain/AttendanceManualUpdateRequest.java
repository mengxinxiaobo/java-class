package com.ruoyi.projects.external.domain;

/**
 * 签到管理页面提交的人工修改请求。
 *
 * <p>课程、班级、教室均使用对方系统的 ID；本系统只保存签到结果。</p>
 */
public class AttendanceManualUpdateRequest
{
    /** 外部课程 ID。 */
    private Long courseId;

    /** 外部班级 ID。 */
    private Long classId;

    /** 外部教室 ID。 */
    private Long classroomId;

    /** 外部学员 ID。 */
    private Long studentId;

    /** 0 未签到，1 已签到，2 迟到，3 请假，4 手工补签。 */
    private String status;

    /** 管理员指定的签到时间，格式 yyyy-MM-dd HH:mm:ss。 */
    private String signTime;

    /** 管理员填写的备注。 */
    private String remark;

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }
    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }
    public Long getClassroomId() { return classroomId; }
    public void setClassroomId(Long classroomId) { this.classroomId = classroomId; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getSignTime() { return signTime; }
    public void setSignTime(String signTime) { this.signTime = signTime; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
