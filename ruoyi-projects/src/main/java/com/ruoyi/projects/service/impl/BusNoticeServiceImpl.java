package com.ruoyi.projects.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.domain.BusNotice;
import com.ruoyi.projects.domain.BusTerminal;
import com.ruoyi.projects.mapper.BusNoticeMapper;
import com.ruoyi.projects.service.IBusNoticeService;
import com.ruoyi.projects.service.IBusTerminalService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import com.ruoyi.projects.websocket.TerminalWebSocketHandler;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class BusNoticeServiceImpl implements IBusNoticeService
{
    @Autowired
    private BusNoticeMapper busNoticeMapper;

    @Autowired
    private IBusTerminalService busTerminalService;

    @Autowired
    private TerminalWebSocketHandler terminalWebSocketHandler;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Override
    public BusNotice selectBusNoticeByNoticeId(Long noticeId)
    {
        return busNoticeMapper.selectBusNoticeByNoticeId(noticeId);
    }

    @Override
    public List<BusNotice> selectBusNoticeList(BusNotice busNotice)
    {
        return busNoticeMapper.selectBusNoticeList(busNotice);
    }

    @Override
    public int insertBusNotice(BusNotice busNotice)
    {
        if (busNotice.getNoticeId() == null)
        {
            Long maxId = busNoticeMapper.selectMaxNoticeId();
            busNotice.setNoticeId(maxId == null ? 1L : maxId + 1L);
        }
        if (StringUtils.isEmpty(busNotice.getTargetType()))
        {
            busNotice.setTargetType("1");
        }
        if (StringUtils.isEmpty(busNotice.getStatus()))
        {
            busNotice.setStatus("0");
        }
        if (StringUtils.isEmpty(busNotice.getIsPushed()))
        {
            busNotice.setIsPushed("0");
        }
        if ("2".equals(busNotice.getTargetType()))
        {
            dataScopeService.checkTerminalScope(busNotice.getTargetTerminalId());
        }
        busNotice.setDeptId(dataScopeService.deptForInsert(busNotice.getDeptId()));
        busNotice.setCreateTime(DateUtils.getNowDate());
        return busNoticeMapper.insertBusNotice(busNotice);
    }

    @Override
    public int updateBusNotice(BusNotice busNotice)
    {
        BusNotice old = busNoticeMapper.selectBusNoticeByNoticeId(busNotice.getNoticeId());
        if (old != null)
        {
            dataScopeService.checkDeptInScope(old.getDeptId());
        }
        if ("2".equals(busNotice.getTargetType()))
        {
            dataScopeService.checkTerminalScope(busNotice.getTargetTerminalId());
        }
        if (busNotice.getDeptId() != null)
        {
            busNotice.setDeptId(dataScopeService.deptForInsert(busNotice.getDeptId()));
        }
        busNotice.setUpdateTime(DateUtils.getNowDate());
        return busNoticeMapper.updateBusNotice(busNotice);
    }

    @Override
    public int deleteBusNoticeByNoticeIds(Long[] noticeIds)
    {
        if (noticeIds != null)
        {
            for (Long noticeId : noticeIds)
            {
                BusNotice notice = busNoticeMapper.selectBusNoticeByNoticeId(noticeId);
                if (notice != null)
                {
                    dataScopeService.checkDeptInScope(notice.getDeptId());
                }
            }
        }
        return busNoticeMapper.deleteBusNoticeByNoticeIds(noticeIds);
    }

    @Override
    public int deleteBusNoticeByNoticeId(Long noticeId)
    {
        BusNotice notice = busNoticeMapper.selectBusNoticeByNoticeId(noticeId);
        if (notice != null)
        {
            dataScopeService.checkDeptInScope(notice.getDeptId());
        }
        return busNoticeMapper.deleteBusNoticeByNoticeId(noticeId);
    }

    @Override
    public AjaxResult pushNoticeNow(Long noticeId)
    {
        BusNotice notice = busNoticeMapper.selectBusNoticeByNoticeId(noticeId);
        if (notice == null)
        {
            return AjaxResult.error("Notice not found");
        }
        if ("1".equals(notice.getStatus()))
        {
            return AjaxResult.error("Notice disabled");
        }
        dataScopeService.checkDeptInScope(notice.getDeptId());

        Date publishTime = new Date();
        notice.setUpdateTime(publishTime);
        String json = buildNoticePayload(notice, publishTime);
        int pushedCount;
        String pushResult;

        if ("2".equals(notice.getTargetType()))
        {
            if (notice.getTargetTerminalId() == null)
            {
                return AjaxResult.error("Please select target terminal");
            }
            dataScopeService.checkTerminalScope(notice.getTargetTerminalId());
            BusTerminal terminal = busTerminalService.selectBusTerminalByTerminalId(notice.getTargetTerminalId());
            if (terminal == null)
            {
                return AjaxResult.error("Target terminal not found");
            }
            boolean success = terminalWebSocketHandler.sendToTerminalByTerminalId(notice.getTargetTerminalId(), json);
            if (!success && StringUtils.isNotEmpty(terminal.getMacAddress()))
            {
                success = terminalWebSocketHandler.sendToTerminal(terminal.getMacAddress(), json);
            }
            if (!success)
            {
                pushResult = "Device offline or publish failed";
                busNoticeMapper.updatePushResult(notice.getNoticeId(), "0", publishTime, pushResult);
                return AjaxResult.error("Publish failed: " + pushResult);
            }
            pushedCount = 1;
            pushResult = "Published to terminal: " + notice.getTargetTerminalId();
        }
        else
        {
            pushedCount = terminalWebSocketHandler.broadcast(json, dataScopeService.restrictedDeptId());
            if (pushedCount <= 0)
            {
                pushResult = "No online terminals";
                busNoticeMapper.updatePushResult(notice.getNoticeId(), "0", publishTime, pushResult);
                return AjaxResult.error("Publish failed: " + pushResult);
            }
            pushResult = "Publish success, online terminals: " + pushedCount;
        }

        busNoticeMapper.updatePushResult(notice.getNoticeId(), "1", publishTime, pushResult);
        Map<String, Object> result = new HashMap<>();
        result.put("noticeId", notice.getNoticeId());
        result.put("pushedCount", pushedCount);
        result.put("pushResult", pushResult);
        return AjaxResult.success("Publish success", result);
    }

    private String buildNoticePayload(BusNotice notice, Date publishTime)
    {
        List<BusNotice> notices = notice.getTargetTerminalId() == null
            ? java.util.Collections.singletonList(notice)
            : busNoticeMapper.selectActiveNoticeList(notice.getTargetTerminalId(), 10);
        Map<String, Object> data = noticeToMap(notice);
        data.put("publishTime", publishTime);

        List<Map<String, Object>> noticeList = noticesToMaps(notices);
        Object noticeId = data.get("noticeId");
        for (Map<String, Object> item : noticeList)
        {
            if (noticeId != null && noticeId.equals(item.get("noticeId")))
            {
                item.put("publishTime", publishTime);
                item.put("updateTime", publishTime);
            }
        }
        data.put("notices", noticeList);

        Map<String, Object> payload = new HashMap<>();
        payload.put("cmd", "UPDATE_NOTICE");
        payload.put("time", System.currentTimeMillis());
        payload.put("data", data);
        return JSONObject.toJSONString(payload);
    }

    private List<Map<String, Object>> noticesToMaps(List<BusNotice> notices)
    {
        List<Map<String, Object>> result = new ArrayList<>();
        if (notices == null)
        {
            return result;
        }
        for (BusNotice item : notices)
        {
            result.add(noticeToMap(item));
        }
        return result;
    }

    private Map<String, Object> noticeToMap(BusNotice notice)
    {
        Map<String, Object> data = new HashMap<>();
        data.put("noticeId", notice.getNoticeId());
        data.put("noticeTitle", notice.getNoticeTitle());
        data.put("noticeContent", notice.getNoticeContent());
        data.put("noticeType", notice.getNoticeType());
        data.put("targetType", notice.getTargetType());
        data.put("targetTerminalId", notice.getTargetTerminalId());
        data.put("imageUrl", notice.getImageUrl());
        data.put("remark", notice.getRemark());
        data.put("createTime", notice.getCreateTime());
        data.put("updateTime", notice.getUpdateTime());
        return data;
    }
}
