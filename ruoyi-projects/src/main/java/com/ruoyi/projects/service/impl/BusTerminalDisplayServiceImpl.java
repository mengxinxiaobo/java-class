package com.ruoyi.projects.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.domain.BusDisplayPlaylist;
import com.ruoyi.projects.domain.BusTerminalDisplayState;
import com.ruoyi.projects.domain.TerminalDisplayControlRequest;
import com.ruoyi.projects.mapper.BusDisplayPlaylistMapper;
import com.ruoyi.projects.mapper.BusTerminalDisplayStateMapper;
import com.ruoyi.projects.service.IBusTerminalDisplayService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import com.ruoyi.projects.websocket.TerminalWebSocketHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BusTerminalDisplayServiceImpl implements IBusTerminalDisplayService
{
    public static final String MODE_NORMAL = "NORMAL";
    public static final String MODE_MEDIA_LOCK = "MEDIA_LOCK";

    @Autowired
    private BusTerminalDisplayStateMapper stateMapper;

    @Autowired
    private BusDisplayPlaylistMapper playlistMapper;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Autowired
    @Lazy
    private TerminalWebSocketHandler terminalWebSocketHandler;

    @Override
    public List<BusTerminalDisplayState> selectStateList(BusTerminalDisplayState state)
    {
        return stateMapper.selectStateList(state);
    }

    @Override
    public BusTerminalDisplayState selectByTerminalId(Long terminalId)
    {
        dataScopeService.checkTerminalScope(terminalId);
        return stateMapper.selectByTerminalId(terminalId);
    }

    @Override
    @Transactional
    public AjaxResult switchDisplayMode(TerminalDisplayControlRequest request)
    {
        if (request == null || request.getTerminalIds() == null || request.getTerminalIds().isEmpty())
        {
            return AjaxResult.error("terminalIds is required");
        }
        String mode = normalizeMode(request.getDisplayMode());
        if (MODE_MEDIA_LOCK.equals(mode))
        {
            if (request.getPlaylistId() == null)
            {
                return AjaxResult.error("playlistId is required for MEDIA_LOCK");
            }
            BusDisplayPlaylist playlist = playlistMapper.selectBusDisplayPlaylistByPlaylistId(request.getPlaylistId());
            if (playlist == null)
            {
                return AjaxResult.error("playlist not found");
            }
            dataScopeService.checkDeptInScope(playlist.getDeptId());
        }

        int pushed = 0;
        for (Long terminalId : request.getTerminalIds())
        {
            if (terminalId == null)
            {
                continue;
            }
            dataScopeService.checkTerminalScope(terminalId);
            BusTerminalDisplayState state = new BusTerminalDisplayState();
            state.setTerminalId(terminalId);
            state.setDisplayMode(mode);
            state.setPlaylistId(MODE_MEDIA_LOCK.equals(mode) ? request.getPlaylistId() : null);
            state.setLockTouch(request.getLockTouch() == null ? Boolean.TRUE : request.getLockTouch());
            state.setVersion(stateMapper.selectNextVersion(terminalId));
            state.setUpdateBy(SecurityUtils.getUsername());
            state.setUpdateTime(DateUtils.getNowDate());
            if (stateMapper.selectByTerminalId(terminalId) == null)
            {
                stateMapper.insertState(state);
            }
            else
            {
                stateMapper.updateState(state);
            }
            if (terminalWebSocketHandler.pushDisplayModeToTerminal(terminalId))
            {
                pushed++;
            }
        }

        AjaxResult result = AjaxResult.success("display mode saved");
        result.put("pushedCount", pushed);
        result.put("totalCount", request.getTerminalIds().size());
        return result;
    }

    @Override
    public Map<String, Object> buildDisplayModeData(Long terminalId)
    {
        Map<String, Object> data = new HashMap<>();
        data.put("terminalId", terminalId);
        BusTerminalDisplayState state = terminalId == null ? null : stateMapper.selectByTerminalId(terminalId);
        if (state == null || StringUtils.isEmpty(state.getDisplayMode()))
        {
            data.put("displayMode", MODE_NORMAL);
            data.put("version", 0L);
            data.put("lockTouch", false);
            data.put("items", new ArrayList<>());
            return data;
        }
        data.put("displayMode", normalizeMode(state.getDisplayMode()));
        data.put("playlistId", state.getPlaylistId());
        data.put("playlistName", state.getPlaylistName());
        data.put("version", state.getVersion() == null ? 0L : state.getVersion());
        data.put("lockTouch", state.getLockTouch() == null ? Boolean.TRUE : state.getLockTouch());
        if (MODE_MEDIA_LOCK.equals(normalizeMode(state.getDisplayMode())) && state.getPlaylistId() != null)
        {
            data.put("items", stateMapper.selectPayloadItems(state.getPlaylistId()));
        }
        else
        {
            data.put("items", new ArrayList<>());
        }
        return data;
    }

    @Override
    public String buildDisplayModePayload(Long terminalId)
    {
        Map<String, Object> payload = new HashMap<>();
        payload.put("cmd", "SET_DISPLAY_MODE");
        payload.put("data", buildDisplayModeData(terminalId));
        payload.put("time", System.currentTimeMillis());
        return JSONObject.toJSONString(payload);
    }

    private String normalizeMode(String mode)
    {
        if (StringUtils.isEmpty(mode))
        {
            return MODE_NORMAL;
        }
        String value = mode.trim().toUpperCase();
        if (MODE_MEDIA_LOCK.equals(value) || MODE_NORMAL.equals(value))
        {
            return value;
        }
        throw new ServiceException("unsupported displayMode: " + mode);
    }
}
