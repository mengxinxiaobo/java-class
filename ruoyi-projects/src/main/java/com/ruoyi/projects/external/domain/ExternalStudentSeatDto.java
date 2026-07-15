package com.ruoyi.projects.external.domain;

public class ExternalStudentSeatDto
{
    private Long rowIndex;
    private Long colIndex;
    private String seat;
    /** 1 表示过道/取消/不可用位置。 */
    private Integer canceled;
    private Long zoneId;
    private Long stuId;
    private String studentName;
    private String seatNumber;
    private String deptDetail;
    private String job;
    private Long classId;

    public Long getRowIndex() { return rowIndex; }
    public void setRowIndex(Long rowIndex) { this.rowIndex = rowIndex; }

    public Long getColIndex() { return colIndex; }
    public void setColIndex(Long colIndex) { this.colIndex = colIndex; }

    public String getSeat() { return seat; }
    public void setSeat(String seat) { this.seat = seat; }

    public Integer getCanceled() { return canceled; }
    public void setCanceled(Integer canceled) { this.canceled = canceled; }

    public Long getZoneId() { return zoneId; }
    public void setZoneId(Long zoneId) { this.zoneId = zoneId; }

    public Long getStuId() { return stuId; }
    public void setStuId(Long stuId) { this.stuId = stuId; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public String getSeatNumber() { return seatNumber; }
    public void setSeatNumber(String seatNumber) { this.seatNumber = seatNumber; }

    public String getDeptDetail() { return deptDetail; }
    public void setDeptDetail(String deptDetail) { this.deptDetail = deptDetail; }

    public String getJob() { return job; }
    public void setJob(String job) { this.job = job; }

    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }
}
