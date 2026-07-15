package com.cupk.codelearn.module.courserecommend.controller;

import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.courserecommend.service.CourseRecommendService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 课程推荐控制器
 */
@Tag(name = "课程推荐")
@RestController
@RequestMapping("/course-recommend")
@RequiredArgsConstructor
public class CourseRecommendController {

    private final CourseRecommendService courseRecommendService;

    @Operation(summary = "课程推荐（协同过滤算法）")
    @GetMapping("/recommend")
    @PreAuthorize("isAuthenticated()")
    public R<List<Course>> recommend(@RequestParam Long studentId,
                                      @RequestParam(defaultValue = "6") int limit) {
        return R.ok(courseRecommendService.recommendCourses(studentId, limit));
    }

    @Operation(summary = "热门课程")
    @GetMapping("/hot")
    @PreAuthorize("isAuthenticated()")
    public R<List<Course>> hot(@RequestParam(defaultValue = "6") int limit) {
        return R.ok(courseRecommendService.getHotCourses(limit));
    }

    @Operation(summary = "课程分类统计")
    @GetMapping("/category-stats")
    @PreAuthorize("isAuthenticated()")
    public R<List<Map<String, Object>>> categoryStats() {
        return R.ok(courseRecommendService.getCategoryStats());
    }

    @Operation(summary = "课程难度分布")
    @GetMapping("/difficulty-stats")
    @PreAuthorize("isAuthenticated()")
    public R<List<Map<String, Object>>> difficultyStats() {
        return R.ok(courseRecommendService.getDifficultyStats());
    }
}
