package com.ruoyi.projects.service.impl;

import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.domain.BusDisplayMedia;
import com.ruoyi.projects.mapper.BusDisplayMediaMapper;
import com.ruoyi.projects.service.IBusDisplayMediaService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class BusDisplayMediaServiceImpl implements IBusDisplayMediaService
{
    @Autowired
    private BusDisplayMediaMapper mediaMapper;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Override
    public BusDisplayMedia selectBusDisplayMediaByMediaId(Long mediaId)
    {
        return mediaMapper.selectBusDisplayMediaByMediaId(mediaId);
    }

    @Override
    public List<BusDisplayMedia> selectBusDisplayMediaList(BusDisplayMedia media)
    {
        return mediaMapper.selectBusDisplayMediaList(media);
    }

    @Override
    public int insertBusDisplayMedia(BusDisplayMedia media)
    {
        if (media.getMediaId() == null)
        {
            Long maxId = mediaMapper.selectMaxMediaId();
            media.setMediaId(maxId == null ? 1L : maxId + 1L);
        }
        normalize(media);
        media.setDeptId(dataScopeService.deptForInsert(media.getDeptId()));
        media.setCreateTime(DateUtils.getNowDate());
        return mediaMapper.insertBusDisplayMedia(media);
    }

    @Override
    public int updateBusDisplayMedia(BusDisplayMedia media)
    {
        BusDisplayMedia old = mediaMapper.selectBusDisplayMediaByMediaId(media.getMediaId());
        if (old != null)
        {
            dataScopeService.checkDeptInScope(old.getDeptId());
        }
        normalize(media);
        if (media.getDeptId() != null)
        {
            media.setDeptId(dataScopeService.deptForInsert(media.getDeptId()));
        }
        media.setUpdateTime(DateUtils.getNowDate());
        return mediaMapper.updateBusDisplayMedia(media);
    }

    @Override
    public int deleteBusDisplayMediaByMediaIds(Long[] mediaIds)
    {
        if (mediaIds != null)
        {
            for (Long mediaId : mediaIds)
            {
                BusDisplayMedia media = mediaMapper.selectBusDisplayMediaByMediaId(mediaId);
                if (media != null)
                {
                    dataScopeService.checkDeptInScope(media.getDeptId());
                }
            }
        }
        return mediaMapper.deleteBusDisplayMediaByMediaIds(mediaIds);
    }

    private void normalize(BusDisplayMedia media)
    {
        String type = StringUtils.isEmpty(media.getMediaType()) ? "IMAGE" : media.getMediaType().trim().toUpperCase();
        media.setMediaType("VIDEO".equals(type) ? "VIDEO" : "IMAGE");
        if (media.getDurationSec() == null || media.getDurationSec() <= 0)
        {
            media.setDurationSec("VIDEO".equals(media.getMediaType()) ? 0 : 10);
        }
        if (StringUtils.isEmpty(media.getStatus()))
        {
            media.setStatus("0");
        }
    }
}
