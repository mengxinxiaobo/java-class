package com.ruoyi.projects.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.domain.BusAppUpdateTask;
import com.ruoyi.projects.domain.BusAppVersion;
import com.ruoyi.projects.domain.BusTerminal;
import com.ruoyi.projects.mapper.BusAppUpdateTaskMapper;
import com.ruoyi.projects.mapper.BusAppVersionMapper;
import com.ruoyi.projects.service.IBusAppVersionService;
import com.ruoyi.projects.service.IBusTerminalService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import com.ruoyi.projects.websocket.TerminalWebSocketHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class BusAppVersionServiceImpl implements IBusAppVersionService
{
    @Autowired
    private BusAppVersionMapper versionMapper;

    @Autowired
    private BusAppUpdateTaskMapper taskMapper;

    @Autowired
    private IBusTerminalService terminalService;

    @Autowired
    private TerminalWebSocketHandler webSocketHandler;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Override
    public BusAppVersion selectVersionById(Long versionId)
    {
        return versionMapper.selectBusAppVersionByVersionId(versionId);
    }

    @Override
    public List<BusAppVersion> selectVersionList(BusAppVersion version)
    {
        return versionMapper.selectBusAppVersionList(version);
    }

    @Override
    public int insertVersion(BusAppVersion version)
    {
        normalize(version);
        if (versionMapper.selectBusAppVersionByVersionCode(version.getVersionCode()) != null)
        {
            throw new IllegalArgumentException("版本编号已存在，请使用更大的版本编号");
        }
        Long maxId = versionMapper.selectMaxVersionId();
        version.setVersionId(maxId == null ? 1L : maxId + 1L);
        version.setCreateTime(DateUtils.getNowDate());
        return versionMapper.insertBusAppVersion(version);
    }

    @Override
    public int updateVersion(BusAppVersion version)
    {
        normalize(version);
        BusAppVersion duplicate = versionMapper.selectBusAppVersionByVersionCode(version.getVersionCode());
        if (duplicate != null && !duplicate.getVersionId().equals(version.getVersionId()))
        {
            throw new IllegalArgumentException("版本编号已存在，请使用更大的版本编号");
        }
        version.setUpdateTime(DateUtils.getNowDate());
        return versionMapper.updateBusAppVersion(version);
    }

    @Override
    public int deleteVersion(Long versionId)
    {
        return versionMapper.deleteBusAppVersionByVersionId(versionId);
    }

    @Override
    public AjaxResult pushVersion(Long versionId, Long terminalId)
    {
        BusAppVersion version = versionMapper.selectBusAppVersionByVersionId(versionId);
        if (version == null || !"1".equals(version.getPublishStatus()))
        {
            return AjaxResult.error("仅允许下发已发布的软件版本");
        }
        BusTerminal terminal = terminalService.selectBusTerminalByTerminalId(terminalId);
        if (terminal == null)
        {
            return AjaxResult.error("目标终端不存在");
        }
        dataScopeService.checkDeptInScope(terminal.getDeptId());
        if (terminal.getCurrentAppVersionCode() != null
            && version.getVersionCode().compareTo(terminal.getCurrentAppVersionCode()) <= 0)
        {
            return AjaxResult.error("目标版本必须高于终端当前版本");
        }

        BusAppUpdateTask task = new BusAppUpdateTask();
        Long maxTaskId = taskMapper.selectMaxTaskId();
        task.setTaskId(maxTaskId == null ? 1L : maxTaskId + 1L);
        task.setTerminalId(terminalId);
        task.setVersionId(versionId);
        task.setFromVersionCode(terminal.getCurrentAppVersionCode());
        task.setTargetVersionCode(version.getVersionCode());
        task.setTargetVersionName(version.getVersionName());
        task.setTaskStatus("CREATED");
        task.setDownloadProgress(0);
        task.setCommandTime(DateUtils.getNowDate());
        task.setCreateTime(DateUtils.getNowDate());
        taskMapper.insertBusAppUpdateTask(task);

        Map<String, Object> data = new HashMap<>();
        data.put("taskId", task.getTaskId());
        data.put("packageName", version.getPackageName());
        data.put("versionCode", version.getVersionCode());
        data.put("versionName", version.getVersionName());
        data.put("downloadUrl", version.getApkUrl());
        data.put("sha256", version.getSha256());
        data.put("fileSize", version.getFileSize());
        data.put("releaseNote", version.getReleaseNote());
        Map<String, Object> command = new HashMap<>();
        command.put("cmd", "UPDATE_APP");
        command.put("data", data);

        boolean pushed = webSocketHandler.sendToTerminalByTerminalId(terminalId, JSONObject.toJSONString(command));
        String status = pushed ? "PUSHED" : "OFFLINE";
        String message = pushed ? "升级命令已下发" : "终端离线，升级命令未下发";
        taskMapper.updateTaskStatus(task.getTaskId(), status, 0, message);
        AjaxResult result = pushed ? AjaxResult.success("升级命令已下发") : AjaxResult.error(message);
        result.put("taskId", task.getTaskId());
        return result;
    }

    @Override
    public AjaxResult pushVersions(Long versionId, List<Long> terminalIds)
    {
        if (terminalIds == null || terminalIds.isEmpty())
        {
            return AjaxResult.error("请选择至少一台目标终端");
        }
        BusAppVersion version = versionMapper.selectBusAppVersionByVersionId(versionId);
        if (version == null || !"1".equals(version.getPublishStatus()))
        {
            return AjaxResult.error("仅允许下发已发布的软件版本");
        }

        int pushedCount = 0;
        int failedCount = 0;
        LinkedHashSet<Long> uniqueTerminalIds = new LinkedHashSet<>(terminalIds);
        List<Map<String, Object>> dispatchResults = new ArrayList<>();
        for (Long terminalId : uniqueTerminalIds)
        {
            if (terminalId == null)
            {
                failedCount++;
                continue;
            }
            AjaxResult itemResult = pushVersion(versionId, terminalId);
            Map<String, Object> dispatchResult = new HashMap<>();
            dispatchResult.put("terminalId", terminalId);
            dispatchResult.put("success", itemResult.isSuccess());
            dispatchResult.put("message", itemResult.get("msg"));
            dispatchResults.add(dispatchResult);
            if (itemResult.isSuccess())
            {
                pushedCount++;
            }
            else
            {
                failedCount++;
            }
        }

        AjaxResult result = AjaxResult.success("批量下发完成，成功下发 " + pushedCount + " 台，未下发 " + failedCount + " 台");
        result.put("requestCount", uniqueTerminalIds.size());
        result.put("pushedCount", pushedCount);
        result.put("failedCount", failedCount);
        result.put("dispatchResults", dispatchResults);
        return result;
    }

    @Override
    public List<BusAppUpdateTask> selectTaskList(BusAppUpdateTask task)
    {
        return taskMapper.selectBusAppUpdateTaskList(task);
    }

    private void normalize(BusAppVersion version)
    {
        if (version.getVersionCode() == null || version.getVersionCode() <= 0)
        {
            throw new IllegalArgumentException("请输入有效的版本编号");
        }
        if (StringUtils.isEmpty(version.getVersionName()) || StringUtils.isEmpty(version.getApkUrl())
            || StringUtils.isEmpty(version.getSha256()))
        {
            throw new IllegalArgumentException("请填写版本名称并上传 APK 文件");
        }
        if (StringUtils.isEmpty(version.getAppName()))
        {
            version.setAppName("Electronic Doorplate");
        }
        version.setPackageName("com.test");
        if (StringUtils.isEmpty(version.getPublishStatus()))
        {
            version.setPublishStatus("0");
        }
    }
}
