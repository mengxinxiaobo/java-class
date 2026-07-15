package com.ruoyi.projects.mapper;

import com.ruoyi.projects.domain.BusReservation;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

/**
 * 预约信息Mapper接口
 */
public interface BusReservationMapper
{
    public BusReservation selectBusReservationByReservationId(Long reservationId);

    public List<BusReservation> selectBusReservationList(BusReservation busReservation);

    public int insertBusReservation(BusReservation busReservation);

    public int updateBusReservation(BusReservation busReservation);

    public int deleteBusReservationByReservationId(Long reservationId);

    public int deleteBusReservationByReservationIds(Long[] reservationIds);

    public Long selectMaxReservationId();

    public int updatePushResult(@Param("reservationId") Long reservationId,
        @Param("isPushed") String isPushed,
        @Param("pushTime") Date pushTime,
        @Param("lastPushResult") String lastPushResult);

    /**
     * 查询终端可见的有效预约，用于下发到 Android 课表。
     */
    public List<Map<String, Object>> selectActiveReservationsForTerminal(@Param("terminalId") Long terminalId);
}
