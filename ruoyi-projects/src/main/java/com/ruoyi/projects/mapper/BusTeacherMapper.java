package com.ruoyi.projects.mapper;

import java.util.List;
import com.ruoyi.projects.domain.BusTeacher;
import org.apache.ibatis.annotations.Param;

public interface BusTeacherMapper
{
    public BusTeacher selectBusTeacherByTeacherId(Long teacherId);
    public BusTeacher selectBusTeacherByExternalTeacherId(@Param("externalTeacherId") Long externalTeacherId);
    public List<BusTeacher> selectBusTeacherList(BusTeacher busTeacher);
    public int insertBusTeacher(BusTeacher busTeacher);
    public int updateBusTeacher(BusTeacher busTeacher);
    public int countCourseRefByTeacherId(@Param("teacherId") Long teacherId);
    public int countCourseStudentRefByTeacherId(@Param("teacherId") Long teacherId);
    public int countGroupRoomConfigRefByTeacherId(@Param("teacherId") Long teacherId);
    public int deleteBusTeacherByTeacherId(Long teacherId);
    public int deleteBusTeacherByTeacherIds(Long[] teacherIds);
}
