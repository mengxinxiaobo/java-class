package com.ruoyi.projects.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.projects.domain.BusStudent;

public interface IBusStudentService
{
    public BusStudent selectBusStudentByStudentId(Long studentId);
    public List<BusStudent> selectBusStudentList(BusStudent busStudent);
    public int insertBusStudent(BusStudent busStudent);
    public int updateBusStudent(BusStudent busStudent);
    public int deleteBusStudentByStudentIds(Long[] studentIds);
    public int deleteBusStudentByStudentId(Long studentId);

    public List<Map<String, Object>> selectGroupOptionsByClassId(Long classId);
}
