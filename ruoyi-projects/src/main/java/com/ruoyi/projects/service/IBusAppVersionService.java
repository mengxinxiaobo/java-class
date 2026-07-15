package com.ruoyi.projects.service;

import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.projects.domain.BusAppUpdateTask;
import com.ruoyi.projects.domain.BusAppVersion;
import java.util.List;

public interface IBusAppVersionService
{
    BusAppVersion selectVersionById(Long versionId);
    List<BusAppVersion> selectVersionList(BusAppVersion version);
    int insertVersion(BusAppVersion version);
    int updateVersion(BusAppVersion version);
    int deleteVersion(Long versionId);
    AjaxResult pushVersion(Long versionId, Long terminalId);
    AjaxResult pushVersions(Long versionId, List<Long> terminalIds);
    List<BusAppUpdateTask> selectTaskList(BusAppUpdateTask task);
}
