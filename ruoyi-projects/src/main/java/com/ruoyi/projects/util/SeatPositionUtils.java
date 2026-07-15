package com.ruoyi.projects.util;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;

/**
 * 座位处理工具。
 *
 * 约定：
 * 1. seatRow / seatCol 用于座位图布局定位；
 * 2. seatNumber 用于真实显示座号；
 * 3. 真实座号采用“排-列”文本格式，例如 17-14；
 * 4. 该工具只负责格式规范，不负责过道、空位等业务含义判断。
 */
public final class SeatPositionUtils
{
    private SeatPositionUtils()
    {
    }

    public static String normalizeSeatNumber(Integer seatRow, Integer seatCol, String rawSeatNumber)
    {
        // 若调用方已给出座位坐标，则必须成对提供，避免只传一半造成脏数据。
        validateSeatGridPosition(seatRow, seatCol);
        if (StringUtils.isBlank(rawSeatNumber))
        {
            return null;
        }

        SeatPosition parsed = parseSeatNumber(rawSeatNumber);
        if (parsed == null)
        {
            throw new ServiceException("seatNumber format is invalid, expected row-col");
        }
        return parsed.getSeatNumber();
    }

    public static SeatPosition normalizeSeatPosition(Integer seatRow, Integer seatCol, String rawSeatNumber)
    {
        // 返回统一后的座位对象，供学员主表、课程快照、签到回写共用。
        validateSeatGridPosition(seatRow, seatCol);
        String normalizedSeatNumber = normalizeSeatNumber(seatRow, seatCol, rawSeatNumber);
        return new SeatPosition(seatRow, seatCol, normalizedSeatNumber);
    }

    public static SeatPosition parseSeatNumber(String rawSeatNumber)
    {
        // 兼容不同横杠字符，统一转成 row-col 的标准格式。
        if (StringUtils.isBlank(rawSeatNumber))
        {
            return null;
        }
        String normalized = rawSeatNumber.trim()
            .replace('\uFF0D', '-')
            .replace('\u2014', '-')
            .replace('\u2013', '-');
        String[] parts = normalized.split("-");
        if (parts.length != 2 || StringUtils.isBlank(parts[0]) || StringUtils.isBlank(parts[1]))
        {
            return null;
        }
        try
        {
            Integer row = Integer.valueOf(parts[0].trim());
            Integer col = Integer.valueOf(parts[1].trim());
            if (row <= 0 || col <= 0)
            {
                return null;
            }
            return new SeatPosition(row, col, row + "-" + col);
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    private static void validateSeatGridPosition(Integer seatRow, Integer seatCol)
    {
        if (seatRow == null && seatCol == null)
        {
            return;
        }
        if (seatRow == null || seatCol == null)
        {
            throw new ServiceException("seatRow and seatCol must both be provided");
        }
        if (seatRow <= 0 || seatCol <= 0)
        {
            throw new ServiceException("seatRow and seatCol must be greater than 0");
        }
    }

    public static final class SeatPosition
    {
        /** 座位图中的排坐标。 */
        private final Integer seatRow;
        /** 座位图中的列坐标。 */
        private final Integer seatCol;
        /** 真实显示座号。 */
        private final String seatNumber;

        public SeatPosition(Integer seatRow, Integer seatCol, String seatNumber)
        {
            this.seatRow = seatRow;
            this.seatCol = seatCol;
            this.seatNumber = seatNumber;
        }

        public Integer getSeatRow()
        {
            return seatRow;
        }

        public Integer getSeatCol()
        {
            return seatCol;
        }

        public String getSeatNumber()
        {
            return seatNumber;
        }
    }
}
