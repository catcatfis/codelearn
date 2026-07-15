package com.cupk.codelearn.module.dashboard.controller;

import com.cupk.codelearn.common.result.R;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.course.mapper.CourseMapper;
import com.cupk.codelearn.module.enrollment.entity.StudentCourse;
import com.cupk.codelearn.module.enrollment.mapper.StudentCourseMapper;
import com.cupk.codelearn.module.courserecommend.service.CourseRecommendService;
import com.cupk.codelearn.module.dashboard.service.DashboardService;
import com.cupk.codelearn.module.exam.entity.Exam;
import com.cupk.codelearn.module.examrecord.entity.ExamRecord;
import com.cupk.codelearn.module.exam.mapper.ExamMapper;
import com.cupk.codelearn.module.examrecord.mapper.ExamRecordMapper;
import com.cupk.codelearn.module.user.entity.SysUser;
import com.cupk.codelearn.module.user.mapper.SysUserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 数据看板控制器（数据分析 + 可视化）
 */
@Tag(name = "数据看板")
@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class DashboardController {

    private final DashboardService dashboardService;
    private final CourseRecommendService courseRecommendService;
    private final StudentCourseMapper studentCourseMapper;
    private final CourseMapper courseMapper;
    private final ExamMapper examMapper;
    private final ExamRecordMapper examRecordMapper;
    private final SysUserMapper sysUserMapper;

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
        return R.ok(courseRecommendService.getDifficultyStats());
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

    @Operation(summary = "教师课程分类分布（饼图数据）")
    @GetMapping("/teacher-category-pie")
    @PreAuthorize("hasAuthority('data:dashboard')")
    public R<List<Map<String, Object>>> teacherCategoryPie(@RequestParam Long teacherId) {
        return R.ok(dashboardService.teacherCategoryPie(teacherId));
    }

    @Operation(summary = "教师课程难度分布（柱状图数据）")
    @GetMapping("/teacher-difficulty-bar")
    @PreAuthorize("hasAuthority('data:dashboard')")
    public R<List<Map<String, Object>>> teacherDifficultyBar(@RequestParam Long teacherId) {
        return R.ok(dashboardService.teacherDifficultyBar(teacherId));
    }

    @Operation(summary = "教师课程选课趋势（折线图数据-近12个月）")
    @GetMapping("/teacher-enrollment-trend")
    @PreAuthorize("hasAuthority('data:dashboard')")
    public R<List<Map<String, Object>>> teacherEnrollmentTrend(@RequestParam Long teacherId) {
        return R.ok(dashboardService.teacherEnrollmentTrend(teacherId));
    }

    @Operation(summary = "热门课程Top5（排行数据）")
    @GetMapping("/top-courses")
    public R<List<Map<String, Object>>> topCourses() {
        List<Course> courses = dashboardService.topCourses(5);

        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < courses.size(); i++) {
            Course c = courses.get(i);
            Map<String, Object> item = new HashMap<>();
            item.put("id", c.getId());
            item.put("rank", i + 1);
            item.put("name", c.getCourseName());
            item.put("coverUrl", c.getCoverUrl());
            item.put("studentCount", c.getStudentCount());
            item.put("rating", c.getRating());
            result.add(item);
        }
        return R.ok(result);
    }

    @Operation(summary = "学生专属首页数据")
    @GetMapping("/student-home")
    @PreAuthorize("hasAuthority('data:dashboard')")
    public R<Map<String, Object>> studentHome(@RequestParam Long studentId) {
        Map<String, Object> data = new HashMap<>();

        // 我的选课数
        long myCourseCount = studentCourseMapper.selectCount(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getStudentId, studentId)
                        .ne(StudentCourse::getStatus, 0));
        data.put("myCourseCount", myCourseCount);

        // 学习中的课程数
        long learningCount = studentCourseMapper.selectCount(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getStudentId, studentId)
                        .eq(StudentCourse::getStatus, 1));
        data.put("learningCount", learningCount);

        // 已完成课程数（status=2 或 progress>=100）
        long completedCount = studentCourseMapper.selectCount(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getStudentId, studentId)
                        .and(wrapper -> wrapper.eq(StudentCourse::getStatus, 2)
                                .or().ge(StudentCourse::getProgress, 100)));
        data.put("completedCount", completedCount);

        // 平均成绩（只统计真正的考试：章节测试=2、期末考试=3，排除随堂测验=1和课后作业=4）
        java.util.List<ExamRecord> myRecords = examRecordMapper.selectList(
                new LambdaQueryWrapper<ExamRecord>()
                        .eq(ExamRecord::getStudentId, studentId));

        // 过滤考试类型，只保留章节测试和期末考试
        java.util.List<Long> examIds = myRecords.stream()
                .map(ExamRecord::getExamId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        final java.util.Map<Long, Integer> examTypeMap;
        if (!examIds.isEmpty()) {
            examTypeMap = examMapper.selectList(
                            new LambdaQueryWrapper<Exam>()
                                    .in(Exam::getId, examIds))
                    .stream()
                    .collect(Collectors.toMap(Exam::getId, Exam::getExamType));
        } else {
            examTypeMap = new HashMap<>();
        }

        java.util.List<ExamRecord> validExamRecords = myRecords.stream()
                .filter(r -> r.getScore() != null)
                .filter(r -> {
                    Integer type = examTypeMap.get(r.getExamId());
                    return type != null && (type == 2 || type == 3);
                })
                .collect(Collectors.toList());

        double avgScore = validExamRecords.stream()
                .mapToDouble(r -> r.getScore().doubleValue() + (r.getSubjectiveScore() != null ? r.getSubjectiveScore().doubleValue() : 0.0))
                .average().orElse(0);
        data.put("avgScore", Math.round(avgScore * 100.0) / 100.0);
        data.put("examCount", validExamRecords.size());

        // 待办考试数（已发布、未提交的考试）
        java.util.Set<Long> submittedExamIds = myRecords.stream()
                .map(ExamRecord::getExamId)
                .collect(java.util.stream.Collectors.toSet());
        long pendingExamCount = examMapper.selectCount(
                new LambdaQueryWrapper<Exam>()
                        .eq(Exam::getStatus, 1)
                        .le(Exam::getStartTime, java.time.LocalDateTime.now())
                        .ge(Exam::getEndTime, java.time.LocalDateTime.now())
                        .notIn(!submittedExamIds.isEmpty(), Exam::getId, submittedExamIds));
        data.put("pendingExamCount", pendingExamCount);

        // 最近学习的课程（按 enrollTime 倒序，取前3门）
        java.util.List<StudentCourse> recentSC = studentCourseMapper.selectList(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getStudentId, studentId)
                        .ne(StudentCourse::getStatus, 0)
                        .orderByDesc(StudentCourse::getEnrollTime)
                        .last("LIMIT 3"));
        if (!recentSC.isEmpty()) {
            java.util.List<Long> cIds = recentSC.stream().map(StudentCourse::getCourseId).distinct().toList();
            java.util.Map<Long, Course> courseMap = courseMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Course>().in("id", cIds)).stream()
                    .collect(java.util.stream.Collectors.toMap(Course::getId, Function.identity()));
            java.util.List<java.util.Map<String, Object>> recentList = new ArrayList<>();
            for (StudentCourse sc : recentSC) {
                Course c = courseMap.get(sc.getCourseId());
                if (c != null) {
                    java.util.Map<String, Object> item = new HashMap<>();
                    item.put("id", c.getId());
                    item.put("courseName", c.getCourseName());
                    item.put("progress", sc.getProgress());
                    item.put("coverUrl", c.getCoverUrl());
                    item.put("difficulty", c.getDifficulty());
                    item.put("enrollTime", sc.getEnrollTime());
                    recentList.add(item);
                }
            }
            data.put("recentCourses", recentList);
        } else {
            data.put("recentCourses", new ArrayList<>());
        }

        return R.ok(data);
    }

    @Operation(summary = "教师专属首页数据")
    @GetMapping("/teacher-home")
    @PreAuthorize("hasAuthority('data:dashboard')")
    public R<Map<String, Object>> teacherHome(@RequestParam Long teacherId) {
        Map<String, Object> data = new HashMap<>();

        // 我创建的课程数
        long myCourseCount = courseMapper.selectCount(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getTeacherId, teacherId)
                        .eq(Course::getDeleted, 0));
        data.put("myCourseCount", myCourseCount);

        // 已发布课程数
        long publishedCount = courseMapper.selectCount(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getTeacherId, teacherId)
                        .eq(Course::getDeleted, 0)
                        .eq(Course::getStatus, 1));
        data.put("publishedCount", publishedCount);

        // 草稿课程数
        long draftCount = myCourseCount - publishedCount;
        data.put("draftCount", draftCount);

        // 总选课人次（我的课程被选了多少次）
        java.util.List<Course> myCourses = courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getTeacherId, teacherId)
                        .eq(Course::getDeleted, 0));
        if (!myCourses.isEmpty()) {
            java.util.List<Long> myCourseIds = myCourses.stream().map(Course::getId).toList();
            long totalEnroll = studentCourseMapper.selectCount(
                    new LambdaQueryWrapper<StudentCourse>()
                            .in(StudentCourse::getCourseId, myCourseIds));
            data.put("totalEnroll", totalEnroll);

            // 平均评分
            double avgRating = myCourses.stream()
                    .filter(c -> c.getRating() != null)
                    .mapToDouble(c -> c.getRating().doubleValue())
                    .average().orElse(0);
            data.put("avgRating", Math.round(avgRating * 10.0) / 10.0);
        } else {
            data.put("totalEnroll", 0);
            data.put("avgRating", 0);
        }

        return R.ok(data);
    }

    @Operation(summary = "教师查看课程学生学习情况（含随堂测验数据）")
    @GetMapping("/course-students")
    @PreAuthorize("hasAuthority('course:list')")
    public R<java.util.List<Map<String, Object>>> courseStudents(@RequestParam Long courseId) {
        java.util.List<Map<String, Object>> result = new ArrayList<>();

        // 查询该课程的所有选课学生
        java.util.List<StudentCourse> scList = studentCourseMapper.selectList(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getCourseId, courseId)
                        .ne(StudentCourse::getStatus, 0));

        if (scList.isEmpty()) return R.ok(result);

        java.util.List<Long> studentIds = scList.stream().map(StudentCourse::getStudentId).distinct().collect(java.util.stream.Collectors.toList());
        java.util.Map<Long, SysUser> userMap = sysUserMapper.selectList(
                new LambdaQueryWrapper<SysUser>().in(SysUser::getId, studentIds)).stream()
                .collect(java.util.stream.Collectors.toMap(SysUser::getId, Function.identity()));

        // 查询该课程所有章节的测验Exam
        java.util.List<Exam> quizExams = examMapper.selectList(
                new LambdaQueryWrapper<Exam>()
                        .eq(Exam::getCourseId, courseId)
                        .eq(Exam::getExamType, 1));

        java.util.Map<Long, Exam> examByChapter = quizExams.stream()
                .filter(e -> e.getChapterId() != null)
                .collect(java.util.stream.Collectors.toMap(Exam::getChapterId, Function.identity(), (a, b) -> a));

        // 查询所有测验提交记录
        java.util.List<Long> examIds = quizExams.stream().map(Exam::getId).collect(java.util.stream.Collectors.toList());
        java.util.List<ExamRecord> allQuizRecords = examIds.isEmpty() ? new ArrayList<>() :
                examRecordMapper.selectList(new LambdaQueryWrapper<ExamRecord>().in(ExamRecord::getExamId, examIds));

        // 按学生+考试分组
        java.util.Map<String, ExamRecord> quizRecordMap = allQuizRecords.stream()
                .collect(java.util.stream.Collectors.toMap(
                        r -> r.getStudentId() + "_" + r.getExamId(),
                        Function.identity(),
                        (a, b) -> a));

        for (StudentCourse sc : scList) {
            Map<String, Object> item = new HashMap<>();
            SysUser user = userMap.get(sc.getStudentId());
            item.put("studentId", sc.getStudentId());
            item.put("studentName", user != null ? (user.getRealName() != null && !user.getRealName().isEmpty() ? user.getRealName() : user.getUsername()) : "未知");
            item.put("progress", sc.getProgress());
            item.put("completedChapters", sc.getCompletedChapters());
            item.put("status", sc.getStatus());

            // 随堂测验数据
            java.util.List<Map<String, Object>> quizList = new ArrayList<>();
            for (Exam exam : quizExams) {
                Map<String, Object> qi = new HashMap<>();
                qi.put("examName", exam.getExamName());
                qi.put("chapterId", exam.getChapterId());
                qi.put("totalScore", exam.getTotalScore());
                ExamRecord record = quizRecordMap.get(sc.getStudentId() + "_" + exam.getId());
                if (record != null) {
                    qi.put("submitted", true);
                    qi.put("score", record.getScore());
                    qi.put("isPassed", record.getIsPassed());
                } else {
                    qi.put("submitted", false);
                    qi.put("score", 0);
                    qi.put("isPassed", 0);
                }
                quizList.add(qi);
            }
            item.put("quizList", quizList);
            result.add(item);
        }
        return R.ok(result);
    }
}
