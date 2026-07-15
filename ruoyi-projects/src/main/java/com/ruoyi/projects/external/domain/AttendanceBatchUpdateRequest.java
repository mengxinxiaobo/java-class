package com.ruoyi.projects.external.domain;

import java.util.List;

/** 签到管理页批量修改请求：同一课程、班级、教室内的多个学员统一修改为同一状态。 */
public class AttendanceBatchUpdateRequest
{
    private Long courseId;
    private Long classId;
    private Long classroomId;
    private List<Long> studentIds;
    private String status;
    private String signTime;
    private String remark;

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }
    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }
    public Long getClassroomId() { return classroomId; }
    public void setClassroomId(Long classroomId) { this.classroomId = classroomId; }
    public List<Long> getStudentIds() { return studentIds; }
    public void setStudentIds(List<Long> studentIds) { this.studentIds = studentIds; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getSignTime() { return signTime; }
    public void setSignTime(String signTime) { this.signTime = signTime; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
