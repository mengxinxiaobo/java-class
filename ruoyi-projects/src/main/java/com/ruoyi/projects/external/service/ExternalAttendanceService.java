package com.ruoyi.projects.external.service;

import com.ruoyi.projects.external.domain.AttendanceManualUpdateRequest;
import com.ruoyi.projects.external.domain.AttendanceBatchUpdateRequest;
import java.util.List;
import java.util.Map;

/** 外部主数据模式下的签到管理服务。 */
public interface ExternalAttendanceService
{
    List<Map<String, Object>> listAttendance(Long courseId, Long classId, Long classroomId);

    int manualUpdate(AttendanceManualUpdateRequest request, String operatorName);

    int manualBatchUpdate(AttendanceBatchUpdateRequest request, String operatorName);
}
