package com.ruoyi.projects.service;

import java.util.List;
import com.ruoyi.projects.domain.VCurrentCourse;

/**
 * 当前课程Service接口
 * 
 * @author ruoyi
 * @date 2026-04-16
 */
public interface IVCurrentCourseService 
{
    /**
     * 查询当前课程
     * 
     * @param terminalId 当前课程主键
     * @return 当前课程
     */
    public VCurrentCourse selectVCurrentCourseByTerminalId(Long terminalId);

    /**
     * 查询当前课程列表
     * 
     * @param vCurrentCourse 当前课程
     * @return 当前课程集合
     */
    public List<VCurrentCourse> selectVCurrentCourseList(VCurrentCourse vCurrentCourse);

    /**
     * 新增当前课程
     * 
     * @param vCurrentCourse 当前课程
     * @return 结果
     */
    public int insertVCurrentCourse(VCurrentCourse vCurrentCourse);

    /**
     * 修改当前课程
     * 
     * @param vCurrentCourse 当前课程
     * @return 结果
     */
    public int updateVCurrentCourse(VCurrentCourse vCurrentCourse);

    /**
     * 批量删除当前课程
     * 
     * @param terminalIds 需要删除的当前课程主键集合
     * @return 结果
     */
    public int deleteVCurrentCourseByTerminalIds(Long[] terminalIds);

    /**
     * 删除当前课程信息
     * 
     * @param terminalId 当前课程主键
     * @return 结果
     */
    public int deleteVCurrentCourseByTerminalId(Long terminalId);
}
