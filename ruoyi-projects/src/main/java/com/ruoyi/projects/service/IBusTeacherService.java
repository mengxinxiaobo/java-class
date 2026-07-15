package com.ruoyi.projects.service;

import java.util.List;
import com.ruoyi.projects.domain.BusTeacher;

public interface IBusTeacherService
{
    public BusTeacher selectBusTeacherByTeacherId(Long teacherId);
    public BusTeacher selectBusTeacherByExternalTeacherId(Long externalTeacherId);
    public List<BusTeacher> selectBusTeacherList(BusTeacher busTeacher);
    public int insertBusTeacher(BusTeacher busTeacher);
    public int updateBusTeacher(BusTeacher busTeacher);
    public int deleteBusTeacherByTeacherIds(Long[] teacherIds);
    public int deleteBusTeacherByTeacherId(Long teacherId);
}
