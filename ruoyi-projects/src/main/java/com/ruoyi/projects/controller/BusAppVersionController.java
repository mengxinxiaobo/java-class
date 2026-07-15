package com.ruoyi.projects.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.projects.domain.BusAppUpdateTask;
import com.ruoyi.projects.domain.BusAppVersion;
import com.ruoyi.projects.service.IBusAppVersionService;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.List;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Android application online upgrade management.
 */
@RestController
@RequestMapping("/projects/appUpdate")
public class BusAppVersionController extends BaseController
{
    private static final long MAX_APK_SIZE = 200L * 1024L * 1024L;

    @Autowired
    private IBusAppVersionService versionService;

    @PreAuthorize("@ss.hasPermi('projects:appUpdate:list')")
    @GetMapping("/version/list")
    public TableDataInfo list(BusAppVersion query)
    {
        startPage();
        return getDataTable(versionService.selectVersionList(query));
    }

    @PreAuthorize("@ss.hasPermi('projects:appUpdate:list')")
    @GetMapping("/version/{versionId}")
    public AjaxResult getInfo(@PathVariable Long versionId)
    {
        return success(versionService.selectVersionById(versionId));
    }

    @PreAuthorize("@ss.hasPermi('projects:appUpdate:add')")
    @Log(title = "Software Upgrade Version", businessType = BusinessType.INSERT)
    @PostMapping("/version")
    public AjaxResult add(@RequestBody BusAppVersion version)
    {
        version.setCreateBy(SecurityUtils.getUsername());
        return toAjax(versionService.insertVersion(version));
    }

    @PreAuthorize("@ss.hasPermi('projects:appUpdate:edit')")
    @Log(title = "Software Upgrade Version", businessType = BusinessType.UPDATE)
    @PutMapping("/version")
    public AjaxResult edit(@RequestBody BusAppVersion version)
    {
        version.setUpdateBy(SecurityUtils.getUsername());
        return toAjax(versionService.updateVersion(version));
    }

    @PreAuthorize("@ss.hasPermi('projects:appUpdate:remove')")
    @Log(title = "Software Upgrade Version", businessType = BusinessType.DELETE)
    @DeleteMapping("/version/{versionId}")
    public AjaxResult remove(@PathVariable Long versionId)
    {
        return toAjax(versionService.deleteVersion(versionId));
    }

    @PreAuthorize("@ss.hasPermi('projects:appUpdate:add')")
    @Log(title = "Software Upgrade APK", businessType = BusinessType.IMPORT)
    @PostMapping("/upload")
    public AjaxResult upload(@RequestParam("file") MultipartFile file) throws Exception
    {
        String originalName = file.getOriginalFilename();
        if (originalName == null || !"apk".equalsIgnoreCase(FilenameUtils.getExtension(originalName)))
        {
            return AjaxResult.error("仅允许上传 APK 文件");
        }
        if (file.isEmpty() || file.getSize() > MAX_APK_SIZE)
        {
            return AjaxResult.error("APK 文件大小不能超过 200 MB");
        }
        File directory = new File(RuoYiConfig.getProfile(), "app-updates");
        if (!directory.exists() && !directory.mkdirs())
        {
            return AjaxResult.error("无法创建 APK 存储目录");
        }
        String storedName = "doorplate-" + DateUtils.dateTimeNow("yyyyMMddHHmmss") + ".apk";
        File target = new File(directory, storedName);
        try (InputStream input = file.getInputStream())
        {
            Files.copy(input, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }

        AjaxResult result = AjaxResult.success("APK 上传成功");
        result.put("apkUrl", "/profile/app-updates/" + storedName);
        result.put("apkPath", target.getAbsolutePath());
        result.put("fileSize", target.length());
        result.put("sha256", sha256(target));
        result.put("originalFilename", originalName);
        return result;
    }

    @PreAuthorize("@ss.hasPermi('projects:appUpdate:push')")
    @Log(title = "Software Upgrade Dispatch", businessType = BusinessType.OTHER)
    @PostMapping("/version/{versionId}/push")
    public AjaxResult push(@PathVariable Long versionId, @RequestParam Long terminalId)
    {
        return versionService.pushVersion(versionId, terminalId);
    }

    @PreAuthorize("@ss.hasPermi('projects:appUpdate:push')")
    @Log(title = "Software Upgrade Batch Dispatch", businessType = BusinessType.OTHER)
    @PostMapping("/version/{versionId}/pushBatch")
    public AjaxResult pushBatch(@PathVariable Long versionId, @RequestBody List<Long> terminalIds)
    {
        return versionService.pushVersions(versionId, terminalIds);
    }

    @PreAuthorize("@ss.hasPermi('projects:appUpdate:list')")
    @DataScope(deptAlias = "t")
    @GetMapping("/task/list")
    public TableDataInfo tasks(BusAppUpdateTask query)
    {
        startPage();
        List<BusAppUpdateTask> tasks = versionService.selectTaskList(query);
        return getDataTable(tasks);
    }

    private String sha256(File file) throws Exception
    {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = new FileInputStream(file))
        {
            byte[] buffer = new byte[8192];
            int length;
            while ((length = input.read(buffer)) >= 0)
            {
                digest.update(buffer, 0, length);
            }
        }
        StringBuilder hex = new StringBuilder();
        for (byte value : digest.digest())
        {
            hex.append(String.format("%02x", value));
        }
        return hex.toString();
    }
}
