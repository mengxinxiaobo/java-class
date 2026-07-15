package com.ruoyi.projects.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Media file used by the terminal locked display mode.
 */
public class BusDisplayMedia extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long mediaId;
    private String mediaName;
    private String mediaType;
    private String fileUrl;
    private Long fileSize;
    private String sha256;
    private Integer durationSec;
    private String status;
    private Long deptId;

    public Long getMediaId() { return mediaId; }
    public void setMediaId(Long mediaId) { this.mediaId = mediaId; }
    public String getMediaName() { return mediaName; }
    public void setMediaName(String mediaName) { this.mediaName = mediaName; }
    public String getMediaType() { return mediaType; }
    public void setMediaType(String mediaType) { this.mediaType = mediaType; }
    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public String getSha256() { return sha256; }
    public void setSha256(String sha256) { this.sha256 = sha256; }
    public Integer getDurationSec() { return durationSec; }
    public void setDurationSec(Integer durationSec) { this.durationSec = durationSec; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }
}
