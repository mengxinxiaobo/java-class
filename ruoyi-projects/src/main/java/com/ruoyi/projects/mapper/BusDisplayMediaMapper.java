package com.ruoyi.projects.mapper;

import com.ruoyi.projects.domain.BusDisplayMedia;
import java.util.List;

public interface BusDisplayMediaMapper
{
    BusDisplayMedia selectBusDisplayMediaByMediaId(Long mediaId);
    List<BusDisplayMedia> selectBusDisplayMediaList(BusDisplayMedia media);
    int insertBusDisplayMedia(BusDisplayMedia media);
    int updateBusDisplayMedia(BusDisplayMedia media);
    int deleteBusDisplayMediaByMediaId(Long mediaId);
    int deleteBusDisplayMediaByMediaIds(Long[] mediaIds);
    Long selectMaxMediaId();
}
