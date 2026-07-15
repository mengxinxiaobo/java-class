package com.ruoyi.projects.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ExternalSignageDeptResolver
{
    @Value("${external.signage.campus-dept-map:}")
    private String campusDeptMap;

    @Autowired
    private ProjectDataScopeService dataScopeService;

    public Long requiredDeptByCampus(String campus)
    {
        if (StringUtils.isBlank(campus))
        {
            throw new ServiceException("External campus is empty, cannot resolve dept_id");
        }
        Long deptId = parseCampusDeptMap().get(campus.trim());
        if (deptId == null)
        {
            throw new ServiceException("External campus has no dept mapping: " + campus);
        }
        dataScopeService.checkDeptInScope(deptId);
        return deptId;
    }

    public Long requiredMappedDeptByCampus(String campus)
    {
        if (StringUtils.isBlank(campus))
        {
            throw new ServiceException("External campus is empty, cannot resolve dept_id");
        }
        Long deptId = parseCampusDeptMap().get(campus.trim());
        if (deptId == null)
        {
            throw new ServiceException("External campus has no dept mapping: " + campus);
        }
        return deptId;
    }

    public Long resolveDeptByCampus(String campus)
    {
        if (StringUtils.isBlank(campus))
        {
            return null;
        }
        Long deptId = parseCampusDeptMap().get(campus.trim());
        if (deptId != null)
        {
            dataScopeService.checkDeptInScope(deptId);
        }
        return deptId;
    }

    public Long resolveMappedDeptByCampus(String campus)
    {
        if (StringUtils.isBlank(campus))
        {
            return null;
        }
        return parseCampusDeptMap().get(campus.trim());
    }

    public Long requireKnownDept(Long deptId, String message)
    {
        if (deptId == null)
        {
            throw new ServiceException(message);
        }
        dataScopeService.checkDeptInScope(deptId);
        return deptId;
    }

    public Long requireDept(Long deptId, String message)
    {
        if (deptId == null)
        {
            throw new ServiceException(message);
        }
        return deptId;
    }

    public void checkSameDept(Long existingDeptId, Long targetDeptId, String message)
    {
        if (existingDeptId == null || targetDeptId == null || existingDeptId.equals(targetDeptId))
        {
            return;
        }
        throw new ServiceException(message + ", existingDeptId=" + existingDeptId + ", targetDeptId=" + targetDeptId);
    }

    private Map<String, Long> parseCampusDeptMap()
    {
        Map<String, Long> result = new HashMap<>();
        if (StringUtils.isBlank(campusDeptMap))
        {
            return result;
        }
        String[] entries = campusDeptMap.split("[,;]");
        for (String entry : entries)
        {
            if (StringUtils.isBlank(entry))
            {
                continue;
            }
            String[] parts = entry.split("[:=]");
            if (parts.length != 2 || StringUtils.isBlank(parts[0]) || StringUtils.isBlank(parts[1]))
            {
                throw new ServiceException("Invalid external.signage.campus-dept-map item: " + entry);
            }
            try
            {
                result.put(parts[0].trim(), Long.valueOf(parts[1].trim()));
            }
            catch (NumberFormatException e)
            {
                throw new ServiceException("Invalid dept_id in external.signage.campus-dept-map item: " + entry);
            }
        }
        return result;
    }
}
