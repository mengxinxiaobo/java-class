package com.ruoyi.projects.domain;

import java.util.List;

/**
 * Administrator request to switch terminal screen backlights.
 */
public class TerminalScreenControlRequest
{
    private List<Long> terminalIds;
    private Integer screenId;
    private Boolean enabled;

    public List<Long> getTerminalIds() { return terminalIds; }
    public void setTerminalIds(List<Long> terminalIds) { this.terminalIds = terminalIds; }
    public Integer getScreenId() { return screenId; }
    public void setScreenId(Integer screenId) { this.screenId = screenId; }
    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
}
