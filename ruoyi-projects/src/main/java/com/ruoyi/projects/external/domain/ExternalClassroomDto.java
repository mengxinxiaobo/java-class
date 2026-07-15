package com.ruoyi.projects.external.domain;

public class ExternalClassroomDto
{
    private Long id;
    private String name;
    private String campus;
    private String outside;
    private String category;
    private Integer capacity;
    private Integer rowCount;
    private Integer colCount;
    private String hideRows;
    private String hideCols;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCampus() { return campus; }
    public void setCampus(String campus) { this.campus = campus; }

    public String getOutside() { return outside; }
    public void setOutside(String outside) { this.outside = outside; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }

    public Integer getRowCount() { return rowCount; }
    public void setRowCount(Integer rowCount) { this.rowCount = rowCount; }

    public Integer getColCount() { return colCount; }
    public void setColCount(Integer colCount) { this.colCount = colCount; }

    public String getHideRows() { return hideRows; }
    public void setHideRows(String hideRows) { this.hideRows = hideRows; }

    public String getHideCols() { return hideCols; }
    public void setHideCols(String hideCols) { this.hideCols = hideCols; }
}
