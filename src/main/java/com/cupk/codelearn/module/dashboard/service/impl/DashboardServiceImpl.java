package com.cupk.codelearn.module.dashboard.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.course.mapper.CourseMapper;
import com.cupk.codelearn.module.enrollment.entity.StudentCourse;
import com.cupk.codelearn.module.enrollment.mapper.StudentCourseMapper;
import com.cupk.codelearn.module.courserecommend.service.CourseRecommendService;
import com.cupk.codelearn.module.dashboard.service.DashboardService;
import com.cupk.codelearn.module.examrecord.entity.ExamRecord;
import com.cupk.codelearn.module.examrecord.mapper.ExamRecordMapper;
import com.cupk.codelearn.module.user.entity.SysUser;
import com.cupk.codelearn.module.user.service.SysUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 数据看板服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final SysUserService sysUserService;
    private final CourseRecommendService courseRecommendService;
    private final CourseMapper courseMapper;
    private final StudentCourseMapper studentCourseMapper;
    private final ExamRecordMapper examRecordMapper;

    @Override
    public Map<String, Object> overview() {
        log.info("获取仪表盘概览数据");
        Map<String, Object> data = new HashMap<>();

        // 用户统计
        Map<String, Object> userStats = sysUserService.getDashboardStats();

        // 课程统计
        long totalCourses = courseMapper.selectCount(
                new LambdaQueryWrapper<Course>().eq(Course::getDeleted, 0));
        long publishedCourses = courseMapper.selectCount(
                new LambdaQueryWrapper<Course>().eq(Course::getDeleted, 0).eq(Course::getStatus, 1));

        // 选课统计
        long totalEnrollments = studentCourseMapper.selectCount(null);
        long activeStudents = studentCourseMapper.selectList(
                new LambdaQueryWrapper<StudentCourse>().eq(StudentCourse::getStatus, 1))
                .stream().map(StudentCourse::getStudentId).distinct().count();

        // 考试统计
        long totalExamRecords = examRecordMapper.selectCount(null);
        Double avgScore = examRecordMapper.selectList(null).stream()
                .filter(r -> r.getScore() != null)
                .mapToDouble(r -> r.getScore().doubleValue())
                .average().orElse(0);

        data.put("userStats", userStats);
        data.put("totalCourses", totalCourses);
        data.put("publishedCourses", publishedCourses);
        data.put("totalEnrollments", totalEnrollments);
        data.put("activeStudents", activeStudents);
        data.put("totalExamRecords", totalExamRecords);
        data.put("avgScore", Math.round(avgScore * 100.0) / 100.0);

        return data;
    }

    @Override
    public List<Map<String, Object>> enrollmentTrend() {
        log.info("获取选课趋势数据");
        List<Map<String, Object>> trend = new ArrayList<>();
        LocalDate now = LocalDate.now();

        for (int i = 11; i >= 0; i--) {
            LocalDate month = now.minusMonths(i);
            LocalDateTime start = month.withDayOfMonth(1).atStartOfDay();
            LocalDateTime end = month.plusMonths(1).withDayOfMonth(1).atStartOfDay();

            long count = studentCourseMapper.selectCount(
                    new LambdaQueryWrapper<StudentCourse>()
                            .ge(StudentCourse::getEnrollTime, start)
                            .lt(StudentCourse::getEnrollTime, end));

            Map<String, Object> item = new HashMap<>();
            item.put("month", month.getYear() + "-" + String.format("%02d", month.getMonthValue()));
            item.put("count", count);
            trend.add(item);
        }
        return trend;
    }

    @Override
    public List<Map<String, Object>> categoryPie() {
        log.info("获取课程分类分布数据");
        return courseRecommendService.getCategoryStats();
    }

    @Override
    public List<Map<String, Object>> userTypePie() {
        log.info("获取用户类型分布数据");
        List<Map<String, Object>> result = new ArrayList<>();
        String[] types = {"未知", "管理员", "教师", "学生"};

        List<SysUser> users = sysUserService.list(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getDeleted, 0));
        Map<Integer, Long> typeMap = users.stream()
                .collect(Collectors.groupingBy(SysUser::getUserType, Collectors.counting()));

        for (int i = 1; i <= 3; i++) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", types[i]);
            item.put("value", typeMap.getOrDefault(i, 0L));
            result.add(item);
        }
        return result;
    }

    @Override
    public List<Course> topCourses(int limit) {
        log.info("获取热门课程Top{}", limit);
        List<Course> courses = courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getDeleted, 0)
                        .orderByDesc(Course::getStudentCount)
                        .last("LIMIT " + limit));
        // 填充真实选课人数
        if (!courses.isEmpty()) {
            List<Long> courseIds = courses.stream()
                    .map(Course::getId)
                    .filter(id -> id != null)
                    .distinct()
                    .collect(Collectors.toList());
            List<StudentCourse> enrollments = studentCourseMapper.selectList(
                    new LambdaQueryWrapper<StudentCourse>()
                            .in(StudentCourse::getCourseId, courseIds)
                            .ne(StudentCourse::getStatus, 0));
            Map<Long, Long> countMap = enrollments.stream()
                    .collect(Collectors.groupingBy(StudentCourse::getCourseId, Collectors.counting()));
            courses.forEach(c -> c.setStudentCount(countMap.getOrDefault(c.getId(), 0L).intValue()));
            // 按真实选课人数重新排序
            courses.sort((a, b) -> Integer.compare(b.getStudentCount(), a.getStudentCount()));
        }
        return courses;
    }

    @Override
    public List<Map<String, Object>> examPassTrend() {
        log.info("获取考试通过率趋势数据");
        List<Map<String, Object>> trend = new ArrayList<>();
        List<ExamRecord> allRecords = examRecordMapper.selectList(null);

        Map<String, List<ExamRecord>> monthlyGroups = allRecords.stream()
                .filter(r -> r.getSubmitTime() != null)
                .collect(Collectors.groupingBy(r ->
                        r.getSubmitTime().getYear() + "-" + String.format("%02d", r.getSubmitTime().getMonthValue())));

        for (Map.Entry<String, List<ExamRecord>> entry : monthlyGroups.entrySet()) {
            List<ExamRecord> records = entry.getValue();
            long passed = records.stream().filter(r -> r.getIsPassed() != null && r.getIsPassed() == 1).count();
            double rate = records.isEmpty() ? 0 : (double) passed / records.size() * 100;

            Map<String, Object> item = new HashMap<>();
            item.put("month", entry.getKey());
            item.put("passRate", Math.round(rate * 100.0) / 100.0);
            item.put("totalCount", records.size());
            trend.add(item);
        }
        trend.sort(Comparator.comparing(m -> m.get("month").toString()));
        return trend;
    }

    @Override
    public List<Map<String, Object>> teacherCategoryPie(Long teacherId) {
        log.info("获取教师课程分类分布数据，teacherId={}", teacherId);
        List<Course> courses = courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getTeacherId, teacherId)
                        .eq(Course::getDeleted, 0));
        Map<String, Long> categoryCount = courses.stream()
                .collect(Collectors.groupingBy(Course::getCategory, Collectors.counting()));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, Long> entry : categoryCount.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", entry.getKey());
            item.put("value", entry.getValue());
            result.add(item);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> teacherDifficultyBar(Long teacherId) {
        log.info("获取教师课程难度分布数据，teacherId={}", teacherId);
        List<Course> courses = courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getTeacherId, teacherId)
                        .eq(Course::getDeleted, 0));
        String[] labels = {"入门", "初级", "中级", "高级"};
        Map<Integer, Long> diffCount = courses.stream()
                .collect(Collectors.groupingBy(Course::getDifficulty, Collectors.counting()));
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", labels[i - 1]);
            item.put("value", diffCount.getOrDefault(i, 0L));
            result.add(item);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> teacherEnrollmentTrend(Long teacherId) {
        log.info("获取教师课程选课趋势数据，teacherId={}", teacherId);
        List<Map<String, Object>> trend = new ArrayList<>();

        // 先查出该教师的所有课程ID
        List<Long> teacherCourseIds = courseMapper.selectList(
                        new LambdaQueryWrapper<Course>()
                                .eq(Course::getTeacherId, teacherId)
                                .eq(Course::getDeleted, 0))
                .stream().map(Course::getId).collect(Collectors.toList());

        if (teacherCourseIds.isEmpty()) {
            // 教师没有课程，返回12个月的0数据
            LocalDate now = LocalDate.now();
            for (int i = 11; i >= 0; i--) {
                LocalDate month = now.minusMonths(i);
                Map<String, Object> item = new HashMap<>();
                item.put("month", month.getYear() + "-" + String.format("%02d", month.getMonthValue()));
                item.put("count", 0L);
                trend.add(item);
            }
            return trend;
        }

        LocalDate now = LocalDate.now();
        for (int i = 11; i >= 0; i--) {
            LocalDate month = now.minusMonths(i);
            LocalDateTime start = month.withDayOfMonth(1).atStartOfDay();
            LocalDateTime end = month.plusMonths(1).withDayOfMonth(1).atStartOfDay();

            long count = studentCourseMapper.selectCount(
                    new LambdaQueryWrapper<StudentCourse>()
                            .in(StudentCourse::getCourseId, teacherCourseIds)
                            .ge(StudentCourse::getEnrollTime, start)
                            .lt(StudentCourse::getEnrollTime, end));

            Map<String, Object> item = new HashMap<>();
            item.put("month", month.getYear() + "-" + String.format("%02d", month.getMonthValue()));
            item.put("count", count);
            trend.add(item);
        }
        return trend;
    }
}
