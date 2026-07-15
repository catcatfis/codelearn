package com.cupk.codelearn.module.enrollment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.enrollment.entity.StudentCourse;
import com.cupk.codelearn.module.course.mapper.CourseMapper;
import com.cupk.codelearn.module.enrollment.mapper.StudentCourseMapper;
import com.cupk.codelearn.module.enrollment.service.StudentCourseService;
import com.cupk.codelearn.module.user.mapper.SysUserMapper;
import com.cupk.codelearn.module.user.entity.SysUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;

/**
 * 学生选课服务实现
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StudentCourseServiceImpl extends ServiceImpl<StudentCourseMapper, StudentCourse> implements StudentCourseService {

    private final StudentCourseMapper studentCourseMapper;
    private final CourseMapper courseMapper;
    private final SysUserMapper sysUserMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<Void> enroll(Long studentId, Long courseId) {
        // 查询是否已有选课记录（包括已退课的）
        StudentCourse existingSc = studentCourseMapper.selectOne(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getStudentId, studentId)
                        .eq(StudentCourse::getCourseId, courseId));

        if (existingSc != null) {
            // 如果已有记录且是退课状态(status=0)，则重新选课
            if (existingSc.getStatus() == 0) {
                existingSc.setStatus(1);
                existingSc.setProgress(BigDecimal.ZERO);
                existingSc.setCompletedChapters(0);
                existingSc.setScore(null);
                // 清除旧的评分数据
                existingSc.setRating(null);
                existingSc.setRatingContent(null);
                existingSc.setRatingTime(null);
                studentCourseMapper.updateById(existingSc);
                // 同步增加课程选课人数
                incrCourseStudentCount(courseId);
                return R.ok();
            } else {
                // 如果已有有效选课记录，返回已选过
                return R.error("已选过该课程");
            }
        }

        // 新增选课记录
        StudentCourse sc = new StudentCourse();
        sc.setStudentId(studentId);
        sc.setCourseId(courseId);
        sc.setStatus(1);
        sc.setProgress(BigDecimal.ZERO);
        studentCourseMapper.insert(sc);
        // 同步增加课程选课人数
        incrCourseStudentCount(courseId);
        return R.ok();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<Void> unenroll(Long studentId, Long courseId) {
        StudentCourse sc = studentCourseMapper.selectOne(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getStudentId, studentId)
                        .eq(StudentCourse::getCourseId, courseId));
        if (sc == null) {
            return R.error("未选该课程");
        }

        // 清除评分数据
        boolean hasRating = sc.getRating() != null;
        sc.setRating(null);
        sc.setRatingContent(null);
        sc.setRatingTime(null);

        // 将状态设置为0（已退课）
        sc.setStatus(0);
        studentCourseMapper.updateById(sc);

        // 如果之前有评分，需要更新课程的平均评分
        if (hasRating) {
            updateCourseRating(courseId);
        }

        // 同步减少课程选课人数
        decrCourseStudentCount(courseId);
        return R.ok();
    }

    /**
     * 增加课程选课人数
     */
    private void incrCourseStudentCount(Long courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course != null) {
            course.setStudentCount((course.getStudentCount() != null ? course.getStudentCount() : 0) + 1);
            courseMapper.updateById(course);
        }
    }

    /**
     * 减少课程选课人数
     */
    private void decrCourseStudentCount(Long courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course != null && course.getStudentCount() != null && course.getStudentCount() > 0) {
            course.setStudentCount(course.getStudentCount() - 1);
            courseMapper.updateById(course);
        }
    }

    @Override
    public List<StudentCourse> getStudentCourses(Long studentId) {
        List<StudentCourse> studentCourses = studentCourseMapper.selectList(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getStudentId, studentId)
                        .ne(StudentCourse::getStatus, 0)); // 排除已退课的记录

        // 获取所有相关的课程ID
        List<Long> courseIds = studentCourses.stream()
                .map(StudentCourse::getCourseId)
                .distinct()
                .collect(Collectors.toList());

        if (!courseIds.isEmpty()) {
            // 查询课程信息
            List<Course> courses = courseMapper.selectList(new QueryWrapper<Course>().in("id", courseIds));
            Map<Long, Course> courseMap = courses.stream()
                    .collect(Collectors.toMap(Course::getId, Function.identity()));

            // 收集所有教师ID
            List<Long> teacherIds = courses.stream()
                    .map(Course::getTeacherId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());

            // 批量查询教师姓名
            Map<Long, String> teacherNameMap = Map.of();
            if (!teacherIds.isEmpty()) {
                teacherNameMap = sysUserMapper.selectList(new QueryWrapper<SysUser>().in("id", teacherIds)).stream()
                        .collect(Collectors.toMap(SysUser::getId, this::getUserDisplayName));
            }

            // 填充课程名称、教师姓名、封面、难度、分类
            Map<Long, String> finalTeacherNameMap = teacherNameMap;
            studentCourses.forEach(sc -> {
                Course course = courseMap.get(sc.getCourseId());
                if (course != null) {
                    sc.setCourseName(course.getCourseName());
                    sc.setCoverUrl(course.getCoverUrl());
                    sc.setDifficulty(course.getDifficulty());
                    sc.setCategory(course.getCategory());
                    sc.setTeacherName(finalTeacherNameMap.getOrDefault(course.getTeacherId(), "未知教师"));
                }
            });
        }

        return studentCourses;
    }

    @Override
    public R<Void> rateCourse(Long studentId, Long courseId, Integer rating, String ratingContent) {
        // 参数校验
        if (rating == null || rating < 1 || rating > 5) {
            return R.error("评分必须在1-5之间");
        }

        // 查询选课记录
        StudentCourse sc = studentCourseMapper.selectOne(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getStudentId, studentId)
                        .eq(StudentCourse::getCourseId, courseId));
        if (sc == null) {
            return R.error("未选该课程");
        }

        // 更新评分
        sc.setRating(rating);
        sc.setRatingContent(ratingContent);
        sc.setRatingTime(LocalDateTime.now());
        studentCourseMapper.updateById(sc);

        // 更新课程的平均评分
        updateCourseRating(courseId);

        return R.ok();
    }

    @Override
    public List<Course> getTeacherCourses(Long teacherId) {
        List<Course> courses = courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getDeleted, 0)
                        .eq(Course::getTeacherId, teacherId)
                        .orderByDesc(Course::getCreateTime));

        // 填充教师姓名和真实选课人数
        if (!courses.isEmpty()) {
            if (teacherId != null) {
                SysUser teacher = sysUserMapper.selectById(teacherId);
                String teacherName = getUserDisplayName(teacher);
                for (Course c : courses) {
                    c.setTeacherName(teacherName);
                }
            }
            List<Long> courseIds = courses.stream()
                    .map(Course::getId)
                    .filter(id -> id != null)
                    .distinct()
                    .collect(Collectors.toList());
            if (!courseIds.isEmpty()) {
                List<StudentCourse> enrollments = studentCourseMapper.selectList(
                        new LambdaQueryWrapper<StudentCourse>()
                                .in(StudentCourse::getCourseId, courseIds)
                                .ne(StudentCourse::getStatus, 0));
                Map<Long, Long> countMap = enrollments.stream()
                        .collect(Collectors.groupingBy(StudentCourse::getCourseId, Collectors.counting()));
                courses.forEach(c -> c.setStudentCount(countMap.getOrDefault(c.getId(), 0L).intValue()));
            }
        }
        return courses;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<Void> updateProgress(Long studentId, Long courseId, Integer completedChapters, Integer totalChapters) {
        if (completedChapters == null || completedChapters < 0) {
            return R.error("已完成章节数不能为负数");
        }

        StudentCourse sc = studentCourseMapper.selectOne(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getStudentId, studentId)
                        .eq(StudentCourse::getCourseId, courseId)
                        .ne(StudentCourse::getStatus, 0));
        if (sc == null) {
            return R.error("未选该课程");
        }

        // 计算进度百分比
        int total = totalChapters != null && totalChapters > 0 ? totalChapters : 1;
        int completed = Math.min(completedChapters, total);
        BigDecimal progress = BigDecimal.valueOf(completed)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 2, java.math.RoundingMode.HALF_UP);

        sc.setCompletedChapters(completed);
        sc.setProgress(progress);

        // 如果全部完成，设置状态为已完成
        if (completed >= total) {
            sc.setStatus(2);
            if (sc.getFinishTime() == null) {
                sc.setFinishTime(LocalDateTime.now());
            }
        }

        studentCourseMapper.updateById(sc);
        return R.ok();
    }

    @Override
    public void updateCourseRating(Long courseId) {
        // 查询该课程所有有效评分记录（排除已退课的）
        List<StudentCourse> ratings = studentCourseMapper.selectList(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getCourseId, courseId)
                        .ne(StudentCourse::getStatus, 0)  // 排除已退课
                        .isNotNull(StudentCourse::getRating));

        // 更新课程表的评分字段
        Course course = courseMapper.selectById(courseId);
        if (course != null) {
            if (!ratings.isEmpty()) {
                // 计算平均分
                double avgRating = ratings.stream()
                        .mapToInt(StudentCourse::getRating)
                        .average()
                        .orElse(0.0);
                course.setRating(new BigDecimal(String.format("%.1f", avgRating)));
            } else {
                // 没有评分记录时，重置为0
                course.setRating(BigDecimal.ZERO);
            }
            courseMapper.updateById(course);
        }
    }

    @Override
    public List<StudentCourse> getCourseRatings(Long courseId) {
        List<StudentCourse> ratings = studentCourseMapper.selectList(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getCourseId, courseId)
                        .ne(StudentCourse::getStatus, 0)
                        .isNotNull(StudentCourse::getRating)
                        .orderByDesc(StudentCourse::getRatingTime));

        // 填充学生姓名和头像
        if (!ratings.isEmpty()) {
            List<Long> studentIds = ratings.stream()
                    .map(StudentCourse::getStudentId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            final Map<Long, String> studentNameMap;
            final Map<Long, String> studentAvatarMap;
            if (!studentIds.isEmpty()) {
                List<SysUser> users = sysUserMapper.selectList(new QueryWrapper<SysUser>().in("id", studentIds));
                studentNameMap = users.stream()
                        .collect(Collectors.toMap(SysUser::getId, this::getUserDisplayName));
                studentAvatarMap = users.stream()
                        .collect(Collectors.toMap(SysUser::getId, u -> u.getAvatar() != null ? u.getAvatar() : ""));
            } else {
                studentNameMap = new HashMap<>();
                studentAvatarMap = new HashMap<>();
            }
            ratings.forEach(sc -> {
                sc.setStudentName(studentNameMap.getOrDefault(sc.getStudentId(), "未知学生"));
                sc.setStudentAvatar(studentAvatarMap.getOrDefault(sc.getStudentId(), ""));
            });
        }
        return ratings;
    }

    @Override
    public Page<StudentCourse> pageAll(int page, int size, String studentName, String courseName, Long teacherId) {
        LambdaQueryWrapper<StudentCourse> wrapper = new LambdaQueryWrapper<StudentCourse>()
                .ne(StudentCourse::getStatus, 0)
                .orderByDesc(StudentCourse::getEnrollTime);

        // 如果按学生姓名过滤，先查出匹配的学生ID列表
        if (studentName != null && !studentName.isEmpty()) {
            List<Long> matchedStudentIds = sysUserMapper.selectList(
                    new LambdaQueryWrapper<SysUser>()
                            .eq(SysUser::getDeleted, 0)
                            .and(w -> w.like(SysUser::getRealName, studentName)
                                    .or()
                                    .like(SysUser::getUsername, studentName)))
                    .stream()
                    .map(SysUser::getId)
                    .collect(Collectors.toList());
            if (matchedStudentIds.isEmpty()) {
                return emptyPage(page, size);
            }
            wrapper.in(StudentCourse::getStudentId, matchedStudentIds);
        }

        // 如果按教师过滤，先查出该教师的课程ID列表
        if (teacherId != null) {
            List<Long> teacherCourseIds = courseMapper.selectList(
                    new LambdaQueryWrapper<Course>()
                            .eq(Course::getTeacherId, teacherId)
                            .eq(Course::getDeleted, 0))
                    .stream()
                    .map(Course::getId)
                    .collect(Collectors.toList());
            if (teacherCourseIds.isEmpty()) {
                return emptyPage(page, size);
            }
            wrapper.in(StudentCourse::getCourseId, teacherCourseIds);
        } else if (courseName != null && !courseName.isEmpty()) {
            // 如果按课程名称过滤，先查出匹配的课程ID列表
            List<Long> matchedCourseIds = courseMapper.selectList(
                    new LambdaQueryWrapper<Course>()
                            .eq(Course::getDeleted, 0)
                            .like(Course::getCourseName, courseName))
                    .stream()
                    .map(Course::getId)
                    .collect(Collectors.toList());
            if (matchedCourseIds.isEmpty()) {
                return emptyPage(page, size);
            }
            wrapper.in(StudentCourse::getCourseId, matchedCourseIds);
        }

        Page<StudentCourse> result = studentCourseMapper.selectPage(new Page<>(page, size), wrapper);

        // 填充课程名称和学生名称
        if (!result.getRecords().isEmpty()) {
            List<Long> courseIds = result.getRecords().stream()
                    .map(StudentCourse::getCourseId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            Map<Long, String> courseNameMap = new HashMap<>();
            if (!courseIds.isEmpty()) {
                List<Course> courses = courseMapper.selectList(new QueryWrapper<Course>().in("id", courseIds));
                courseNameMap = courses.stream()
                        .collect(Collectors.toMap(Course::getId, Course::getCourseName, (a, b) -> a));
            }

            List<Long> studentIds = result.getRecords().stream()
                    .map(StudentCourse::getStudentId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            Map<Long, String> studentNameMap = new HashMap<>();
            if (!studentIds.isEmpty()) {
                List<SysUser> users = sysUserMapper.selectList(new QueryWrapper<SysUser>().in("id", studentIds));
                studentNameMap = users.stream()
                        .collect(Collectors.toMap(SysUser::getId, this::getUserDisplayName));
            }

            for (StudentCourse sc : result.getRecords()) {
                sc.setCourseName(courseNameMap.getOrDefault(sc.getCourseId(), "未知课程"));
                sc.setStudentName(studentNameMap.getOrDefault(sc.getStudentId(), "未知学生"));
            }
        }
        return result;
    }

    // ===== 私有辅助方法 =====

    private Page<StudentCourse> emptyPage(int page, int size) {
        Page<StudentCourse> empty = new Page<>(page, size);
        empty.setRecords(new ArrayList<>());
        empty.setTotal(0);
        return empty;
    }

    private String getUserDisplayName(SysUser user) {
        if (user == null) {
            return "未知用户";
        }
        return user.getRealName() != null && !user.getRealName().isEmpty() ? user.getRealName() : user.getUsername();
    }
}
