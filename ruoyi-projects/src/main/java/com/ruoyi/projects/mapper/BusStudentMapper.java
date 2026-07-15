package com.ruoyi.projects.mapper;

import java.util.List;
import java.util.Map;
import com.ruoyi.projects.domain.BusStudent;
import org.apache.ibatis.annotations.Param;

public interface BusStudentMapper
{
    public BusStudent selectBusStudentByStudentId(Long studentId);
    public List<BusStudent> selectBusStudentList(BusStudent busStudent);
    public int insertBusStudent(BusStudent busStudent);
    public int updateBusStudent(BusStudent busStudent);
    public int deleteBusStudentByStudentId(Long studentId);
    public int deleteBusStudentByStudentIds(Long[] studentIds);

    public List<Map<String, Object>> selectGroupOptionsByClassId(@Param("classId") Long classId);
    public int countStudentsByGroupId(@Param("groupId") Long groupId);
}
