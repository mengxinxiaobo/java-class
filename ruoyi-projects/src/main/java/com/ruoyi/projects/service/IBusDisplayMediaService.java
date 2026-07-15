package com.ruoyi.projects.service;

import com.ruoyi.projects.domain.BusDisplayMedia;
import java.util.List;

public interface IBusDisplayMediaService
{
    BusDisplayMedia selectBusDisplayMediaByMediaId(Long mediaId);
    List<BusDisplayMedia> selectBusDisplayMediaList(BusDisplayMedia media);
    int insertBusDisplayMedia(BusDisplayMedia media);
    int updateBusDisplayMedia(BusDisplayMedia media);
    int deleteBusDisplayMediaByMediaIds(Long[] mediaIds);
}
