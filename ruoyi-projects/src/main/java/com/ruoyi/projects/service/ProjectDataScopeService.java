package com.ruoyi.projects.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.projects.domain.BusTerminal;
import com.ruoyi.projects.mapper.BusTerminalMapper;
import com.ruoyi.projects.mapper.ProjectDataScopeMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ProjectDataScopeService
{
    @Autowired
    private ProjectDataScopeMapper dataScopeMapper;

    @Autowired
    private BusTerminalMapper terminalMapper;

    public boolean isAdmin()
    {
        return SecurityUtils.isAdmin(SecurityUtils.getUserId());
    }

    public Long currentDeptId()
    {
        return SecurityUtils.getDeptId();
    }

    public Long deptForInsert(Long requestedDeptId)
    {
        if (isAdmin())
        {
            return requestedDeptId;
        }
        Long deptId = currentDeptId();
        if (requestedDeptId != null && !requestedDeptId.equals(deptId))
        {
            checkDeptInScope(requestedDeptId);
        }
        return requestedDeptId == null ? deptId : requestedDeptId;
    }

    public Long restrictedDeptId()
    {
        return isAdmin() ? null : currentDeptId();
    }

    public void includeUnassignedDataScope(BaseEntity entity, String deptAlias)
    {
        if (entity == null || entity.getParams() == null)
        {
            return;
        }
        Object scope = entity.getParams().get("dataScope");
        if (!(scope instanceof String) || StringUtils.isEmpty((String) scope))
        {
            return;
        }
        String dataScope = ((String) scope).trim();
        if (dataScope.toLowerCase().startsWith("and "))
        {
            dataScope = dataScope.substring(4).trim();
        }
        entity.getParams().put("dataScope",
            " and (" + deptAlias + ".dept_id is null or " + dataScope + ")");
    }

    public void checkDeptInScope(Long targetDeptId)
    {
        if (isAdmin() || targetDeptId == null)
        {
            return;
        }
        Long currentDeptId = currentDeptId();
        if (currentDeptId == null || dataScopeMapper.isDeptInScope(currentDeptId, targetDeptId) <= 0)
        {
            throw new ServiceException("无权操作其他部门的数据");
        }
    }

    public void checkTerminalScope(Long terminalId)
    {
        if (isAdmin() || terminalId == null)
        {
            return;
        }
        BusTerminal terminal = terminalMapper.selectBusTerminalByTerminalId(terminalId);
        if (terminal == null)
        {
            throw new ServiceException("目标终端不存在");
        }
        checkDeptInScope(terminal.getDeptId());
    }
}
