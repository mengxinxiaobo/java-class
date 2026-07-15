package com.ruoyi.projects.controller;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.domain.BusRoom;
import com.ruoyi.projects.mapper.BusRoomMapper;
import com.ruoyi.projects.service.ExternalSignageHttpClient;
import com.ruoyi.projects.service.ExternalSignageProperties;
import com.ruoyi.projects.service.ExternalSignageDeptResolver;
import java.util.ArrayList;
import java.util.List;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/external")
public class ExternalClassroomSyncController
{
    private static final String EXTERNAL_ROOM_CODE_PREFIX = "EXT-";
    private static final String DEFAULT_ROOM_TYPE = "0";
    private static final String ENABLED_STATUS = "1";
    private static final String NO_SEAT_LAYOUT = "NONE";

    @Autowired
    private BusRoomMapper busRoomMapper;

    @Autowired
    private ExternalSignageDeptResolver deptResolver;

    @Autowired
    private ExternalSignageProperties signageProperties;

    @Autowired
    private ExternalSignageHttpClient signageHttpClient;

    @PreAuthorize("@ss.hasAnyPermi('projects:room:list,projects:room:add,projects:room:edit')")
    @GetMapping("/classroom/fetch")
    public AjaxResult fetchOnly(HttpServletRequest request)
    {
        List<ExternalClassroom> classrooms = fetchExternalClassrooms(request);
        List<BusRoom> normalizedRooms = normalizeRooms(classrooms);
        AjaxResult result = AjaxResult.success("fetch success");
        result.put("count", normalizedRooms.size());
        result.put("rows", normalizedRooms);
        return result;
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:room:add,projects:room:edit')")
    @PostMapping("/classroom/sync")
    @Transactional
    public AjaxResult sync(HttpServletRequest request)
    {
        List<ExternalClassroom> classrooms = fetchExternalClassrooms(request);
        return syncClassrooms(classrooms);
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:room:list,projects:room:add,projects:room:edit')")
    @PostMapping("/dev/classroom/preview")
    public AjaxResult previewFromBody(@RequestBody String responseText)
    {
        List<ExternalClassroom> classrooms = parseExternalClassrooms(responseText);
        List<BusRoom> normalizedRooms = normalizeRooms(classrooms);
        AjaxResult result = AjaxResult.success("preview success");
        result.put("count", normalizedRooms.size());
        result.put("rows", normalizedRooms);
        return result;
    }

    @PreAuthorize("@ss.hasAnyPermi('projects:room:add,projects:room:edit')")
    @PostMapping("/dev/classroom/import")
    @Transactional
    public AjaxResult importFromBody(@RequestBody String responseText)
    {
        List<ExternalClassroom> classrooms = parseExternalClassrooms(responseText);
        return syncClassrooms(classrooms);
    }

    private AjaxResult syncClassrooms(List<ExternalClassroom> classrooms)
    {
        int inserted = 0;
        int updated = 0;

        int skipped = 0;
        List<String> skippedItems = new ArrayList<>();
        List<Long> syncedClassroomIds = new ArrayList<>();

        for (ExternalClassroom classroom : classrooms)
        {
            try
            {
                if (classroom == null || classroom.getId() == null || StringUtils.isBlank(classroom.getName()))
                {
                    skipped++;
                    skippedItems.add(classroom == null ? "null classroom" : JSON.toJSONString(classroom));
                    continue;
                }

                Long targetDeptId = deptResolver.requiredMappedDeptByCampus(classroom.getCampus());
                BusRoom existing = findByExternalId(classroom.getId());
                BusRoom room = buildRoom(classroom, existing);
                if (existing == null)
                {
                    room.setDeptId(targetDeptId);
                    room.setCreateBy("external_sync");
                    room.setCreateTime(DateUtils.getNowDate());
                    inserted += busRoomMapper.insertBusRoom(room);
                }
                else
                {
                    room.setRoomId(existing.getRoomId());
                    room.setDeptId(targetDeptId);
                    room.setUpdateBy("external_sync");
                    room.setUpdateTime(DateUtils.getNowDate());
                    updated += busRoomMapper.updateBusRoom(room);
                }
                syncedClassroomIds.add(classroom.getId());
            }
            catch (Exception e)
            {
                skipped++;
                skippedItems.add(JSON.toJSONString(classroom) + " -> " + e.getMessage());
            }
        }

        AjaxResult result = AjaxResult.success("sync success");
        result.put("fetched", classrooms.size());
        result.put("inserted", inserted);
        result.put("updated", updated);
        result.put("skipped", skipped);
        result.put("skippedItems", skippedItems);
        result.put("classroomIds", syncedClassroomIds);
        return result;
    }

    private List<ExternalClassroom> fetchExternalClassrooms(HttpServletRequest request)
    {
        String responseText = signageHttpClient.get(
            StringUtils.defaultIfBlank(signageProperties.getClassroomUrl(),
                "http://localhost:81/dev-api/signageService/selectClassroom"),
            request.getHeader("External-Authorization"),
            "classroom");
        return parseExternalClassrooms(responseText);
    }

    private List<ExternalClassroom> parseExternalClassrooms(String responseText)
    {
        JSONObject response = JSONObject.parseObject(responseText);
        if (response == null)
        {
            throw new ServiceException("External classroom response is empty");
        }
        Integer code = response.getInteger("code");
        if (code == null || code != 200)
        {
            throw new ServiceException("External classroom api failed: " + response.getString("msg"));
        }
        JSONArray data = response.getJSONArray("data");
        if (data == null)
        {
            return new ArrayList<>();
        }
        return data.toJavaList(ExternalClassroom.class);
    }

    private List<BusRoom> normalizeRooms(List<ExternalClassroom> classrooms)
    {
        List<BusRoom> normalizedRooms = new ArrayList<>();
        if (classrooms == null)
        {
            return normalizedRooms;
        }
        for (ExternalClassroom classroom : classrooms)
        {
            if (classroom != null && classroom.getId() != null && StringUtils.isNotBlank(classroom.getName()))
            {
                normalizedRooms.add(buildRoom(classroom, null));
            }
        }
        return normalizedRooms;
    }


    private BusRoom findByExternalId(Long externalId)
    {
        BusRoom query = new BusRoom();
        query.setRoomCode(externalRoomCode(externalId));
        List<BusRoom> rooms = busRoomMapper.selectBusRoomList(query);
        if (rooms == null || rooms.isEmpty())
        {
            return null;
        }
        return rooms.get(0);
    }

    private BusRoom buildRoom(ExternalClassroom classroom, BusRoom existing)
    {
        BusRoom room = new BusRoom();
        if (StringUtils.isBlank(classroom.getName()))
        {
            throw new ServiceException("missing classroom name, classroomId=" + classroom.getId());
        }
        room.setRoomName(classroom.getName().trim());
        room.setRoomCode(externalRoomCode(classroom.getId()));
        room.setDepartment(classroom.getCampus());
        room.setCapacity(classroom.getCapacity() == null ? 0L : classroom.getCapacity());
        room.setRemark(buildRemark(classroom));
        if (existing == null)
        {
            room.setRoomType(DEFAULT_ROOM_TYPE);
            room.setSeatLayoutType(NO_SEAT_LAYOUT);
            room.setSeatLayoutName("External classroom");
            room.setSeatRows(0L);
            room.setSeatColumns(0L);
            room.setSeatGroupGapAfter("");
            room.setStatus(ENABLED_STATUS);
        }
        return room;
    }

    private String externalRoomCode(Long externalId)
    {
        return EXTERNAL_ROOM_CODE_PREFIX + externalId;
    }

    private String buildRemark(ExternalClassroom classroom)
    {
        StringBuilder remark = new StringBuilder();
        remark.append("externalId=").append(classroom.getId());
        remark.append(", outside=").append(defaultIfBlank(classroom.getOutside(), ""));
        remark.append(", category=").append(defaultIfBlank(classroom.getCategory(), ""));
        return remark.toString();
    }

    private String defaultIfBlank(String value, String defaultValue)
    {
        return StringUtils.isBlank(value) ? defaultValue : value.trim();
    }

    public static class ExternalClassroom
    {
        private Long id;
        private String name;
        private String campus;
        private String outside;
        private String category;
        private Long capacity;

        public Long getId()
        {
            return id;
        }

        public void setId(Long id)
        {
            this.id = id;
        }

        public String getName()
        {
            return name;
        }

        public void setName(String name)
        {
            this.name = name;
        }

        public String getCampus()
        {
            return campus;
        }

        public void setCampus(String campus)
        {
            this.campus = campus;
        }

        public String getOutside()
        {
            return outside;
        }

        public void setOutside(String outside)
        {
            this.outside = outside;
        }

        public String getCategory()
        {
            return category;
        }

        public void setCategory(String category)
        {
            this.category = category;
        }

        public Long getCapacity()
        {
            return capacity;
        }

        public void setCapacity(Long capacity)
        {
            this.capacity = capacity;
        }
    }
}
