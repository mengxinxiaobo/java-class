package com.ruoyi.projects.service;

import com.ruoyi.projects.domain.BusDisplayPlaylist;
import java.util.List;

public interface IBusDisplayPlaylistService
{
    BusDisplayPlaylist selectBusDisplayPlaylistByPlaylistId(Long playlistId);
    List<BusDisplayPlaylist> selectBusDisplayPlaylistList(BusDisplayPlaylist playlist);
    int insertBusDisplayPlaylist(BusDisplayPlaylist playlist);
    int updateBusDisplayPlaylist(BusDisplayPlaylist playlist);
    int deleteBusDisplayPlaylistByPlaylistIds(Long[] playlistIds);
}
