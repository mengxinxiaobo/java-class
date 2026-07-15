package com.ruoyi.projects.external.service;

import com.ruoyi.projects.external.domain.CardSignRequest;
import com.ruoyi.projects.external.domain.CardSignResult;

/**
 * 刷卡签到服务。
 *
 * <p>业务主线：
 * 1. 终端刷卡得到 cardNumber；
 * 2. 根据 cardNumber 找到固定绑定的宿舍床铺；
 * 3. 根据当前班级 classId 找到本期住在该床铺的学员；
 * 4. 按 courseId + studentId 写入 bus_attendance。</p>
 */
public interface CardSignService
{
    /**
     * 处理一次刷卡签到。
     *
     * @param request 刷卡签到请求
     * @return 签到处理结果
     */
    CardSignResult sign(CardSignRequest request);
}
