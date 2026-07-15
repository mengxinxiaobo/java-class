package com.ruoyi.projects.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

public interface BusAttendanceMapper
{
    List<Map<String, Object>> selectSeatMapByCourseId(@Param("courseId") Long courseId, @Param("roomId") Long roomId);

    List<Map<String, Object>> selectCourseSignDetail(
        @Param("courseId") Long courseId,
        @Param("status") String status
    );

    Map<String, Object> selectCourseSignSummary(@Param("courseId") Long courseId);

    Map<String, Object> selectCourseSignSummaryByRoom(@Param("courseId") Long courseId, @Param("roomId") Long roomId);

    int insertMissingAttendanceFromCourseStudents(@Param("courseId") Long courseId);

    int updateAttendanceStatusByCourseAndSeat(
        @Param("courseId") Long courseId,
        @Param("roomId") Long roomId,
        @Param("seatNumber") String seatNumber,
        @Param("seatRow") Integer seatRow,
        @Param("seatCol") Integer seatCol,
        @Param("status") String status,
        @Param("terminalId") Long terminalId,
        @Param("signSource") String signSource
    );

    int insertAttendanceFromCourseSeat(
        @Param("courseId") Long courseId,
        @Param("roomId") Long roomId,
        @Param("seatNumber") String seatNumber,
        @Param("seatRow") Integer seatRow,
        @Param("seatCol") Integer seatCol,
        @Param("status") String status,
        @Param("terminalId") Long terminalId,
        @Param("signSource") String signSource
    );
}
