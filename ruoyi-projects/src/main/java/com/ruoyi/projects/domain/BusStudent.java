package com.ruoyi.projects.domain;

import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

public class BusStudent extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long studentId;

    @Excel(name = "学员姓名")
    private String studentName;

    @Excel(name = "班级ID")
    private Long classId;

    @Excel(name = "联系电话")
    private String phone;

    @Excel(name = "学员卡号")
    private String cardNumber;

    private String faceFeature;

    @Excel(name = "固定排号")
    private Integer seatRow;

    @Excel(name = "固定列号")
    private Integer seatCol;

    @Excel(name = "座位号")
    private String seatNumber;

    @Excel(name = "小组ID")
    private Long groupId;

    @Excel(name = "小组编码")
    private String groupCode;

    @Excel(name = "小组名称")
    private String groupName;

    private Long deptId;

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getCardNumber() { return cardNumber; }
    public void setCardNumber(String cardNumber) { this.cardNumber = cardNumber; }

    public String getFaceFeature() { return faceFeature; }
    public void setFaceFeature(String faceFeature) { this.faceFeature = faceFeature; }

    public Integer getSeatRow() { return seatRow; }
    public void setSeatRow(Integer seatRow) { this.seatRow = seatRow; }

    public Integer getSeatCol() { return seatCol; }
    public void setSeatCol(Integer seatCol) { this.seatCol = seatCol; }

    public String getSeatNumber() { return seatNumber; }
    public void setSeatNumber(String seatNumber) { this.seatNumber = seatNumber; }

    public Long getGroupId() { return groupId; }
    public void setGroupId(Long groupId) { this.groupId = groupId; }

    public String getGroupCode() { return groupCode; }
    public void setGroupCode(String groupCode) { this.groupCode = groupCode; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }
}
