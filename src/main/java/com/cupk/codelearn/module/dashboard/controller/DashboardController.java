package com.cupk.codelearn.module.dashboard.controller;

import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.course.service.CourseService;
import com.cupk.codelearn.module.dashboard.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据看板控制器（数据分析 + 可视化）
 */
@Tag(name = "数据看板")
@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER')")
public class DashboardController {

    private final DashboardService dashboardService;
    private final CourseService courseService;

    @Operation(summary = "获取仪表盘概览数据")
    @GetMapping("/overview")
    public R<Map<String, Object>> overview() {
        return R.ok(dashboardService.overview());
    }

    @Operation(summary = "课程分类分布（饼图数据）")
    @GetMapping("/category-pie")
    public R<List<Map<String, Object>>> categoryPie() {
        return R.ok(dashboardService.categoryPie());
    }

    @Operation(summary = "课程难度分布（柱状图数据）")
    @GetMapping("/difficulty-bar")
    public R<List<Map<String, Object>>> difficultyBar() {
        return R.ok(courseService.getDifficultyStats());
    }

    @Operation(summary = "学生选课趋势（折线图数据-近12个月）")
    @GetMapping("/enrollment-trend")
    public R<List<Map<String, Object>>> enrollmentTrend() {
        return R.ok(dashboardService.enrollmentTrend());
    }

    @Operation(summary = "用户类型分布（饼图数据）")
    @GetMapping("/user-type-pie")
    public R<List<Map<String, Object>>> userTypePie() {
        return R.ok(dashboardService.userTypePie());
    }

    @Operation(summary = "考试通过率趋势（折线图数据）")
    @GetMapping("/exam-pass-trend")
    public R<List<Map<String, Object>>> examPassTrend() {
        return R.ok(dashboardService.examPassTrend());
    }

    @Operation(summary = "热门课程Top5（排行数据）")
    @GetMapping("/top-courses")
    public R<List<Map<String, Object>>> topCourses() {
        List<Course> courses = dashboardService.topCourses(5);

        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < courses.size(); i++) {
            Course c = courses.get(i);
            Map<String, Object> item = new HashMap<>();
            item.put("rank", i + 1);
            item.put("name", c.getCourseName());
            item.put("studentCount", c.getStudentCount());
            item.put("rating", c.getRating());
            result.add(item);
        }
        return R.ok(result);
    }
}
