package com.ruoyi.projects.controller;

import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.domain.BusDisplayMedia;
import com.ruoyi.projects.service.IBusDisplayMediaService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;
import javax.servlet.http.HttpServletResponse;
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

@RestController
@RequestMapping("/projects/displayMedia")
public class BusDisplayMediaController extends BaseController
{
    private static final long MAX_MEDIA_SIZE = 500L * 1024L * 1024L;
    private static final List<String> IMAGE_EXTENSIONS = Arrays.asList("jpg", "jpeg", "png", "webp", "bmp");
    private static final List<String> VIDEO_EXTENSIONS = Arrays.asList("mp4", "webm", "mov", "m4v", "3gp");

    @Autowired
    private IBusDisplayMediaService mediaService;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @PreAuthorize("@ss.hasPermi('projects:displayMedia:list')")
    @DataScope(deptAlias = "m")
    @GetMapping("/list")
    public TableDataInfo list(BusDisplayMedia media)
    {
        startPage();
        return getDataTable(mediaService.selectBusDisplayMediaList(media));
    }

    @PreAuthorize("@ss.hasPermi('projects:displayMedia:query')")
    @GetMapping("/{mediaId}")
    public AjaxResult getInfo(@PathVariable Long mediaId)
    {
        BusDisplayMedia media = mediaService.selectBusDisplayMediaByMediaId(mediaId);
        if (media != null)
        {
            dataScopeService.checkDeptInScope(media.getDeptId());
        }
        return success(media);
    }

    @PreAuthorize("@ss.hasPermi('projects:displayMedia:add')")
    @Log(title = "Display Media", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody BusDisplayMedia media)
    {
        media.setCreateBy(SecurityUtils.getUsername());
        return toAjax(mediaService.insertBusDisplayMedia(media));
    }

    @PreAuthorize("@ss.hasPermi('projects:displayMedia:edit')")
    @Log(title = "Display Media", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody BusDisplayMedia media)
    {
        media.setUpdateBy(SecurityUtils.getUsername());
        return toAjax(mediaService.updateBusDisplayMedia(media));
    }

    @PreAuthorize("@ss.hasPermi('projects:displayMedia:remove')")
    @Log(title = "Display Media", businessType = BusinessType.DELETE)
    @DeleteMapping("/{mediaIds}")
    public AjaxResult remove(@PathVariable Long[] mediaIds)
    {
        return toAjax(mediaService.deleteBusDisplayMediaByMediaIds(mediaIds));
    }

    @PreAuthorize("@ss.hasPermi('projects:displayMedia:add')")
    @Log(title = "Display Media Upload", businessType = BusinessType.IMPORT)
    @PostMapping("/upload")
    public AjaxResult upload(@RequestParam("file") MultipartFile file) throws Exception
    {
        String originalName = file.getOriginalFilename();
        String ext = originalName == null ? "" : FilenameUtils.getExtension(originalName).toLowerCase();
        String mediaType = IMAGE_EXTENSIONS.contains(ext) ? "IMAGE" : (VIDEO_EXTENSIONS.contains(ext) ? "VIDEO" : "");
        if (StringUtils.isEmpty(mediaType))
        {
            return AjaxResult.error("Only image and video files are supported");
        }
        if (file.isEmpty() || file.getSize() > MAX_MEDIA_SIZE)
        {
            return AjaxResult.error("Media file size cannot exceed 500 MB");
        }
        File directory = new File(RuoYiConfig.getProfile(), "display-media/" + DateUtils.dateTimeNow("yyyyMM"));
        if (!directory.exists() && !directory.mkdirs())
        {
            return AjaxResult.error("Cannot create display media directory");
        }
        String storedName = DateUtils.dateTimeNow("yyyyMMddHHmmssSSS") + "-" + Math.abs(originalName.hashCode()) + "." + ext;
        File target = new File(directory, storedName);
        try (InputStream input = file.getInputStream())
        {
            Files.copy(input, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        String relativeUrl = "/profile/display-media/" + DateUtils.dateTimeNow("yyyyMM") + "/" + storedName;
        AjaxResult result = AjaxResult.success("upload success");
        result.put("mediaName", originalName);
        result.put("mediaType", mediaType);
        result.put("fileUrl", relativeUrl);
        result.put("fileSize", target.length());
        result.put("sha256", sha256(target));
        result.put("durationSec", "VIDEO".equals(mediaType) ? 0 : 10);
        return result;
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
