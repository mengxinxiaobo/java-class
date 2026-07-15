package com.ruoyi.projects.mapper;

import com.ruoyi.projects.domain.BusAppVersion;
import java.util.List;

public interface BusAppVersionMapper
{
    BusAppVersion selectBusAppVersionByVersionId(Long versionId);
    BusAppVersion selectBusAppVersionByVersionCode(Long versionCode);
    List<BusAppVersion> selectBusAppVersionList(BusAppVersion version);
    Long selectMaxVersionId();
    int insertBusAppVersion(BusAppVersion version);
    int updateBusAppVersion(BusAppVersion version);
    int deleteBusAppVersionByVersionId(Long versionId);
}

