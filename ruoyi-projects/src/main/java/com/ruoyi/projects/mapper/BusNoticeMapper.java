package com.ruoyi.projects.mapper;

import com.ruoyi.projects.domain.BusNotice;
import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;

/**
 * 通知公告Mapper接口
 */
public interface BusNoticeMapper
{
    public BusNotice selectBusNoticeByNoticeId(Long noticeId);

    public List<BusNotice> selectBusNoticeList(BusNotice busNotice);

    public int insertBusNotice(BusNotice busNotice);

    public int updateBusNotice(BusNotice busNotice);

    public int deleteBusNoticeByNoticeId(Long noticeId);

    public int deleteBusNoticeByNoticeIds(Long[] noticeIds);

    public Long selectMaxNoticeId();

    public BusNotice selectLatestActiveNotice(@Param("terminalId") Long terminalId);

    public List<BusNotice> selectActiveNoticeList(@Param("terminalId") Long terminalId, @Param("limit") Integer limit);

    public int updatePushResult(@Param("noticeId") Long noticeId,
        @Param("isPushed") String isPushed,
        @Param("pushTime") Date pushTime,
        @Param("lastPushResult") String lastPushResult);
}
