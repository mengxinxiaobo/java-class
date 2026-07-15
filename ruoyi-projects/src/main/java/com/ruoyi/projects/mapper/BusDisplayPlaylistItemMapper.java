package com.ruoyi.projects.mapper;

import com.ruoyi.projects.domain.BusDisplayPlaylistItem;
import java.util.List;

public interface BusDisplayPlaylistItemMapper
{
    List<BusDisplayPlaylistItem> selectItemsByPlaylistId(Long playlistId);
    int insertBusDisplayPlaylistItem(BusDisplayPlaylistItem item);
    int deleteItemsByPlaylistId(Long playlistId);
    Long selectMaxItemId();
}
