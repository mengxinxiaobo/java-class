package com.ruoyi.projects.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.projects.mapper.VCurrentCourseMapper;
import com.ruoyi.projects.domain.VCurrentCourse;
import com.ruoyi.projects.service.IVCurrentCourseService;

/**
 * 当前课程Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-04-16
 */
@Service
public class VCurrentCourseServiceImpl implements IVCurrentCourseService 
{
    @Autowired
    private VCurrentCourseMapper vCurrentCourseMapper;

    /**
     * 查询当前课程
     * 
     * @param terminalId 当前课程主键
     * @return 当前课程
     */
    @Override
    public VCurrentCourse selectVCurrentCourseByTerminalId(Long terminalId)
    {
        return vCurrentCourseMapper.selectVCurrentCourseByTerminalId(terminalId);
    }

    /**
     * 查询当前课程列表
     * 
     * @param vCurrentCourse 当前课程
     * @return 当前课程
     */
    @Override
    public List<VCurrentCourse> selectVCurrentCourseList(VCurrentCourse vCurrentCourse)
    {
        return vCurrentCourseMapper.selectVCurrentCourseList(vCurrentCourse);
    }

    /**
     * 新增当前课程
     * 
     * @param vCurrentCourse 当前课程
     * @return 结果
     */
    @Override
    public int insertVCurrentCourse(VCurrentCourse vCurrentCourse)
    {
        return vCurrentCourseMapper.insertVCurrentCourse(vCurrentCourse);
    }

    /**
     * 修改当前课程
     * 
     * @param vCurrentCourse 当前课程
     * @return 结果
     */
    @Override
    public int updateVCurrentCourse(VCurrentCourse vCurrentCourse)
    {
        return vCurrentCourseMapper.updateVCurrentCourse(vCurrentCourse);
    }

    /**
     * 批量删除当前课程
     * 
     * @param terminalIds 需要删除的当前课程主键
     * @return 结果
     */
    @Override
    public int deleteVCurrentCourseByTerminalIds(Long[] terminalIds)
    {
        return vCurrentCourseMapper.deleteVCurrentCourseByTerminalIds(terminalIds);
    }

    /**
     * 删除当前课程信息
     * 
     * @param terminalId 当前课程主键
     * @return 结果
     */
    @Override
    public int deleteVCurrentCourseByTerminalId(Long terminalId)
    {
        return vCurrentCourseMapper.deleteVCurrentCourseByTerminalId(terminalId);
    }
}
