package com.ruoyi.projects.mapper;

import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.projects.domain.BusCourseGroupRoom;
import com.ruoyi.projects.domain.BusCourse;

public interface BusCourseMapper
{
    BusCourse selectBusCourseByCourseId(Long courseId);

    BusCourse selectExternalCourseByIdentity(@Param("classId") Long classId,
                                             @Param("roomId") Long roomId,
                                             @Param("courseName") String courseName,
                                             @Param("startTime") Date startTime,
                                             @Param("endTime") Date endTime);

    List<BusCourse> selectBusCourseList(BusCourse busCourse);

    int insertBusCourse(BusCourse busCourse);

    int updateBusCourse(BusCourse busCourse);

    List<BusCourseGroupRoom> selectCourseGroupRooms(@Param("courseId") Long courseId);

    int deleteCourseGroupRoomsByCourseId(@Param("courseId") Long courseId);

    int insertCourseGroupRooms(@Param("rooms") List<BusCourseGroupRoom> rooms);

    int deleteBusCourseByCourseId(Long courseId);

    int deleteBusCourseByCourseIds(Long[] courseIds);

    List<Map<String, Object>> selectRoomOptions(@Param("deptId") Long deptId);

    List<Map<String, Object>> selectTeacherOptions(@Param("deptId") Long deptId);

    List<Map<String, Object>> selectClassOptions(@Param("deptId") Long deptId);

    List<Map<String, Object>> selectStudentsByClassId(@Param("classId") Long classId,
                                                       @Param("deptId") Long deptId,
                                                       @Param("startTime") Date startTime,
                                                       @Param("endTime") Date endTime,
                                                       @Param("excludeCourseId") Long excludeCourseId);

    List<Map<String, Object>> selectBusyStudentsByClassId(@Param("classId") Long classId,
                                                          @Param("deptId") Long deptId,
                                                          @Param("startTime") Date startTime,
                                                          @Param("endTime") Date endTime,
                                                          @Param("excludeCourseId") Long excludeCourseId);

    List<Map<String, Object>> selectBoundStudentsByCourseId(@Param("courseId") Long courseId);

    List<Long> selectCourseStudentIds(@Param("courseId") Long courseId);

    List<Map<String, Object>> selectConflictingStudents(@Param("courseId") Long courseId,
                                                        @Param("studentIds") List<Long> studentIds);

    List<Map<String, Object>> selectGroupOptionsByClassId(@Param("classId") Long classId, @Param("deptId") Long deptId);

    List<Long> selectStudentIdsByClassAndGroupId(@Param("classId") Long classId, @Param("groupId") Long groupId);

    int deleteCourseStudentsByCourseId(Long courseId);

    int insertCourseStudentsByClass(@Param("courseId") Long courseId, @Param("classId") Long classId);

    int insertCourseStudentsByIds(@Param("courseId") Long courseId, @Param("studentIds") List<Long> studentIds);

    int insertCourseStudentsByGroupRoom(
        @Param("courseId") Long courseId,
        @Param("classId") Long classId,
        @Param("groupId") Long groupId,
        @Param("roomId") Long roomId,
        @Param("teacherId") Long teacherId,
        @Param("teacherName") String teacherName
    );

    int insertCourseStudentsForNewClassStudent(@Param("studentId") Long studentId);

    int insertCourseStudentsForNewGroupStudent(@Param("studentId") Long studentId);

    int insertCourseStudentsForExternalSeat(@Param("studentId") Long studentId,
                                            @Param("classId") Long classId,
                                            @Param("classroomId") Long classroomId);

    int deleteExternalSeatAttendanceByStudentClassroom(@Param("studentId") Long studentId,
                                                       @Param("classId") Long classId,
                                                       @Param("classroomId") Long classroomId);

    int deleteExternalSeatCourseStudentsByStudentClassroom(@Param("studentId") Long studentId,
                                                           @Param("classId") Long classId,
                                                           @Param("classroomId") Long classroomId);

    int deleteExternalSeatAttendanceByPosition(@Param("classId") Long classId,
                                               @Param("classroomId") Long classroomId,
                                               @Param("seatRow") Integer seatRow,
                                               @Param("seatCol") Integer seatCol);

    int deleteExternalSeatCourseStudentsByPosition(@Param("classId") Long classId,
                                                   @Param("classroomId") Long classroomId,
                                                   @Param("seatRow") Integer seatRow,
                                                   @Param("seatCol") Integer seatCol);

    int updateCourseStudentSnapshotFromStudent(@Param("studentId") Long studentId);

    int updateGroupCourseTeacherSnapshotByTeacherId(@Param("teacherId") Long teacherId);

    int refreshExternalCourseTeacherNamesByExternalTeacherId(@Param("externalTeacherId") Long externalTeacherId);

    List<BusCourse> selectCoursesByExternalTeacherId(@Param("externalTeacherId") Long externalTeacherId);

    int updateCourseRemarkByCourseId(@Param("courseId") Long courseId, @Param("remark") String remark);

    int updateAttendanceSeatFromCourseStudentByStudentId(@Param("studentId") Long studentId);

    int deleteFutureGroupAttendanceByStudentId(@Param("studentId") Long studentId);

    int deleteFutureGroupCourseStudentsByStudentId(@Param("studentId") Long studentId);

    int deletePendingGroupAttendanceByStudentId(@Param("studentId") Long studentId);

    int deletePendingGroupCourseStudentsByStudentId(@Param("studentId") Long studentId);

    int countCourseStudentsByCourseId(Long courseId);

    Map<String, Object> selectSeatCourseMeta(@Param("courseId") Long courseId, @Param("roomId") Long roomId);

    Date selectPreviousCourseEndTime(@Param("courseId") Long courseId, @Param("roomId") Long roomId, @Param("startTime") Date startTime);

    int countConflictingCourses(@Param("roomId") Long roomId,
                                @Param("startTime") Date startTime,
                                @Param("endTime") Date endTime,
                                @Param("excludeCourseId") Long excludeCourseId);

    int deleteAttendanceByCourseId(Long courseId);

    int insertAttendanceFromCourseStudents(Long courseId);

    int insertMissingAttendanceByStudentId(@Param("studentId") Long studentId);

    int deleteAttendanceByStudentIds(@Param("studentIds") Long[] studentIds);

    int deleteCourseStudentsByStudentIds(@Param("studentIds") Long[] studentIds);

}
