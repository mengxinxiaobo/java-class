package com.ruoyi.projects.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import java.util.List;

/**
 * Ordered media playlist for locked terminal display.
 */
public class BusDisplayPlaylist extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long playlistId;
    private String playlistName;
    private String status;
    private Long deptId;
    private List<BusDisplayPlaylistItem> items;

    public Long getPlaylistId() { return playlistId; }
    public void setPlaylistId(Long playlistId) { this.playlistId = playlistId; }
    public String getPlaylistName() { return playlistName; }
    public void setPlaylistName(String playlistName) { this.playlistName = playlistName; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }
    public List<BusDisplayPlaylistItem> getItems() { return items; }
    public void setItems(List<BusDisplayPlaylistItem> items) { this.items = items; }
}
