package com.ruoyi.projects.external.mapper;

import java.util.Map;
import org.apache.ibatis.annotations.Param;

/**
 * 刷卡签到专用 Mapper。
 *
 * <p>这里集中处理“卡-床铺-学员-签到记录”的本地查询和写入。
 * 注意：课程和座位展示来自外部接口；签到记录仍写本地 bus_attendance。</p>
 */
public interface CardSignMapper
{
    /**
     * 根据物理卡号查询本地卡主表。
     *
     * @param cardNumber 终端刷到的物理卡号
     * @return cardId/status 等卡信息
     */
    Map<String, Object> selectCardByNumber(@Param("cardNumber") String cardNumber);

    /**
     * 根据物理卡号查询有效的卡-床铺绑定关系。
     *
     * @param cardNumber 终端刷到的物理卡号
     * @return roomId/bedType 等床铺绑定信息
     */
    Map<String, Object> selectActiveCardBedByNumber(@Param("cardNumber") String cardNumber);

    /**
     * 根据当前班级和床铺查询本期实际住在该床位的学员。
     *
     * @param classId 班级ID
     * @param roomId 宿舍ID，对应 PX_ROOM.id
     * @param bedType 床位标志 A/B
     * @return studentId/studentName/seatNumber 等学员信息
     */
    Map<String, Object> selectStudentByClassAndBed(@Param("classId") Long classId,
                                                   @Param("roomId") Long roomId,
                                                   @Param("bedType") String bedType);

    /**
     * 查询课程下某个学员当前签到记录。
     */
    Map<String, Object> selectAttendanceByCourseAndStudent(@Param("courseId") Long courseId,
                                                           @Param("classId") Long classId,
                                                           @Param("classroomId") Long classroomId,
                                                           @Param("studentId") Long studentId);

    /**
     * 已存在未签到记录时，更新为本次刷卡签到。
     */
    int updateUnsignedAttendanceByCourseAndStudent(@Param("courseId") Long courseId,
                                                   @Param("classId") Long classId,
                                                   @Param("classroomId") Long classroomId,
                                                   @Param("studentId") Long studentId,
                                                   @Param("status") String status,
                                                   @Param("seatNumber") String seatNumber,
                                                   @Param("terminalId") Long terminalId,
                                                   @Param("signSource") String signSource,
                                                   @Param("remark") String remark);

    /**
     * 不存在签到记录时，直接插入一条刷卡签到记录。
     */
    int insertAttendanceByCourseAndStudent(@Param("courseId") Long courseId,
                                           @Param("classId") Long classId,
                                           @Param("classroomId") Long classroomId,
                                           @Param("studentId") Long studentId,
                                           @Param("status") String status,
                                           @Param("seatNumber") String seatNumber,
                                           @Param("terminalId") Long terminalId,
                                           @Param("signSource") String signSource,
                                           @Param("remark") String remark);
}
