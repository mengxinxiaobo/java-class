package com.ruoyi.projects.external.domain;

/**
 * 刷卡签到处理结果。
 *
 * <p>返回给 WebSocket 终端时，会被包装成 SIGN_RESULT 命令。
 * success 表示本次业务是否成功完成；duplicate 表示学员已经签到过。</p>
 */
public class CardSignResult
{
    /** 是否签到成功。 */
    private boolean success;

    /** 是否重复签到。重复签到不会再次改写签到时间。 */
    private boolean duplicate;

    /** 课程ID。 */
    private Long courseId;

    /** 班级ID。 */
    private Long classId;

    /** 教室ID。 */
    private Long classroomId;

    /** 触发本次刷卡的终端ID。 */
    private Long terminalId;

    /** 学员ID，对应外部 PX_STUDENT.id。 */
    private Long studentId;

    /** 学员姓名。 */
    private String studentName;

    /** 物理卡号。 */
    private String cardNumber;

    /** 宿舍ID，对应 PX_ROOM.id。 */
    private Long dormRoomId;

    /** 床位标志，通常是 A/B。 */
    private String bedType;

    /** 教室座位号，来自 PX_STUDENT_CLASS.seat_number。 */
    private String seatNumber;

    /** 签到状态：1 正常签到，2 迟到签到，0 未签到/失败。 */
    private String status;

    /** 给终端/页面看的提示信息。 */
    private String message;

    /** 数据库影响行数。 */
    private int affectedRows;

    public static CardSignResult fail(String message)
    {
        CardSignResult result = new CardSignResult();
        result.success = false;
        result.status = "0";
        result.message = message;
        return result;
    }

    public boolean isSuccess()
    {
        return success;
    }

    public void setSuccess(boolean success)
    {
        this.success = success;
    }

    public boolean isDuplicate()
    {
        return duplicate;
    }

    public void setDuplicate(boolean duplicate)
    {
        this.duplicate = duplicate;
    }

    public Long getCourseId()
    {
        return courseId;
    }

    public void setCourseId(Long courseId)
    {
        this.courseId = courseId;
    }

    public Long getClassId()
    {
        return classId;
    }

    public void setClassId(Long classId)
    {
        this.classId = classId;
    }

    public Long getClassroomId()
    {
        return classroomId;
    }

    public void setClassroomId(Long classroomId)
    {
        this.classroomId = classroomId;
    }

    public Long getTerminalId()
    {
        return terminalId;
    }

    public void setTerminalId(Long terminalId)
    {
        this.terminalId = terminalId;
    }

    public Long getStudentId()
    {
        return studentId;
    }

    public void setStudentId(Long studentId)
    {
        this.studentId = studentId;
    }

    public String getStudentName()
    {
        return studentName;
    }

    public void setStudentName(String studentName)
    {
        this.studentName = studentName;
    }

    public String getCardNumber()
    {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber)
    {
        this.cardNumber = cardNumber;
    }

    public Long getDormRoomId()
    {
        return dormRoomId;
    }

    public void setDormRoomId(Long dormRoomId)
    {
        this.dormRoomId = dormRoomId;
    }

    public String getBedType()
    {
        return bedType;
    }

    public void setBedType(String bedType)
    {
        this.bedType = bedType;
    }

    public String getSeatNumber()
    {
        return seatNumber;
    }

    public void setSeatNumber(String seatNumber)
    {
        this.seatNumber = seatNumber;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getMessage()
    {
        return message;
    }

    public void setMessage(String message)
    {
        this.message = message;
    }

    public int getAffectedRows()
    {
        return affectedRows;
    }

    public void setAffectedRows(int affectedRows)
    {
        this.affectedRows = affectedRows;
    }
}
