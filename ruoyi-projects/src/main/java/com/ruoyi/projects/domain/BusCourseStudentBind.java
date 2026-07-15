package com.ruoyi.projects.domain;

import java.util.List;

/**
 * Course-student binding request.
 */
public class BusCourseStudentBind
{
    private Long courseId;
    private Long classId;
    private List<Long> studentIds;
    private Boolean explicitStudentIds;

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }

    public List<Long> getStudentIds() { return studentIds; }
    public void setStudentIds(List<Long> studentIds) { this.studentIds = studentIds; }

    public Boolean getExplicitStudentIds() { return explicitStudentIds; }
    public void setExplicitStudentIds(Boolean explicitStudentIds) { this.explicitStudentIds = explicitStudentIds; }
}
