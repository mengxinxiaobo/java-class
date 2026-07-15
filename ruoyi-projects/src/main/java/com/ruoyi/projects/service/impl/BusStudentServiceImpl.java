package com.ruoyi.projects.service.impl;

import java.util.List;
import java.util.Map;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.domain.BusClassGroup;
import com.ruoyi.projects.domain.BusStudent;
import com.ruoyi.projects.mapper.BusClassGroupMapper;
import com.ruoyi.projects.mapper.BusCourseMapper;
import com.ruoyi.projects.mapper.BusStudentMapper;
import com.ruoyi.projects.service.IBusCourseService;
import com.ruoyi.projects.service.IBusStudentService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import com.ruoyi.projects.util.SeatPositionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
/**
 * 学员主数据业务实现。
 *
 * 该类是“学员当前状态”与“课程现场快照”之间的关键桥梁：
 * 1. 维护学员当前班级、小组、座位；
 * 2. 校验小组是否属于当前班级；
 * 3. 当学员变化时，刷新受影响课程的课程学员快照和考勤；
 * 4. 兼容处理手工维护的 card_number 与正式卡绑定关系。
 */
public class BusStudentServiceImpl implements IBusStudentService
{
    @Autowired
    private BusStudentMapper busStudentMapper;

    @Autowired
    private BusClassGroupMapper busClassGroupMapper;

    @Autowired
    private BusCourseMapper busCourseMapper;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private IBusCourseService busCourseService;

    @Override
    public BusStudent selectBusStudentByStudentId(Long studentId)
    {
        return busStudentMapper.selectBusStudentByStudentId(studentId);
    }

    @Override
    public List<BusStudent> selectBusStudentList(BusStudent busStudent)
    {
        return busStudentMapper.selectBusStudentList(busStudent);
    }

    @Override
    @Transactional
    public int insertBusStudent(BusStudent busStudent)
    {
        // 插入学员时，先规范主数据，再补建与课程相关的派生数据。
        busStudent.setDeptId(dataScopeService.deptForInsert(busStudent.getDeptId()));
        applyClassGroupRelation(busStudent);
        normalizeSeatPosition(busStudent);
        busStudent.setCreateTime(DateUtils.getNowDate());
        int rows = busStudentMapper.insertBusStudent(busStudent);
        rebuildAffectedGroupCourses(null, busStudent);
        syncManualCardBinding(busStudent);
        return rows;
    }

    @Override
    @Transactional
    public int updateBusStudent(BusStudent busStudent)
    {
        // 更新学员时，核心点不是只改 bus_student，而是同步刷新课程快照与考勤座位。
        BusStudent old = busStudentMapper.selectBusStudentByStudentId(busStudent.getStudentId());
        if (old != null)
        {
            dataScopeService.checkDeptInScope(old.getDeptId());
            if (busStudent.getSeatNumber() == null)
            {
                busStudent.setSeatNumber(old.getSeatNumber());
            }
        }
        if (busStudent.getDeptId() != null)
        {
            busStudent.setDeptId(dataScopeService.deptForInsert(busStudent.getDeptId()));
        }
        applyClassGroupRelation(busStudent);
        normalizeSeatPosition(busStudent);
        busStudent.setUpdateTime(DateUtils.getNowDate());
        int rows = busStudentMapper.updateBusStudent(busStudent);
        refreshStudentCourseBindings(old, busStudent);
        rebuildAffectedGroupCourses(old, busStudent);
        syncManualCardBinding(busStudent);
        return rows;
    }

    private void normalizeSeatPosition(BusStudent busStudent)
    {
        if (busStudent == null)
        {
            return;
        }
        // 座位坐标用于布局定位，seatNumber 用于真实显示；两者通过工具类统一规范。
        SeatPositionUtils.SeatPosition seatPosition = SeatPositionUtils.normalizeSeatPosition(
            busStudent.getSeatRow(),
            busStudent.getSeatCol(),
            busStudent.getSeatNumber());
        busStudent.setSeatRow(seatPosition.getSeatRow());
        busStudent.setSeatCol(seatPosition.getSeatCol());
        busStudent.setSeatNumber(seatPosition.getSeatNumber());
    }

    @Override
    @Transactional
    public int deleteBusStudentByStudentIds(Long[] studentIds)
    {
        if (studentIds != null)
        {
            for (Long studentId : studentIds)
            {
                BusStudent s = busStudentMapper.selectBusStudentByStudentId(studentId);
                if (s != null)
                {
                    dataScopeService.checkDeptInScope(s.getDeptId());
                }
            }
        }
        cleanupStudentCourseData(studentIds);
        return busStudentMapper.deleteBusStudentByStudentIds(studentIds);
    }

    @Override
    @Transactional
    public int deleteBusStudentByStudentId(Long studentId)
    {
        BusStudent s = busStudentMapper.selectBusStudentByStudentId(studentId);
        if (s != null)
        {
            dataScopeService.checkDeptInScope(s.getDeptId());
        }
        cleanupStudentCourseData(new Long[] { studentId });
        return busStudentMapper.deleteBusStudentByStudentId(studentId);
    }

    @Override
    public List<Map<String, Object>> selectGroupOptionsByClassId(Long classId)
    {
        return busStudentMapper.selectGroupOptionsByClassId(classId);
    }

    private void applyClassGroupRelation(BusStudent busStudent)
    {
        // 学员小组不能脱离班级单独存在，必须校验 group_id/group_code 是否属于当前 class_id。
        boolean hasGroupId = busStudent.getGroupId() != null;
        boolean hasGroupCode = busStudent.getGroupCode() != null && !busStudent.getGroupCode().trim().isEmpty();
        if (!hasGroupId && !hasGroupCode)
        {
            return;
        }
        if (busStudent.getClassId() == null)
        {
            throw new ServiceException("选择小组时必须同时选择班级");
        }

        BusClassGroup group = hasGroupId
                ? busClassGroupMapper.selectBusClassGroupByGroupId(busStudent.getGroupId())
                : busClassGroupMapper.selectBusClassGroupByClassAndCode(busStudent.getClassId(), busStudent.getGroupCode());
        if (group == null)
        {
            throw new ServiceException("所选小组不存在");
        }
        dataScopeService.checkDeptInScope(group.getDeptId());
        if (!busStudent.getClassId().equals(group.getClassId()))
        {
            throw new ServiceException("所选小组不属于当前班级");
        }
        busStudent.setGroupId(group.getGroupId());
    }

    private void cleanupStudentCourseData(Long[] studentIds)
    {
        if (studentIds == null || studentIds.length == 0)
        {
            return;
        }
        // 学员删除前，先按依赖顺序清理考勤，再清理课程学员快照。
        busCourseMapper.deleteAttendanceByStudentIds(studentIds);
        busCourseMapper.deleteCourseStudentsByStudentIds(studentIds);
    }

    private void refreshStudentCourseBindings(BusStudent oldStudent, BusStudent newStudent)
    {
        if (newStudent == null || newStudent.getStudentId() == null)
        {
            return;
        }
        // 仅当班级/小组/座位变化时，才需要刷新课程快照与考勤，避免无意义重建。
        boolean classChanged = oldStudent != null && !java.util.Objects.equals(oldStudent.getClassId(), newStudent.getClassId());
        boolean groupChanged = oldStudent != null && !java.util.Objects.equals(oldStudent.getGroupId(), newStudent.getGroupId());
        boolean seatChanged = oldStudent != null
            && (!java.util.Objects.equals(oldStudent.getSeatRow(), newStudent.getSeatRow())
            || !java.util.Objects.equals(oldStudent.getSeatCol(), newStudent.getSeatCol())
            || !java.util.Objects.equals(oldStudent.getSeatNumber(), newStudent.getSeatNumber()));

        if (classChanged || groupChanged)
        {
            // 分组变化时，先删除待处理的分组课派生数据，再按新小组重新展开。
            busCourseMapper.deletePendingGroupAttendanceByStudentId(newStudent.getStudentId());
            busCourseMapper.deletePendingGroupCourseStudentsByStudentId(newStudent.getStudentId());
            if (newStudent.getClassId() != null && newStudent.getGroupId() != null)
            {
                busCourseMapper.insertCourseStudentsForNewGroupStudent(newStudent.getStudentId());
            }
        }

        if (classChanged || groupChanged || seatChanged)
        {
            // 课程学员快照是终端展示和考勤依据，因此修改主数据后要同步更新对应快照。
            busCourseMapper.updateCourseStudentSnapshotFromStudent(newStudent.getStudentId());
            busCourseMapper.updateAttendanceSeatFromCourseStudentByStudentId(newStudent.getStudentId());
        }
    }

    private void rebuildAffectedGroupCourses(BusStudent oldStudent, BusStudent newStudent)
    {
        // 对于分组课程，班级内任一学员的小组变化都可能影响课程展开结果。
        java.util.Set<Long> classIds = new java.util.LinkedHashSet<>();
        boolean oldHasGroup = oldStudent != null && oldStudent.getClassId() != null && oldStudent.getGroupId() != null;
        boolean newHasGroup = newStudent != null && newStudent.getClassId() != null && newStudent.getGroupId() != null;
        if (oldHasGroup)
        {
            classIds.add(oldStudent.getClassId());
        }
        if (newHasGroup)
        {
            classIds.add(newStudent.getClassId());
        }
        for (Long classId : classIds)
        {
            busCourseService.rebuildActiveGroupCoursesByClassId(classId);
        }
    }

    private void syncManualCardBinding(BusStudent busStudent)
    {
        if (busStudent == null || busStudent.getStudentId() == null || busStudent.getCardNumber() == null)
        {
            return;
        }
        // card_number 只是兼容入口，正式关系仍落在 bus_card / bus_student_card_rel。

        String physicalCode = busStudent.getCardNumber().trim();
        if (StringUtils.isBlank(physicalCode))
        {
            jdbcTemplate.update(
                "update bus_student_card_rel set bind_status = '0', unbind_time = coalesce(unbind_time, ?), update_by = ?, update_time = ?, remark = ? where student_id = ? and bind_status = '1'",
                DateUtils.getNowDate(),
                "manual_student_update",
                DateUtils.getNowDate(),
                "disabled by manual empty card number",
                busStudent.getStudentId());
            return;
        }

        Long cardId = queryLong("select card_id from bus_card where physical_code = ? limit 1", physicalCode);
        if (cardId == null)
        {
            jdbcTemplate.update(
                "insert into bus_card (physical_code, status, source, create_by, create_time, remark) values (?, '1', ?, ?, ?, ?)",
                physicalCode,
                "manual",
                "manual_student_update",
                DateUtils.getNowDate(),
                "created by manual student card update");
            cardId = queryLong("select card_id from bus_card where physical_code = ? limit 1", physicalCode);
        }

        Long boundStudentId = queryLong(
            "select student_id from bus_student_card_rel where card_id = ? and bind_status = '1' limit 1",
            cardId);
        if (boundStudentId != null && !boundStudentId.equals(busStudent.getStudentId()))
        {
            throw new ServiceException("卡号已绑定其他学员，cardNumber=" + physicalCode
                + "，existingStudentId=" + boundStudentId
                + "，targetStudentId=" + busStudent.getStudentId());
        }

        Long activeCardId = queryLong(
            "select card_id from bus_student_card_rel where student_id = ? and bind_status = '1' limit 1",
            busStudent.getStudentId());
        if (activeCardId != null && !activeCardId.equals(cardId))
        {
            jdbcTemplate.update(
                "update bus_student_card_rel set bind_status = '0', unbind_time = coalesce(unbind_time, ?), update_by = ?, update_time = ?, remark = ? where student_id = ? and bind_status = '1'",
                DateUtils.getNowDate(),
                "manual_student_update",
                DateUtils.getNowDate(),
                "disabled by manual card replacement",
                busStudent.getStudentId());
        }

        Long relId = queryLong(
            "select rel_id from bus_student_card_rel where student_id = ? and card_id = ? limit 1",
            busStudent.getStudentId(),
            cardId);
        if (relId == null)
        {
            jdbcTemplate.update(
                "insert into bus_student_card_rel (student_id, card_id, bind_status, bind_time, source, create_by, create_time, remark) values (?, ?, '1', ?, ?, ?, ?, ?)",
                busStudent.getStudentId(),
                cardId,
                DateUtils.getNowDate(),
                "manual",
                "manual_student_update",
                DateUtils.getNowDate(),
                "created by manual student card update");
        }
        else
        {
            jdbcTemplate.update(
                "update bus_student_card_rel set bind_status = '1', unbind_time = null, source = ?, update_by = ?, update_time = ?, remark = ? where rel_id = ?",
                "manual",
                "manual_student_update",
                DateUtils.getNowDate(),
                "enabled by manual student card update",
                relId);
        }
    }

    private Long queryLong(String sql, Object... args)
    {
        try
        {
            return jdbcTemplate.queryForObject(sql, Long.class, args);
        }
        catch (EmptyResultDataAccessException e)
        {
            return null;
        }
    }
}
