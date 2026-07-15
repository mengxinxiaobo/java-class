package com.ruoyi.projects.domain;

import java.util.List;

/**
 * Request body for switching one or more terminals between normal and media display modes.
 */
public class TerminalDisplayControlRequest
{
    private List<Long> terminalIds;
    private String displayMode;
    private Long playlistId;
    private Boolean lockTouch;

    public List<Long> getTerminalIds() { return terminalIds; }
    public void setTerminalIds(List<Long> terminalIds) { this.terminalIds = terminalIds; }
    public String getDisplayMode() { return displayMode; }
    public void setDisplayMode(String displayMode) { this.displayMode = displayMode; }
    public Long getPlaylistId() { return playlistId; }
    public void setPlaylistId(Long playlistId) { this.playlistId = playlistId; }
    public Boolean getLockTouch() { return lockTouch; }
    public void setLockTouch(Boolean lockTouch) { this.lockTouch = lockTouch; }
}
