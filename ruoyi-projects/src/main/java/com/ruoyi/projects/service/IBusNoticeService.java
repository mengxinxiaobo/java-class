package com.ruoyi.projects.service;

import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.projects.domain.BusNotice;
import java.util.List;

/**
 * 通知公告Service接口
 */
public interface IBusNoticeService
{
    public BusNotice selectBusNoticeByNoticeId(Long noticeId);

    public List<BusNotice> selectBusNoticeList(BusNotice busNotice);

    public int insertBusNotice(BusNotice busNotice);

    public int updateBusNotice(BusNotice busNotice);

    public int deleteBusNoticeByNoticeIds(Long[] noticeIds);

    public int deleteBusNoticeByNoticeId(Long noticeId);

    public AjaxResult pushNoticeNow(Long noticeId);
}
