package com.cupk.codelearn.module.dashboard.service;

import com.cupk.codelearn.module.course.entity.Course;

import java.util.List;
import java.util.Map;

/**
 * 数据看板服务接口
 */
public interface DashboardService {

    /**
     * 数据概览
     */
    Map<String, Object> overview();

    /**
     * 选课趋势（近12个月）
     */
    List<Map<String, Object>> enrollmentTrend();

    /**
     * 课程分类分布
     */
    List<Map<String, Object>> categoryPie();

    /**
     * 用户类型分布
     */
    List<Map<String, Object>> userTypePie();

    /**
     * 热门课程
     */
    List<Course> topCourses(int limit);

    /**
     * 考试通过率趋势
     */
    List<Map<String, Object>> examPassTrend();

    /**
     * 教师课程分类分布
     */
    List<Map<String, Object>> teacherCategoryPie(Long teacherId);

    /**
     * 教师课程难度分布
     */
    List<Map<String, Object>> teacherDifficultyBar(Long teacherId);

    /**
     * 教师课程选课趋势（近12个月）
     */
    List<Map<String, Object>> teacherEnrollmentTrend(Long teacherId);
}
