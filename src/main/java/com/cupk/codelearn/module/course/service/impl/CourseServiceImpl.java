package com.cupk.codelearn.module.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.codelearn.common.exception.BusinessException;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.course.mapper.CourseMapper;
import com.cupk.codelearn.module.course.service.CourseService;
import com.cupk.codelearn.module.enrollment.entity.StudentCourse;
import com.cupk.codelearn.module.enrollment.mapper.StudentCourseMapper;
import com.cupk.codelearn.module.user.entity.SysUser;
import com.cupk.codelearn.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 课程服务实现（课程CRUD + 发布）
 */
@Service
@RequiredArgsConstructor
public class CourseServiceImpl extends ServiceImpl<CourseMapper, Course> implements CourseService {

    private final CourseMapper courseMapper;
    private final SysUserMapper sysUserMapper;
    private final StudentCourseMapper studentCourseMapper;

    @Override
    public Page<Course> pageCourses(int page, int size, String keyword, String category, Integer difficulty, Integer status) {
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<Course>()
                .eq(Course::getDeleted, 0)
                .eq(category != null && !category.isEmpty(), Course::getCategory, category)
                .eq(difficulty != null, Course::getDifficulty, difficulty)
                .eq(status != null, Course::getStatus, status)
                .and(keyword != null && !keyword.isEmpty(), w -> w
                        .like(Course::getCourseName, keyword)
                        .or()
                        .like(Course::getDescription, keyword));

        Page<Course> result = page(new Page<>(page, size), wrapper);
        // 填充教师姓名和真实选课人数
        fillTeacherNameAndStudentCount(result.getRecords());
        return result;
    }

    @Override
    public Page<Course> listCourses(int page, int size, String keyword, String category, Integer difficulty, Integer status) {
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<Course>()
                .eq(Course::getDeleted, 0)
                .eq(category != null && !category.isEmpty(), Course::getCategory, category)
                .eq(difficulty != null, Course::getDifficulty, difficulty)
                .eq(status != null, Course::getStatus, status)
                .and(keyword != null && !keyword.isEmpty(), w -> w
                        .like(Course::getCourseName, keyword)
                        .or()
                        .like(Course::getDescription, keyword));

        Page<Course> result = page(new Page<>(page, size), wrapper);
        // 填充教师姓名和真实选课人数
        fillTeacherNameAndStudentCount(result.getRecords());
        return result;
    }

    @Override
    public Course getCourseDetail(Long id) {
        Course course = getById(id);
        if (course == null) {
            throw new BusinessException("课程不存在");
        }
        if (course.getTeacherId() != null) {
            SysUser teacher = sysUserMapper.selectById(course.getTeacherId());
            course.setTeacherName(teacher != null ? teacher.getRealName() : "未知教师");
        }
        // 实时统计真实选课人数
        course.setStudentCount(countRealStudents(id));
        return course;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Course addCourse(Course course) {
        course.setStatus(0);
        course.setStudentCount(0);
        save(course);
        return course;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Course publishCourse(Long id) {
        Course course = getById(id);
        if (course == null) {
            throw new BusinessException("课程不存在");
        }
        course.setStatus(1);
        course.setPublishTime(java.time.LocalDateTime.now());
        updateById(course);
        return course;
    }

    /**
     * 填充教师姓名和真实选课人数
     */
    private void fillTeacherNameAndStudentCount(List<Course> courses) {
        if (courses == null || courses.isEmpty()) {
            return;
        }
        // 填充教师姓名
        for (Course course : courses) {
            if (course.getTeacherId() != null) {
                SysUser teacher = sysUserMapper.selectById(course.getTeacherId());
                course.setTeacherName(teacher != null ? teacher.getRealName() : "未知教师");
            }
        }
        // 批量统计真实选课人数（status != 0 表示未退课）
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

    /**
     * 统计某课程的真实选课人数
     */
    private int countRealStudents(Long courseId) {
        if (courseId == null) return 0;
        return studentCourseMapper.selectCount(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getCourseId, courseId)
                        .ne(StudentCourse::getStatus, 0)).intValue();
    }
}
