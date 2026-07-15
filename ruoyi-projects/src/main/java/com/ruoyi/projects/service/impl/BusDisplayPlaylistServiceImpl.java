package com.ruoyi.projects.service.impl;

import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.projects.domain.BusDisplayPlaylist;
import com.ruoyi.projects.domain.BusDisplayPlaylistItem;
import com.ruoyi.projects.mapper.BusDisplayPlaylistItemMapper;
import com.ruoyi.projects.mapper.BusDisplayPlaylistMapper;
import com.ruoyi.projects.service.IBusDisplayPlaylistService;
import com.ruoyi.projects.service.ProjectDataScopeService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BusDisplayPlaylistServiceImpl implements IBusDisplayPlaylistService
{
    @Autowired
    private BusDisplayPlaylistMapper playlistMapper;

    @Autowired
    private BusDisplayPlaylistItemMapper itemMapper;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    @Override
    public BusDisplayPlaylist selectBusDisplayPlaylistByPlaylistId(Long playlistId)
    {
        BusDisplayPlaylist playlist = playlistMapper.selectBusDisplayPlaylistByPlaylistId(playlistId);
        if (playlist != null)
        {
            dataScopeService.checkDeptInScope(playlist.getDeptId());
            playlist.setItems(itemMapper.selectItemsByPlaylistId(playlistId));
        }
        return playlist;
    }

    @Override
    public List<BusDisplayPlaylist> selectBusDisplayPlaylistList(BusDisplayPlaylist playlist)
    {
        return playlistMapper.selectBusDisplayPlaylistList(playlist);
    }

    @Override
    @Transactional
    public int insertBusDisplayPlaylist(BusDisplayPlaylist playlist)
    {
        if (playlist.getPlaylistId() == null)
        {
            Long maxId = playlistMapper.selectMaxPlaylistId();
            playlist.setPlaylistId(maxId == null ? 1L : maxId + 1L);
        }
        normalize(playlist);
        playlist.setDeptId(dataScopeService.deptForInsert(playlist.getDeptId()));
        playlist.setCreateTime(DateUtils.getNowDate());
        int rows = playlistMapper.insertBusDisplayPlaylist(playlist);
        replaceItems(playlist);
        return rows;
    }

    @Override
    @Transactional
    public int updateBusDisplayPlaylist(BusDisplayPlaylist playlist)
    {
        BusDisplayPlaylist old = playlistMapper.selectBusDisplayPlaylistByPlaylistId(playlist.getPlaylistId());
        if (old != null)
        {
            dataScopeService.checkDeptInScope(old.getDeptId());
        }
        normalize(playlist);
        if (playlist.getDeptId() != null)
        {
            playlist.setDeptId(dataScopeService.deptForInsert(playlist.getDeptId()));
        }
        playlist.setUpdateTime(DateUtils.getNowDate());
        int rows = playlistMapper.updateBusDisplayPlaylist(playlist);
        replaceItems(playlist);
        return rows;
    }

    @Override
    @Transactional
    public int deleteBusDisplayPlaylistByPlaylistIds(Long[] playlistIds)
    {
        if (playlistIds != null)
        {
            for (Long playlistId : playlistIds)
            {
                BusDisplayPlaylist playlist = playlistMapper.selectBusDisplayPlaylistByPlaylistId(playlistId);
                if (playlist != null)
                {
                    dataScopeService.checkDeptInScope(playlist.getDeptId());
                    itemMapper.deleteItemsByPlaylistId(playlistId);
                }
            }
        }
        return playlistMapper.deleteBusDisplayPlaylistByPlaylistIds(playlistIds);
    }

    private void normalize(BusDisplayPlaylist playlist)
    {
        if (StringUtils.isEmpty(playlist.getStatus()))
        {
            playlist.setStatus("0");
        }
    }

    private void replaceItems(BusDisplayPlaylist playlist)
    {
        itemMapper.deleteItemsByPlaylistId(playlist.getPlaylistId());
        List<BusDisplayPlaylistItem> items = playlist.getItems();
        if (items == null)
        {
            return;
        }
        Long nextId = itemMapper.selectMaxItemId();
        long id = nextId == null ? 1L : nextId + 1L;
        int index = 0;
        for (BusDisplayPlaylistItem item : items)
        {
            if (item == null || item.getMediaId() == null)
            {
                continue;
            }
            item.setItemId(id++);
            item.setPlaylistId(playlist.getPlaylistId());
            if (item.getSortNo() == null)
            {
                item.setSortNo(index);
            }
            if (item.getDurationSec() == null)
            {
                item.setDurationSec(10);
            }
            itemMapper.insertBusDisplayPlaylistItem(item);
            index++;
        }
    }
}
