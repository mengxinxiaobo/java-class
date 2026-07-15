package com.ruoyi.projects.service;

import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.projects.domain.BusScreenMedia;
import java.util.List;

/**
 * Screen media resource service.
 */
public interface IBusScreenMediaService
{
    BusScreenMedia selectBusScreenMediaByMediaId(Long mediaId);

    List<BusScreenMedia> selectBusScreenMediaList(BusScreenMedia busScreenMedia);

    int insertBusScreenMedia(BusScreenMedia busScreenMedia);

    int updateBusScreenMedia(BusScreenMedia busScreenMedia);

    int deleteBusScreenMediaByMediaIds(Long[] mediaIds);

    int deleteBusScreenMediaByMediaId(Long mediaId);

    AjaxResult pushMediaNow(String mediaType, Long targetTerminalId);
}
