package com.ruoyi.projects.external.domain;

/**
 * 刷卡签到请求对象。
 *
 * <p>这个对象只描述“终端刷到一张卡后，后端完成签到需要的最小数据”。
 * 新逻辑不再使用旧的 bus_course_student 作为签到入口，而是按：
 * 卡号 -> 宿舍床铺 -> 当前班级学员 -> bus_attendance。</p>
 */
public class CardSignRequest
{
    /** 课程ID，对应外部排课接口返回的 courseId。 */
    private Long courseId;

    /** 班级ID，对应外部排课接口返回的 classId。 */
    private Long classId;

    /** 教室ID，对应 PX_CLASSROOM.id，也就是终端绑定的 room_id。 */
    private Long classroomId;

    /** 终端ID，对应 bus_terminal.terminal_id。 */
    private Long terminalId;

    /** 物理卡号，对应 bus_card.physical_code / bus_card_bed_rel.card_number。 */
    private String cardNumber;

    /** 签到来源，默认 ANDROID_DOORPLATE。 */
    private String signSource;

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

    public String getCardNumber()
    {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber)
    {
        this.cardNumber = cardNumber;
    }

    public String getSignSource()
    {
        return signSource;
    }

    public void setSignSource(String signSource)
    {
        this.signSource = signSource;
    }
}
