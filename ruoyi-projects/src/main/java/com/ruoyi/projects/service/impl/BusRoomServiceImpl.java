package com.ruoyi.projects.service.impl;

import java.util.List;
import java.util.Map;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.projects.domain.BusRoom;
import com.ruoyi.projects.mapper.BusRoomMapper;
import com.ruoyi.projects.service.IBusRoomService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 闂備浇妗ㄩ悞锕傛偡閵夆晩鏁囬柤濮愬€楁稉宥夋煥濞戞ê顏柛?Service 濠电偞鍨堕幐濠氭嚌閻愵剚鍙忛柣鏃囨〃濞岊亪鏌涚仦鎯у毈婵℃煡浜堕弻? */
@Service
public class BusRoomServiceImpl implements IBusRoomService
{
    @Autowired
    private BusRoomMapper busRoomMapper;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Override
    public BusRoom selectBusRoomByRoomId(Long roomId)
    {
        return busRoomMapper.selectBusRoomByRoomId(roomId);
    }

    @Override
    public List<BusRoom> selectBusRoomList(BusRoom busRoom)
    {
        return busRoomMapper.selectBusRoomList(busRoom);
    }

    @Override
    public int insertBusRoom(BusRoom busRoom)
    {
        applySeatLayoutDefaults(busRoom);
        busRoom.setDeptId(dataScopeService.deptForInsert(busRoom.getDeptId()));
        busRoom.setCreateTime(DateUtils.getNowDate());
        return busRoomMapper.insertBusRoom(busRoom);
    }

    @Override
    public int updateBusRoom(BusRoom busRoom)
    {
        applySeatLayoutDefaults(busRoom);
        BusRoom old = busRoomMapper.selectBusRoomByRoomId(busRoom.getRoomId());
        if (old != null)
        {
            dataScopeService.checkDeptInScope(old.getDeptId());
        }
        if (busRoom.getDeptId() != null)
        {
            busRoom.setDeptId(dataScopeService.deptForInsert(busRoom.getDeptId()));
        }
        busRoom.setUpdateTime(DateUtils.getNowDate());
        return busRoomMapper.updateBusRoom(busRoom);
    }

    private void applySeatLayoutDefaults(BusRoom busRoom)
    {
        if (busRoom.getSeatLayoutType() == null || busRoom.getSeatLayoutType().trim().isEmpty())
        {
            busRoom.setSeatLayoutType("STANDARD");
        }

        if ("NONE".equalsIgnoreCase(busRoom.getSeatLayoutType()))
        {
            busRoom.setSeatLayoutName("无座位信息");
            busRoom.setSeatRows(0L);
            busRoom.setSeatColumns(0L);
            busRoom.setSeatGroupGapAfter("");
            return;
        }

        boolean large = "LARGE".equalsIgnoreCase(busRoom.getSeatLayoutType())
            || "COMPREHENSIVE".equalsIgnoreCase(busRoom.getSeatLayoutType());
        if (busRoom.getSeatRows() == null)
        {
            busRoom.setSeatRows(large ? 20L : 6L);
        }
        if (busRoom.getSeatColumns() == null)
        {
            busRoom.setSeatColumns(large ? 15L : 8L);
        }
        if (busRoom.getSeatLayoutName() == null || busRoom.getSeatLayoutName().trim().isEmpty())
        {
            busRoom.setSeatLayoutName(large ? "综合楼座位图" : "标准座位图");
        }
        if (large && (busRoom.getSeatGroupGapAfter() == null || busRoom.getSeatGroupGapAfter().trim().isEmpty()))
        {
            busRoom.setSeatGroupGapAfter("3,6,9,12");
        }
    }

    @Override
    public int deleteBusRoomByRoomIds(Long[] roomIds)
    {
        if (roomIds != null)
        {
            for (Long roomId : roomIds)
            {
                BusRoom room = busRoomMapper.selectBusRoomByRoomId(roomId);
                if (room != null)
                {
                    dataScopeService.checkDeptInScope(room.getDeptId());
                }
                ensureRoomCanBeDeleted(roomId);
            }
        }
        return busRoomMapper.deleteBusRoomByRoomIds(roomIds);
    }

    @Override
    public int deleteBusRoomByRoomId(Long roomId)
    {
        BusRoom room = busRoomMapper.selectBusRoomByRoomId(roomId);
        if (room != null)
        {
            dataScopeService.checkDeptInScope(room.getDeptId());
        }
        ensureRoomCanBeDeleted(roomId);
        return busRoomMapper.deleteBusRoomByRoomId(roomId);
    }

    private void ensureRoomCanBeDeleted(Long roomId)
    {
        if (roomId == null)
        {
            return;
        }
        List<Map<String, Object>> refs = busRoomMapper.selectCourseRoomReferences(roomId);
        if (refs == null || refs.isEmpty())
        {
            return;
        }
        StringBuilder message = new StringBuilder();
        message.append("教室[").append(roomId).append("]正在被课程引用，不能删除：");
        int limit = Math.min(refs.size(), 8);
        for (int i = 0; i < limit; i++)
        {
            Map<String, Object> ref = refs.get(i);
            if (i > 0)
            {
                message.append("、");
            }
            message.append(buildRoomReferenceLabel(ref));
        }
        if (refs.size() > limit)
        {
            message.append("等").append(refs.size()).append("条引用");
        }
        throw new ServiceException(message.toString());
    }

    private String buildRoomReferenceLabel(Map<String, Object> ref)
    {
        if (ref == null)
        {
            return "未知引用";
        }
        Object refType = ref.get("refType");
        Object courseId = ref.get("courseId");
        Object courseName = ref.get("courseName");
        Object teachMode = ref.get("teachMode");
        Object groupCode = ref.get("groupCode");
        Object groupName = ref.get("groupName");
        Object teacherName = ref.get("teacherName");
        StringBuilder text = new StringBuilder();
        text.append("课程");
        if (courseId != null)
        {
            text.append("[").append(courseId).append("]");
        }
        if (courseName != null)
        {
            text.append(courseName);
        }
        if (teachMode != null)
        {
            text.append("（").append(teachMode).append("）");
        }
        if (groupCode != null || groupName != null)
        {
            text.append(" 小组");
            if (groupCode != null)
            {
                text.append("[").append(groupCode).append("]");
            }
            if (groupName != null)
            {
                text.append(groupName);
            }
        }
        if (teacherName != null)
        {
            text.append(" 教师：").append(teacherName);
        }
        if (refType != null)
        {
            text.append(" {").append(refType).append("}");
        }
        return text.toString();
    }
}
