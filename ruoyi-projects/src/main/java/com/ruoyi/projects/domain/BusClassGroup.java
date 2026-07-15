package com.ruoyi.projects.domain;

import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

public class BusClassGroup extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long groupId;

    @Excel(name = "班级ID")
    private Long classId;

    @Excel(name = "小组编码")
    private String groupCode;

    @Excel(name = "小组名称")
    private String groupName;

    @Excel(name = "排序")
    private Integer sortNo;

    private Long deptId;

    private Integer studentCount;

    public Long getGroupId() { return groupId; }
    public void setGroupId(Long groupId) { this.groupId = groupId; }

    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }

    public String getGroupCode() { return groupCode; }
    public void setGroupCode(String groupCode) { this.groupCode = groupCode; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public Integer getStudentCount() { return studentCount; }
    public void setStudentCount(Integer studentCount) { this.studentCount = studentCount; }
}
