package com.cupk.codelearn.module.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.course.entity.StudentCourse;
import com.cupk.codelearn.module.course.mapper.CourseMapper;
import com.cupk.codelearn.module.course.mapper.StudentCourseMapper;
import com.cupk.codelearn.module.course.service.StudentCourseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 学生选课服务实现
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StudentCourseServiceImpl extends ServiceImpl<StudentCourseMapper, StudentCourse> implements StudentCourseService {

    private final StudentCourseMapper studentCourseMapper;
    private final CourseMapper courseMapper;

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

        return R.ok();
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
            List<Course> courses = courseMapper.selectBatchIds(courseIds);
            Map<Long, String> courseNameMap = courses.stream()
                    .collect(Collectors.toMap(Course::getId, Course::getCourseName));

            // 填充课程名称
            studentCourses.forEach(sc -> sc.setCourseName(courseNameMap.get(sc.getCourseId())));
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
        return courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getDeleted, 0)
                        .eq(Course::getTeacherId, teacherId)
                        .orderByDesc(Course::getCreateTime));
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
}
