package com.ruoyi.projects.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.projects.domain.BusCourse;
import com.ruoyi.projects.domain.BusTeacher;
import com.ruoyi.projects.mapper.BusCourseMapper;
import com.ruoyi.projects.mapper.BusTeacherMapper;
import com.ruoyi.projects.service.IBusTeacherService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class BusTeacherServiceImpl implements IBusTeacherService
{
    @Autowired
    private BusTeacherMapper busTeacherMapper;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Autowired
    private BusCourseMapper busCourseMapper;

    @Override
    public BusTeacher selectBusTeacherByTeacherId(Long teacherId)
    {
        return busTeacherMapper.selectBusTeacherByTeacherId(teacherId);
    }

    @Override
    public BusTeacher selectBusTeacherByExternalTeacherId(Long externalTeacherId)
    {
        return busTeacherMapper.selectBusTeacherByExternalTeacherId(externalTeacherId);
    }

    @Override
    public List<BusTeacher> selectBusTeacherList(BusTeacher busTeacher)
    {
        return busTeacherMapper.selectBusTeacherList(busTeacher);
    }

    @Override
    public int insertBusTeacher(BusTeacher busTeacher)
    {
        busTeacher.setDeptId(dataScopeService.deptForInsert(busTeacher.getDeptId()));
        busTeacher.setCreateTime(DateUtils.getNowDate());
        return busTeacherMapper.insertBusTeacher(busTeacher);
    }

    @Override
    public int updateBusTeacher(BusTeacher busTeacher)
    {
        BusTeacher old = busTeacherMapper.selectBusTeacherByTeacherId(busTeacher.getTeacherId());
        if (old != null)
        {
            dataScopeService.checkDeptInScope(old.getDeptId());
        }
        if (busTeacher.getDeptId() != null)
        {
            busTeacher.setDeptId(dataScopeService.deptForInsert(busTeacher.getDeptId()));
        }
        busTeacher.setUpdateTime(DateUtils.getNowDate());
        int rows = busTeacherMapper.updateBusTeacher(busTeacher);
        if (rows > 0 && busTeacher.getTeacherId() != null)
        {
            busCourseMapper.updateGroupCourseTeacherSnapshotByTeacherId(busTeacher.getTeacherId());
            Long externalTeacherId = busTeacher.getExternalTeacherId();
            if (externalTeacherId == null && old != null)
            {
                externalTeacherId = old.getExternalTeacherId();
            }
            if (externalTeacherId != null)
            {
                refreshExternalCourseTeacherSnapshots(externalTeacherId);
            }
        }
        return rows;
    }

    @Override
    public int deleteBusTeacherByTeacherIds(Long[] teacherIds)
    {
        if (teacherIds != null)
        {
            for (Long teacherId : teacherIds)
            {
                BusTeacher t = busTeacherMapper.selectBusTeacherByTeacherId(teacherId);
                if (t != null)
                {
                    dataScopeService.checkDeptInScope(t.getDeptId());
                }
                assertTeacherNotUsed(teacherId, t);
            }
        }
        return busTeacherMapper.deleteBusTeacherByTeacherIds(teacherIds);
    }

    @Override
    public int deleteBusTeacherByTeacherId(Long teacherId)
    {
        BusTeacher t = busTeacherMapper.selectBusTeacherByTeacherId(teacherId);
        if (t != null)
        {
            dataScopeService.checkDeptInScope(t.getDeptId());
        }
        assertTeacherNotUsed(teacherId, t);
        return busTeacherMapper.deleteBusTeacherByTeacherId(teacherId);
    }

    private void assertTeacherNotUsed(Long teacherId, BusTeacher teacher)
    {
        if (teacherId == null)
        {
            return;
        }
        int courseRefs = busTeacherMapper.countCourseRefByTeacherId(teacherId);
        int courseStudentRefs = busTeacherMapper.countCourseStudentRefByTeacherId(teacherId);
        int groupConfigRefs = busTeacherMapper.countGroupRoomConfigRefByTeacherId(teacherId);
        if (courseRefs <= 0 && courseStudentRefs <= 0 && groupConfigRefs <= 0)
        {
            return;
        }
        String teacherName = teacher == null ? "" : teacher.getTeacherName();
        throw new ServiceException("老师"
            + (teacherName == null || teacherName.trim().isEmpty() ? "" : "[" + teacherName.trim() + "]")
            + "已被课程使用，不能删除。课程引用=" + courseRefs
            + "，课程学员快照引用=" + courseStudentRefs
            + "，分组配置引用=" + groupConfigRefs);
    }

    private void refreshExternalCourseTeacherSnapshots(Long externalTeacherId)
    {
        List<BusCourse> courses = busCourseMapper.selectCoursesByExternalTeacherId(externalTeacherId);
        if (courses == null || courses.isEmpty())
        {
            return;
        }
        for (BusCourse course : courses)
        {
            String oldRemark = course.getRemark();
            String newRemark = rebuildExternalTeachersRemark(oldRemark);
            if (!Objects.equals(oldRemark, newRemark))
            {
                busCourseMapper.updateCourseRemarkByCourseId(course.getCourseId(), newRemark);
            }
        }
    }

    private String rebuildExternalTeachersRemark(String remark)
    {
        if (remark == null || !remark.contains("externalTeacherIds=") || !remark.contains("externalTeachers="))
        {
            return remark;
        }
        String externalTeacherIds = extractRemarkValue(remark, "externalTeacherIds=");
        if (externalTeacherIds == null || externalTeacherIds.trim().isEmpty())
        {
            return remark;
        }

        List<String> fallbackNames = splitPipeValues(extractRemarkValue(remark, "externalTeachers="));
        List<String> resolvedNames = new ArrayList<>();
        String[] tokens = externalTeacherIds.split("\\|");
        for (int i = 0; i < tokens.length; i++)
        {
            String token = tokens[i] == null ? "" : tokens[i].trim();
            if (token.isEmpty())
            {
                continue;
            }
            String name = null;
            try
            {
                Long id = Long.valueOf(token);
                BusTeacher teacher = busTeacherMapper.selectBusTeacherByExternalTeacherId(id);
                if (teacher != null && teacher.getTeacherName() != null && !teacher.getTeacherName().trim().isEmpty())
                {
                    name = teacher.getTeacherName().trim();
                }
            }
            catch (NumberFormatException ignored)
            {
            }
            if ((name == null || name.isEmpty()) && i < fallbackNames.size())
            {
                name = fallbackNames.get(i);
            }
            if (name != null && !name.isEmpty())
            {
                resolvedNames.add(name);
            }
        }
        if (resolvedNames.isEmpty())
        {
            return remark;
        }

        String newTeachers = String.join("|", resolvedNames);
        String oldTeachers = extractRemarkValue(remark, "externalTeachers=");
        if (oldTeachers == null || oldTeachers.equals(newTeachers))
        {
            return remark;
        }
        return replaceRemarkValue(remark, "externalTeachers=", newTeachers);
    }

    private String extractRemarkValue(String remark, String key)
    {
        int start = remark.indexOf(key);
        if (start < 0)
        {
            return null;
        }
        start += key.length();
        int end = remark.indexOf(", ", start);
        if (end < 0)
        {
            end = remark.length();
        }
        return remark.substring(start, end);
    }

    private String replaceRemarkValue(String remark, String key, String value)
    {
        int start = remark.indexOf(key);
        if (start < 0)
        {
            return remark;
        }
        int valueStart = start + key.length();
        int end = remark.indexOf(", ", valueStart);
        if (end < 0)
        {
            end = remark.length();
        }
        return remark.substring(0, valueStart) + value + remark.substring(end);
    }

    private List<String> splitPipeValues(String value)
    {
        List<String> list = new ArrayList<>();
        if (value == null || value.trim().isEmpty())
        {
            return list;
        }
        String[] arr = value.split("\\|");
        for (String item : arr)
        {
            String v = item == null ? "" : item.trim();
            if (!v.isEmpty())
            {
                list.add(v);
            }
        }
        return list;
    }
}
