package com.ruoyi.projects.service.impl;

import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.domain.BusScreenMedia;
import com.ruoyi.projects.mapper.BusScreenMediaMapper;
import com.ruoyi.projects.service.IBusScreenMediaService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import com.ruoyi.projects.websocket.TerminalWebSocketHandler;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Screen media resource service implementation.
 */
@Service
public class BusScreenMediaServiceImpl implements IBusScreenMediaService
{
    @Autowired
    private BusScreenMediaMapper busScreenMediaMapper;

    @Autowired
    private TerminalWebSocketHandler terminalWebSocketHandler;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Override
    public BusScreenMedia selectBusScreenMediaByMediaId(Long mediaId)
    {
        return busScreenMediaMapper.selectBusScreenMediaByMediaId(mediaId);
    }

    @Override
    public List<BusScreenMedia> selectBusScreenMediaList(BusScreenMedia busScreenMedia)
    {
        return busScreenMediaMapper.selectBusScreenMediaList(busScreenMedia);
    }

    @Override
    public int insertBusScreenMedia(BusScreenMedia busScreenMedia)
    {
        if (busScreenMedia.getMediaId() == null)
        {
            Long maxId = busScreenMediaMapper.selectMaxMediaId();
            busScreenMedia.setMediaId(maxId == null ? 1L : maxId + 1L);
        }
        normalize(busScreenMedia);
        if ("2".equals(busScreenMedia.getTargetType()))
        {
            dataScopeService.checkTerminalScope(busScreenMedia.getTargetTerminalId());
        }
        busScreenMedia.setDeptId(dataScopeService.deptForInsert(busScreenMedia.getDeptId()));
        busScreenMedia.setCreateTime(DateUtils.getNowDate());
        return busScreenMediaMapper.insertBusScreenMedia(busScreenMedia);
    }

    @Override
    public int updateBusScreenMedia(BusScreenMedia busScreenMedia)
    {
        normalize(busScreenMedia);
        BusScreenMedia old = busScreenMediaMapper.selectBusScreenMediaByMediaId(busScreenMedia.getMediaId());
        if (old != null)
        {
            dataScopeService.checkDeptInScope(old.getDeptId());
        }
        if ("2".equals(busScreenMedia.getTargetType()))
        {
            dataScopeService.checkTerminalScope(busScreenMedia.getTargetTerminalId());
        }
        if (busScreenMedia.getDeptId() != null)
        {
            busScreenMedia.setDeptId(dataScopeService.deptForInsert(busScreenMedia.getDeptId()));
        }
        busScreenMedia.setUpdateTime(DateUtils.getNowDate());
        return busScreenMediaMapper.updateBusScreenMedia(busScreenMedia);
    }

    @Override
    public int deleteBusScreenMediaByMediaIds(Long[] mediaIds)
    {
        if (mediaIds != null)
        {
            for (Long mediaId : mediaIds)
            {
                BusScreenMedia media = busScreenMediaMapper.selectBusScreenMediaByMediaId(mediaId);
                if (media != null)
                {
                    dataScopeService.checkDeptInScope(media.getDeptId());
                }
            }
        }
        return busScreenMediaMapper.deleteBusScreenMediaByMediaIds(mediaIds);
    }

    @Override
    public int deleteBusScreenMediaByMediaId(Long mediaId)
    {
        BusScreenMedia media = busScreenMediaMapper.selectBusScreenMediaByMediaId(mediaId);
        if (media != null)
        {
            dataScopeService.checkDeptInScope(media.getDeptId());
        }
        return busScreenMediaMapper.deleteBusScreenMediaByMediaId(mediaId);
    }

    @Override
    public AjaxResult pushMediaNow(String mediaType, Long targetTerminalId)
    {
        String normalizedType = normalizeMediaType(mediaType);
        int pushedCount;
        if (targetTerminalId != null)
        {
            dataScopeService.checkTerminalScope(targetTerminalId);
            boolean success = terminalWebSocketHandler.pushMediaToTerminalByTerminalId(targetTerminalId);
            if (!success)
            {
                return AjaxResult.error("推送失败：设备不在线或不存在");
            }
            pushedCount = 1;
        }
        else
        {
            pushedCount = terminalWebSocketHandler.pushMediaToOnlineTerminals(dataScopeService.restrictedDeptId());
            if (pushedCount <= 0)
            {
                return AjaxResult.error("推送失败：暂无在线终端");
            }
        }
        AjaxResult result = AjaxResult.success("推送成功");
        result.put("mediaType", normalizedType);
        result.put("pushedCount", pushedCount);
        return result;
    }

    private void normalize(BusScreenMedia busScreenMedia)
    {
        busScreenMedia.setMediaType(normalizeMediaType(busScreenMedia.getMediaType()));
        if (StringUtils.isEmpty(busScreenMedia.getTargetType()))
        {
            busScreenMedia.setTargetType("1");
        }
        if (!"2".equals(busScreenMedia.getTargetType()))
        {
            busScreenMedia.setTargetTerminalId(null);
        }
        if (busScreenMedia.getSortNo() == null)
        {
            busScreenMedia.setSortNo(0);
        }
        if (StringUtils.isEmpty(busScreenMedia.getStatus()))
        {
            busScreenMedia.setStatus("0");
        }
    }

    private String normalizeMediaType(String mediaType)
    {
        String value = StringUtils.isEmpty(mediaType) ? "SCENERY" : mediaType.trim().toUpperCase();
        return "NAVIGATION".equals(value) ? "NAVIGATION" : "SCENERY";
    }
}
