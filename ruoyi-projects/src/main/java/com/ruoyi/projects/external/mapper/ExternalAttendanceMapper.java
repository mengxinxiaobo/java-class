package com.ruoyi.projects.external.mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

/** 签到管理页面使用的本地查询和写入。 */
public interface ExternalAttendanceMapper
{
    List<Map<String, Object>> selectLatestAttendances(@Param("courseId") Long courseId,
                                                       @Param("classId") Long classId,
                                                       @Param("classroomId") Long classroomId,
                                                       @Param("studentIds") List<Long> studentIds);

    List<Map<String, Object>> selectLocalCardBedBindings(@Param("classId") Long classId,
                                                          @Param("studentIds") List<Long> studentIds);

    Map<String, Object> selectAttendance(@Param("courseId") Long courseId,
                                         @Param("classId") Long classId,
                                         @Param("classroomId") Long classroomId,
                                         @Param("studentId") Long studentId);

    int updateAttendanceById(@Param("attendanceId") Long attendanceId,
                             @Param("status") String status,
                             @Param("signTime") LocalDateTime signTime,
                             @Param("remark") String remark);

    int insertManualAttendance(@Param("courseId") Long courseId,
                               @Param("classId") Long classId,
                               @Param("classroomId") Long classroomId,
                               @Param("studentId") Long studentId,
                               @Param("seatNumber") String seatNumber,
                               @Param("status") String status,
                               @Param("signTime") LocalDateTime signTime,
                               @Param("remark") String remark);
}
