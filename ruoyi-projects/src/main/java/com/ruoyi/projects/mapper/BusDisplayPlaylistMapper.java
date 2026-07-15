package com.ruoyi.projects.mapper;

import com.ruoyi.projects.domain.BusDisplayPlaylist;
import java.util.List;

public interface BusDisplayPlaylistMapper
{
    BusDisplayPlaylist selectBusDisplayPlaylistByPlaylistId(Long playlistId);
    List<BusDisplayPlaylist> selectBusDisplayPlaylistList(BusDisplayPlaylist playlist);
    int insertBusDisplayPlaylist(BusDisplayPlaylist playlist);
    int updateBusDisplayPlaylist(BusDisplayPlaylist playlist);
    int deleteBusDisplayPlaylistByPlaylistId(Long playlistId);
    int deleteBusDisplayPlaylistByPlaylistIds(Long[] playlistIds);
    Long selectMaxPlaylistId();
}
