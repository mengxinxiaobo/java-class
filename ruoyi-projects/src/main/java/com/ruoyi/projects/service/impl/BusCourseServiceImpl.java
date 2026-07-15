package com.ruoyi.projects.service.impl;

import java.util.Date;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.projects.domain.BusClassGroup;
import com.ruoyi.projects.domain.BusCourse;
import com.ruoyi.projects.domain.BusCourseGroupRoom;
import com.ruoyi.projects.domain.BusCourseStudentBind;
import com.ruoyi.projects.mapper.BusClassGroupMapper;
import com.ruoyi.projects.mapper.BusCourseMapper;
import com.ruoyi.projects.mapper.BusRoomMapper;
import com.ruoyi.projects.domain.BusRoom;
import com.ruoyi.projects.service.IBusCourseService;
import com.ruoyi.projects.service.ProjectDataScopeService;

@Service
/**
 * 课程业务实现。
 *
 * 该类负责课程最核心的业务规则：
 * 1. 区分整班课与分组课；
 * 2. 维护课程与分组课程配置关系；
 * 3. 自动生成课程学员快照与考勤；
 * 4. 校验教室时间冲突、学员时间冲突；
 * 5. 在课程配置变化后决定是否需要重建课程快照。
 */
public class BusCourseServiceImpl implements IBusCourseService
{
    private static final String TEACH_MODE_CLASS = "CLASS";
    private static final String TEACH_MODE_GROUP = "GROUP";
    private static final String EXTERNAL_SYNC_USER = "external_sync";

    @Autowired
    private BusCourseMapper busCourseMapper;

    @Autowired
    private BusRoomMapper busRoomMapper;

    @Autowired
    private BusClassGroupMapper busClassGroupMapper;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Override
    public BusCourse selectBusCourseByCourseId(Long courseId)
    {
        BusCourse course = busCourseMapper.selectBusCourseByCourseId(courseId);
        enrichCourseGroupRoomConfig(course);
        if (course != null)
        {
            course.setStudentIds(busCourseMapper.selectCourseStudentIds(courseId));
        }
        return course;
    }

    @Override
    public List<BusCourse> selectBusCourseList(BusCourse busCourse)
    {
        List<BusCourse> list = busCourseMapper.selectBusCourseList(busCourse);
        if (list != null)
        {
            for (BusCourse course : list)
            {
                enrichCourseGroupRoomConfig(course);
            }
        }
        return list;
    }

    @Override
    @Transactional
    public int insertBusCourse(BusCourse busCourse)
    {
        // 保存课程后，必须同步保存分组配置，并自动生成课程学员与考勤。
        busCourse.setCreateTime(DateUtils.getNowDate());
        applyDept(busCourse);
        normalizeTeachMode(busCourse);
        if (busCourse.getStatus() == null || busCourse.getStatus().isEmpty())
        {
            busCourse.setStatus("1");
        }
        if (busCourse.getCourseId() == null)
        {
            busCourse.setCourseId(System.currentTimeMillis());
        }
        checkCourseTimeConflict(busCourse, 0L);
        int rows = busCourseMapper.insertBusCourse(busCourse);
        syncCourseGroupRooms(busCourse);
        autoBindStudents(busCourse);
        return rows;
    }

    @Override
    @Transactional
    public int updateBusCourse(BusCourse busCourse)
    {
        // 课程更新时，重点是判断是否需要重建课程学员快照，而不是单纯改主表。
        BusCourse old = busCourseMapper.selectBusCourseByCourseId(busCourse.getCourseId());
        if (old == null)
        {
            throw new ServiceException("课程不存在");
        }
        else if (!isExternalSync(busCourse))
        {
            dataScopeService.checkDeptInScope(old.getDeptId());
        }
        busCourse.setUpdateTime(DateUtils.getNowDate());
        if (busCourse.getDeptId() != null || busCourse.getRoomId() != null)
        {
            applyDept(busCourse);
        }
        normalizeTeachMode(busCourse);
        String oldGroupRoomConfig = buildCurrentGroupRoomConfigJson(old);
        String newGroupRoomConfig = normalizeGroupRoomConfigText(busCourse.getGroupRoomConfig());
        boolean rebindRequired = shouldRebindCourseStudents(old, busCourse, oldGroupRoomConfig, newGroupRoomConfig);
        checkCourseTimeConflict(buildCourseForConflictCheck(busCourse, old), busCourse.getCourseId());
        int rows = busCourseMapper.updateBusCourse(busCourse);
        if (rows > 0)
        {
            syncCourseGroupRooms(busCourse);
            if (rebindRequired)
            {
                // 只有真正影响课程现场数据的变更，才触发重绑与重建考勤。
                autoBindStudents(busCourse);
            }
        }
        return rows;
    }

    @Override
    @Transactional
    public int deleteBusCourseByCourseIds(Long[] courseIds)
    {
        if (courseIds != null)
        {
            for (Long courseId : courseIds)
            {
                BusCourse course = busCourseMapper.selectBusCourseByCourseId(courseId);
                if (course != null)
                {
                    dataScopeService.checkDeptInScope(course.getDeptId());
                }
                // 删除课程时，按“考勤 -> 课程学员 -> 分组配置 -> 课程主表”的顺序清理。
                busCourseMapper.deleteAttendanceByCourseId(courseId);
                busCourseMapper.deleteCourseStudentsByCourseId(courseId);
                busCourseMapper.deleteCourseGroupRoomsByCourseId(courseId);
            }
        }
        return busCourseMapper.deleteBusCourseByCourseIds(courseIds);
    }

    @Override
    @Transactional
    public int deleteBusCourseByCourseId(Long courseId)
    {
        BusCourse course = busCourseMapper.selectBusCourseByCourseId(courseId);
        if (course != null)
        {
            dataScopeService.checkDeptInScope(course.getDeptId());
        }
        busCourseMapper.deleteAttendanceByCourseId(courseId);
        busCourseMapper.deleteCourseStudentsByCourseId(courseId);
        busCourseMapper.deleteCourseGroupRoomsByCourseId(courseId);
        return busCourseMapper.deleteBusCourseByCourseId(courseId);
    }

    @Override
    @Transactional
    public int bindStudents(BusCourseStudentBind bind)
    {
        if (bind == null || bind.getCourseId() == null)
        {
            return 0;
        }
        // 课程学员绑定是生成课程现场快照的正式入口。
        BusCourse course = busCourseMapper.selectBusCourseByCourseId(bind.getCourseId());
        if (course != null)
        {
            dataScopeService.checkDeptInScope(course.getDeptId());
        }
        busCourseMapper.deleteCourseStudentsByCourseId(bind.getCourseId());
        int rows;
        boolean explicitStudentIds = Boolean.TRUE.equals(bind.getExplicitStudentIds());
        if (isGroupMode(course))
        {
            // 分组课按 group -> room -> teacher 展开，不走整班绑定逻辑。
            rows = bindGroupRoomStudents(course);
        }
        else if (bind.getStudentIds() != null && !bind.getStudentIds().isEmpty())
        {
            checkStudentTimeConflict(bind.getCourseId(), bind.getStudentIds());
            rows = busCourseMapper.insertCourseStudentsByIds(bind.getCourseId(), bind.getStudentIds());
        }
        else if (explicitStudentIds)
        {
            rows = 0;
        }
        else if (bind.getClassId() != null)
        {
            rows = busCourseMapper.insertCourseStudentsByClass(bind.getCourseId(), bind.getClassId());
        }
        else
        {
            rows = course == null || course.getClassId() == null ? 0 :
                busCourseMapper.insertCourseStudentsByClass(bind.getCourseId(), course.getClassId());
        }
        busCourseMapper.deleteAttendanceByCourseId(bind.getCourseId());
        busCourseMapper.insertAttendanceFromCourseStudents(bind.getCourseId());
        return rows;
    }

    @Override
    public Map<String, Object> selectOptions(Long classId, Long courseId, Date startTime, Date endTime)
    {
        Map<String, Object> result = new HashMap<>();
        Long deptId = dataScopeService.restrictedDeptId();
        BusCourse course = null;
        if (courseId != null)
        {
            course = busCourseMapper.selectBusCourseByCourseId(courseId);
            if (course != null)
            {
                dataScopeService.checkDeptInScope(course.getDeptId());
                if (classId == null)
                {
                    classId = course.getClassId();
                }
                if (startTime == null)
                {
                    startTime = course.getStartTime();
                }
                if (endTime == null)
                {
                    endTime = course.getEndTime();
                }
            }
        }
        Long excludeCourseId = courseId == null ? 0L : courseId;
        result.put("rooms", busCourseMapper.selectRoomOptions(deptId));
        result.put("teachers", busCourseMapper.selectTeacherOptions(deptId));
        result.put("classes", busCourseMapper.selectClassOptions(deptId));
        result.put("students", classId == null ? null :
            busCourseMapper.selectStudentsByClassId(classId, deptId, startTime, endTime, excludeCourseId));
        result.put("busyStudents", classId == null ? null :
            busCourseMapper.selectBusyStudentsByClassId(classId, deptId, startTime, endTime, excludeCourseId));
        result.put("boundStudents", courseId == null ? null : busCourseMapper.selectBoundStudentsByCourseId(courseId));
        result.put("groups", classId == null ? null : busCourseMapper.selectGroupOptionsByClassId(classId, deptId));
        return result;
    }

    @Override
    @Transactional
    public int rebuildActiveGroupCoursesByClassId(Long classId)
    {
        if (classId == null)
        {
            return 0;
        }
        // 当班级内学员分组变化时，重建仍然有效的分组课程。
        BusCourse query = new BusCourse();
        query.setClassId(classId);
        List<BusCourse> courses = busCourseMapper.selectBusCourseList(query);
        int rebuilt = 0;
        Date now = DateUtils.getNowDate();
        for (BusCourse course : courses)
        {
            if (!isGroupMode(course))
            {
                continue;
            }
            if (!"1".equals(course.getStatus()))
            {
                continue;
            }
            if (course.getEndTime() != null && course.getEndTime().before(now))
            {
                continue;
            }
            bindStudents(buildBind(course));
            rebuilt++;
        }
        return rebuilt;
    }

    private void checkStudentTimeConflict(Long courseId, List<Long> studentIds)
    {
        if (courseId == null || studentIds == null || studentIds.isEmpty())
        {
            return;
        }
        List<Map<String, Object>> conflicts = busCourseMapper.selectConflictingStudents(courseId, studentIds);
        if (conflicts == null || conflicts.isEmpty())
        {
            return;
        }
        StringBuilder message = new StringBuilder("以下学员当前时间段已有课程，不能添加：");
        int count = Math.min(conflicts.size(), 8);
        for (int i = 0; i < count; i++)
        {
            Map<String, Object> item = conflicts.get(i);
            if (i > 0)
            {
                message.append("、");
            }
            message.append(item.get("studentName"));
        }
        if (conflicts.size() > count)
        {
            message.append("等").append(conflicts.size()).append("人");
        }
        throw new ServiceException(message.toString());
    }

    private void checkCourseTimeConflict(BusCourse busCourse, Long excludeCourseId)
    {
        // 同一教室在同一时间段不能存在两门有效课程。
        if (busCourse == null || !"1".equals(busCourse.getStatus()))
        {
            return;
        }
        if (busCourse.getRoomId() == null || busCourse.getStartTime() == null || busCourse.getEndTime() == null)
        {
            return;
        }
        if (!busCourse.getStartTime().before(busCourse.getEndTime()))
        {
            throw new ServiceException("课程开始时间必须早于结束时间");
        }
        int conflicts = busCourseMapper.countConflictingCourses(
            busCourse.getRoomId(),
            busCourse.getStartTime(),
            busCourse.getEndTime(),
            excludeCourseId == null ? 0L : excludeCourseId
        );
        if (conflicts > 0)
        {
            throw new ServiceException("同一教室在当前时间段已有课程安排");
        }
    }

    private BusCourse buildCourseForConflictCheck(BusCourse busCourse, BusCourse old)
    {
        BusCourse checkCourse = new BusCourse();
        checkCourse.setCourseId(busCourse.getCourseId());
        checkCourse.setRoomId(busCourse.getRoomId() == null ? old.getRoomId() : busCourse.getRoomId());
        checkCourse.setStartTime(busCourse.getStartTime() == null ? old.getStartTime() : busCourse.getStartTime());
        checkCourse.setEndTime(busCourse.getEndTime() == null ? old.getEndTime() : busCourse.getEndTime());
        checkCourse.setStatus(busCourse.getStatus() == null ? old.getStatus() : busCourse.getStatus());
        return checkCourse;
    }

    private boolean shouldRebindCourseStudents(BusCourse old, BusCourse busCourse,
                                               String oldGroupRoomConfig, String newGroupRoomConfig)
    {
        if (old == null || busCourse == null)
        {
            return false;
        }
        String newTeachMode = StringUtils.defaultIfBlank(busCourse.getTeachMode(), old.getTeachMode());
        if (!Objects.equals(old.getClassId(), busCourse.getClassId() == null ? old.getClassId() : busCourse.getClassId()))
        {
            return true;
        }
        if (!Objects.equals(old.getRoomId(), busCourse.getRoomId() == null ? old.getRoomId() : busCourse.getRoomId()))
        {
            return true;
        }
        if (!Objects.equals(StringUtils.defaultString(old.getTeachMode()), StringUtils.defaultString(newTeachMode)))
        {
            return true;
        }
        if (!Objects.equals(StringUtils.defaultString(oldGroupRoomConfig), StringUtils.defaultString(newGroupRoomConfig)))
        {
            return true;
        }
        if (busCourse.getStudentIds() != null)
        {
            List<Long> oldStudentIds = busCourseMapper.selectCourseStudentIds(busCourse.getCourseId());
            return !sameStudentIds(oldStudentIds, busCourse.getStudentIds());
        }
        return false;
    }

    private boolean sameStudentIds(List<Long> left, List<Long> right)
    {
        Set<Long> leftSet = new HashSet<>();
        if (left != null)
        {
            leftSet.addAll(left);
        }
        Set<Long> rightSet = new HashSet<>();
        if (right != null)
        {
            rightSet.addAll(right);
        }
        return leftSet.equals(rightSet);
    }

    private void applyDept(BusCourse busCourse)
    {
        if (busCourse.getRoomId() != null)
        {
            BusRoom room = busRoomMapper.selectBusRoomByRoomId(busCourse.getRoomId());
            if (room != null && room.getDeptId() != null)
            {
                if (!isExternalSync(busCourse))
                {
                    dataScopeService.checkDeptInScope(room.getDeptId());
                }
                busCourse.setDeptId(room.getDeptId());
                return;
            }
        }
        if (isExternalSync(busCourse))
        {
            return;
        }
        busCourse.setDeptId(dataScopeService.deptForInsert(busCourse.getDeptId()));
    }

    private boolean isExternalSync(BusCourse busCourse)
    {
        return busCourse != null
            && (EXTERNAL_SYNC_USER.equals(busCourse.getCreateBy())
                || EXTERNAL_SYNC_USER.equals(busCourse.getUpdateBy()));
    }


    private void autoBindStudents(BusCourse busCourse)
    {
        if (busCourse == null || busCourse.getCourseId() == null)
        {
            return;
        }
        // 课程创建/变更后自动生成课程现场数据，保证终端和考勤有可读数据。
        if (isGroupMode(busCourse))
        {
            bindStudents(buildBind(busCourse));
            return;
        }
        boolean hasExplicitStudents = busCourse.getStudentIds() != null && !busCourse.getStudentIds().isEmpty();
        if (!hasExplicitStudents && busCourse.getClassId() == null)
        {
            return;
        }
        bindStudents(buildBind(busCourse));
    }

    private BusCourseStudentBind buildBind(BusCourse busCourse)
    {
        BusCourseStudentBind bind = new BusCourseStudentBind();
        bind.setCourseId(busCourse.getCourseId());
        bind.setClassId(busCourse.getClassId());
        bind.setStudentIds(busCourse.getStudentIds());
        return bind;
    }

    private void normalizeTeachMode(BusCourse busCourse)
    {
        if (busCourse == null)
        {
            return;
        }
        // 非 GROUP 模式统一按整班课处理，并清空历史兼容的 groupRoomConfig 文本。
        if (StringUtils.isBlank(busCourse.getTeachMode()))
        {
            busCourse.setTeachMode(TEACH_MODE_CLASS);
        }
        else
        {
            busCourse.setTeachMode(busCourse.getTeachMode().trim().toUpperCase());
        }
        if (!TEACH_MODE_GROUP.equals(busCourse.getTeachMode()))
        {
            busCourse.setTeachMode(TEACH_MODE_CLASS);
            busCourse.setGroupRoomConfig("");
        }
    }

    private boolean isGroupMode(BusCourse course)
    {
        return course != null && TEACH_MODE_GROUP.equalsIgnoreCase(course.getTeachMode());
    }

    private int bindGroupRoomStudents(BusCourse course)
    {
        if (course == null || course.getCourseId() == null || course.getClassId() == null)
        {
            return 0;
        }
        // 分组课绑定逻辑的权威来源是 bus_course_group_room，而不是课程主表字段。
        List<GroupRoomConfig> configs = loadGroupRoomConfigs(course);
        if (configs.isEmpty())
        {
            throw new ServiceException("分组上课尚未配置小组教室和老师，无法绑定学员");
        }
        Set<Long> candidateStudentIds = new LinkedHashSet<>();
        List<String> emptyGroups = new java.util.ArrayList<>();
        for (GroupRoomConfig config : configs)
        {
            if (config == null)
            {
                throw new ServiceException("分组配置包含空项，请检查课程分组数据");
            }
            Long groupId = resolveGroupId(course.getClassId(), config);
            if (groupId == null || config.getRoomId() == null || config.getTeacherId() == null)
            {
                throw new ServiceException("分组上课配置不完整，请检查小组、教室和老师是否都已选择");
            }
            List<Long> groupStudentIds = busCourseMapper.selectStudentIdsByClassAndGroupId(course.getClassId(), groupId);
            if (groupStudentIds == null || groupStudentIds.isEmpty())
            {
                emptyGroups.add(displayGroupName(config));
                continue;
            }
            candidateStudentIds.addAll(groupStudentIds);
        }
        if (!emptyGroups.isEmpty())
        {
            throw new ServiceException("以下分组当前没有学员，无法生成分组课程：" + String.join("、", emptyGroups));
        }
        if (candidateStudentIds.isEmpty())
        {
            throw new ServiceException("当前分组配置下没有可绑定的学员");
        }
        checkStudentTimeConflict(course.getCourseId(), new java.util.ArrayList<>(candidateStudentIds));
        int rows = 0;
        for (GroupRoomConfig config : configs)
        {
            Long groupId = resolveGroupId(course.getClassId(), config);
            if (config == null || groupId == null || config.getRoomId() == null)
            {
                throw new ServiceException("分组课程配置不完整：小组、教室、老师必须全部选择");
            }
            rows += busCourseMapper.insertCourseStudentsByGroupRoom(
                course.getCourseId(),
                course.getClassId(),
                groupId,
                config.getRoomId(),
                config.getTeacherId(),
                config.getTeacherName()
            );
        }
        if (rows <= 0)
        {
            throw new ServiceException("分组课程未生成任何学员绑定，请检查小组成员、教室座位和课程时间");
        }
        return rows;
    }
    private void syncCourseGroupRooms(BusCourse course)
    {
        if (course == null || course.getCourseId() == null)
        {
            return;
        }
        // 这里负责把前端提交的分组配置，正式落成 bus_course_group_room 关系记录。
        if (!isGroupMode(course))
        {
            busCourseMapper.deleteCourseGroupRoomsByCourseId(course.getCourseId());
            return;
        }
        List<GroupRoomConfig> configs = parseGroupRoomConfig(course.getGroupRoomConfig());
        if (configs.isEmpty())
        {
            throw new ServiceException("分组课程必须配置小组教室和老师，不能保存空配置");
        }
        List<BusCourseGroupRoom> rooms = new ArrayList<>();
        for (GroupRoomConfig config : configs)
        {
            if (config == null)
            {
                throw new ServiceException("分组课程配置包含空项，请检查前端提交的数据");
            }
            Long groupId = resolveGroupId(course.getClassId(), config);
            if (groupId == null || config.getRoomId() == null || config.getTeacherId() == null)
            {
                throw new ServiceException("分组课程配置不完整：小组、教室、老师必须全部选择");
            }
            BusCourseGroupRoom room = new BusCourseGroupRoom();
            room.setCourseId(course.getCourseId());
            room.setGroupId(groupId);
            room.setRoomId(config.getRoomId());
            room.setTeacherId(config.getTeacherId());
            rooms.add(room);
        }
        if (rooms.isEmpty())
        {
            throw new ServiceException("分组课程未生成任何有效的小组教室配置");
        }
        busCourseMapper.deleteCourseGroupRoomsByCourseId(course.getCourseId());
        busCourseMapper.insertCourseGroupRooms(rooms);
    }

    private String buildCurrentGroupRoomConfigJson(BusCourse course)
    {
        if (course == null || !isGroupMode(course))
        {
            return "[]";
        }
        return JSON.toJSONString(loadGroupRoomConfigs(course));
    }

    private void enrichCourseGroupRoomConfig(BusCourse course)
    {
        if (course != null && isGroupMode(course))
        {
            course.setGroupRoomConfig(buildCurrentGroupRoomConfigJson(course));
        }
    }

    private String normalizeGroupRoomConfigText(String text)
    {
        return JSON.toJSONString(parseGroupRoomConfig(text));
    }

    private List<GroupRoomConfig> loadGroupRoomConfigs(BusCourse course)
    {
        if (course == null || course.getCourseId() == null)
        {
            return java.util.Collections.emptyList();
        }
        List<BusCourseGroupRoom> rows = busCourseMapper.selectCourseGroupRooms(course.getCourseId());
        if (rows == null || rows.isEmpty())
        {
            return java.util.Collections.emptyList();
        }
        List<GroupRoomConfig> configs = new ArrayList<>();
        for (BusCourseGroupRoom row : rows)
        {
            GroupRoomConfig config = new GroupRoomConfig();
            config.setGroupId(row.getGroupId());
            config.setGroupCode(row.getGroupCode());
            config.setGroupName(row.getGroupName());
            config.setRoomId(row.getRoomId());
            config.setTeacherId(row.getTeacherId());
            config.setTeacherName(row.getTeacherName());
            configs.add(config);
        }
        return configs;
    }

    private String displayGroupName(GroupRoomConfig config)
    {
        if (config == null)
        {
            return "未命名分组";
        }
        if (StringUtils.isNotBlank(config.getGroupName()))
        {
            return config.getGroupName();
        }
        if (StringUtils.isNotBlank(config.getGroupCode()))
        {
            return "组" + config.getGroupCode();
        }
        return config.getGroupId() == null ? "未命名分组" : "groupId=" + config.getGroupId();
    }

    private Long resolveGroupId(Long classId, GroupRoomConfig config)
    {
        if (config == null)
        {
            return null;
        }
        if (config.getGroupId() != null)
        {
            return config.getGroupId();
        }
        if (classId != null && StringUtils.isNotBlank(config.getGroupCode()))
        {
            BusClassGroup group = busClassGroupMapper.selectBusClassGroupByClassAndCode(classId, config.getGroupCode());
            return group == null ? null : group.getGroupId();
        }
        return null;
    }

    private List<GroupRoomConfig> parseGroupRoomConfig(String text)
    {
        if (StringUtils.isBlank(text))
        {
            return java.util.Collections.emptyList();
        }
        try
        {
            return JSON.parseArray(text, GroupRoomConfig.class);
        }
        catch (Exception e)
        {
            return java.util.Collections.emptyList();
        }
    }

    public static class GroupRoomConfig
    {
        private Long groupId;
        private String groupCode;
        private String groupName;
        private Long roomId;
        private Long teacherId;
        private String teacherName;

        public Long getGroupId() { return groupId; }
        public void setGroupId(Long groupId) { this.groupId = groupId; }

        public String getGroupCode() { return groupCode; }
        public void setGroupCode(String groupCode) { this.groupCode = groupCode; }

        public String getGroupName() { return groupName; }
        public void setGroupName(String groupName) { this.groupName = groupName; }

        public Long getRoomId() { return roomId; }
        public void setRoomId(Long roomId) { this.roomId = roomId; }

        public Long getTeacherId() { return teacherId; }
        public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

        public String getTeacherName() { return teacherName; }
        public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
    }
}
