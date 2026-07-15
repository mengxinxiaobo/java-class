package com.ruoyi.projects.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import java.util.Date;

/**
 * Current display mode assigned to a terminal.
 */
public class BusTerminalDisplayState extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long terminalId;
    private String displayMode;
    private Long playlistId;
    private Long version;
    private Boolean lockTouch;
    private Date updateTime;
    private String updateBy;

    private String playlistName;

    public Long getTerminalId() { return terminalId; }
    public void setTerminalId(Long terminalId) { this.terminalId = terminalId; }
    public String getDisplayMode() { return displayMode; }
    public void setDisplayMode(String displayMode) { this.displayMode = displayMode; }
    public Long getPlaylistId() { return playlistId; }
    public void setPlaylistId(Long playlistId) { this.playlistId = playlistId; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    public Boolean getLockTouch() { return lockTouch; }
    public void setLockTouch(Boolean lockTouch) { this.lockTouch = lockTouch; }
    @Override
    public Date getUpdateTime() { return updateTime; }
    @Override
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
    @Override
    public String getUpdateBy() { return updateBy; }
    @Override
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }
    public String getPlaylistName() { return playlistName; }
    public void setPlaylistName(String playlistName) { this.playlistName = playlistName; }
}
