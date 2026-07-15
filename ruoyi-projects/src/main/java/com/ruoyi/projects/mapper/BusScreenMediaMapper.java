package com.ruoyi.projects.mapper;

import com.ruoyi.projects.domain.BusScreenMedia;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

/**
 * Screen media resource mapper.
 */
public interface BusScreenMediaMapper
{
    BusScreenMedia selectBusScreenMediaByMediaId(Long mediaId);

    List<BusScreenMedia> selectBusScreenMediaList(BusScreenMedia busScreenMedia);

    int insertBusScreenMedia(BusScreenMedia busScreenMedia);

    int updateBusScreenMedia(BusScreenMedia busScreenMedia);

    int deleteBusScreenMediaByMediaId(Long mediaId);

    int deleteBusScreenMediaByMediaIds(Long[] mediaIds);

    Long selectMaxMediaId();

    List<Map<String, Object>> selectActiveMediaForTerminal(@Param("terminalId") Long terminalId,
        @Param("mediaType") String mediaType);
}
