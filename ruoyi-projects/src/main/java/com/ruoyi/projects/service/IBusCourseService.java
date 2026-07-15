package com.ruoyi.projects.service;

import java.util.List;
import java.util.Map;
import java.util.Date;
import com.ruoyi.projects.domain.BusCourse;
import com.ruoyi.projects.domain.BusCourseStudentBind;

public interface IBusCourseService
{
    BusCourse selectBusCourseByCourseId(Long courseId);

    List<BusCourse> selectBusCourseList(BusCourse busCourse);

    int insertBusCourse(BusCourse busCourse);

    int updateBusCourse(BusCourse busCourse);

    int deleteBusCourseByCourseIds(Long[] courseIds);

    int deleteBusCourseByCourseId(Long courseId);

    int bindStudents(BusCourseStudentBind bind);

    Map<String, Object> selectOptions(Long classId, Long courseId, Date startTime, Date endTime);

    int rebuildActiveGroupCoursesByClassId(Long classId);
}
