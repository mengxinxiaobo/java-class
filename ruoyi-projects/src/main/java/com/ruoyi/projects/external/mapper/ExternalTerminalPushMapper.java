package com.ruoyi.projects.external.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

/**
 * 新外部接口推送链路使用的本地查询。
 *
 * <p>只查询本系统终端/签到等本地权威表，不读取 bus_course/bus_student 等旧业务快照表。</p>
 */
public interface ExternalTerminalPushMapper
{
    Map<String, Object> selectPxClassroomById(@Param("classroomId") Long classroomId);

    List<Map<String, Object>> selectPxClassroomList();

    List<Map<String, Object>> selectAttendanceByCourseAndStudents(
        @Param("courseId") Long courseId,
        @Param("classId") Long classId,
        @Param("classroomId") Long classroomId,
        @Param("studentIds") List<Long> studentIds
    );
}
