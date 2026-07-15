package com.cupk.codelearn.module.enrollment.controller;

import com.cupk.codelearn.common.annotation.LogOperation;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.enrollment.entity.StudentCourse;
import com.cupk.codelearn.module.enrollment.service.StudentCourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;

/**
 * 学生选课管理控制器
 */
@Tag(name = "学生选课管理")
@RestController
@RequestMapping("/student-course")
@RequiredArgsConstructor
public class StudentCourseController {

    private final StudentCourseService studentCourseService;

    @Operation(summary = "分页查询所有选课记录（支持 studentName/courseName/teacherId 过滤）")
    @GetMapping("/all")
    @PreAuthorize("hasAuthority('course:list')")
    public R<Page<StudentCourse>> all(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String studentName,
            @RequestParam(required = false) String courseName,
            @RequestParam(required = false) Long teacherId) {
        return R.ok(studentCourseService.pageAll(page, size, studentName, courseName, teacherId));
    }

    @Operation(summary = "学生选课")
    @PostMapping("/enroll")
    @LogOperation(module = "选课管理", operation = "ENROLL", description = "学生选课")
    @PreAuthorize("isAuthenticated()")
    public R<Void> enroll(@RequestParam Long studentId, @RequestParam Long courseId) {
        return studentCourseService.enroll(studentId, courseId);
    }

    @Operation(summary = "学生退课")
    @DeleteMapping("/unenroll")
    @LogOperation(module = "选课管理", operation = "UNENROLL", description = "学生退课")
    @PreAuthorize("isAuthenticated()")
    public R<Void> unenroll(@RequestParam Long studentId, @RequestParam Long courseId) {
        return studentCourseService.unenroll(studentId, courseId);
    }

    @Operation(summary = "查询学生选课列表")
    @GetMapping("/list")
    @PreAuthorize("isAuthenticated()")
    public R<List<StudentCourse>> list(@RequestParam Long studentId) {
        return R.ok(studentCourseService.getStudentCourses(studentId));
    }

    @Operation(summary = "学生评分课程")
    @PostMapping("/rate")
    @LogOperation(module = "选课管理", operation = "RATE", description = "学生评分课程")
    @PreAuthorize("isAuthenticated()")
    public R<Void> rate(@RequestParam Long studentId, @RequestParam Long courseId,
                        @RequestParam Integer rating, @RequestParam(required = false) String ratingContent) {
        return studentCourseService.rateCourse(studentId, courseId, rating, ratingContent);
    }

    @Operation(summary = "查询课程的评分记录")
    @GetMapping("/ratings")
    @PreAuthorize("isAuthenticated()")
    public R<List<StudentCourse>> ratings(@RequestParam Long courseId) {
        return R.ok(studentCourseService.getCourseRatings(courseId));
    }

    @Operation(summary = "获取教师课程列表")
    @GetMapping("/teacher-courses/{teacherId}")
    @PreAuthorize("hasAuthority('course:list')")
    public R<List<Course>> teacherCourses(@PathVariable Long teacherId) {
        return R.ok(studentCourseService.getTeacherCourses(teacherId));
    }

    @Operation(summary = "更新学习进度")
    @PutMapping("/progress")
    @PreAuthorize("isAuthenticated()")
    public R<Void> progress(@RequestParam Long studentId, @RequestParam Long courseId,
                            @RequestParam Integer completedChapters,
                            @RequestParam(required = false) Integer totalChapters) {
        return studentCourseService.updateProgress(studentId, courseId, completedChapters, totalChapters);
    }
}
