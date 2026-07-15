package com.ruoyi.projects.domain;

import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

public class BusTeacher extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long teacherId;
    private Long externalTeacherId;

    @Excel(name = "教师姓名")
    private String teacherName;

    @Excel(name = "职称")
    private String title;

    @Excel(name = "联系电话")
    private String phone;

    private Long deptId;

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public Long getExternalTeacherId() { return externalTeacherId; }
    public void setExternalTeacherId(Long externalTeacherId) { this.externalTeacherId = externalTeacherId; }

    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }
}
