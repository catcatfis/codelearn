package com.cupk.codelearn.module.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.course.mapper.CourseMapper;
import com.cupk.codelearn.module.enrollment.entity.StudentCourse;
import com.cupk.codelearn.module.enrollment.mapper.StudentCourseMapper;
import com.cupk.codelearn.module.exam.entity.Exam;
import com.cupk.codelearn.module.exam.mapper.ExamMapper;
import com.cupk.codelearn.module.user.entity.SysUser;
import com.cupk.codelearn.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 考试管理服务（考试CRUD）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExamService extends ServiceImpl<ExamMapper, Exam> {

    private final ExamMapper examMapper;
    private final CourseMapper courseMapper;
    private final SysUserMapper sysUserMapper;
    private final StudentCourseMapper studentCourseMapper;

    /**
     * 分页查询考试，填充课程名称和状态
     * 如果是学生角色，只返回该学生已选修课程的考试
     */
    public Page<Exam> pageWithDetails(int page, int size, Long courseId, Integer examType) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        SysUser currentUser = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, username)
                        .eq(SysUser::getDeleted, 0));

        LambdaQueryWrapper<Exam> wrapper = new LambdaQueryWrapper<Exam>()
                .eq(courseId != null, Exam::getCourseId, courseId)
                .eq(examType != null, Exam::getExamType, examType);

        if (currentUser != null && currentUser.getUserType() == 3) {
            List<Long> enrolledCourseIds = studentCourseMapper.selectList(
                    new LambdaQueryWrapper<StudentCourse>()
                            .eq(StudentCourse::getStudentId, currentUser.getId())
                            .in(StudentCourse::getStatus, Arrays.asList(1, 2)))
                    .stream()
                    .map(StudentCourse::getCourseId)
                    .collect(Collectors.toList());

            if (enrolledCourseIds.isEmpty()) {
                Page<Exam> emptyPage = new Page<>(page, size);
                emptyPage.setRecords(new ArrayList<>());
                emptyPage.setTotal(0);
                return emptyPage;
            }
            wrapper.in(Exam::getCourseId, enrolledCourseIds);
        }

        wrapper.orderByDesc(Exam::getCreateTime);
        Page<Exam> result = examMapper.selectPage(new Page<>(page, size), wrapper);
        LocalDateTime now = LocalDateTime.now();

        List<Long> courseIds = result.getRecords().stream()
                .map(Exam::getCourseId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> courseNameMap = new HashMap<>();
        if (!courseIds.isEmpty()) {
            List<Course> courses = courseMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Course>().in("id", courseIds));
            courseNameMap = courses.stream()
                    .collect(Collectors.toMap(Course::getId, Course::getCourseName));
        }

        for (Exam exam : result.getRecords()) {
            exam.setStatus(calculateExamStatus(exam, now));
            if (exam.getCourseId() != null) {
                exam.setCourseName(courseNameMap.get(exam.getCourseId()));
            }
        }
        return result;
    }

    public Exam getDetail(Long id) {
        Exam exam = examMapper.selectById(id);
        if (exam != null) {
            exam.setStatus(calculateExamStatus(exam, LocalDateTime.now()));
            if (exam.getCourseId() != null) {
                Course course = courseMapper.selectById(exam.getCourseId());
                if (course != null) {
                    exam.setCourseName(course.getCourseName());
                }
            }
        }
        return exam;
    }

    @Transactional(rollbackFor = Exception.class)
    public Exam createExam(Exam exam) {
        examMapper.insert(exam);
        return exam;
    }

    @Transactional(rollbackFor = Exception.class)
    public Exam updateExam(Long id, Exam exam) {
        exam.setId(id);
        examMapper.updateById(exam);
        return examMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteExam(Long id) {
        examMapper.deleteById(id);
    }

    public Integer calculateExamStatus(Exam exam, LocalDateTime now) {
        if (exam.getStartTime() == null || exam.getEndTime() == null) {
            return exam.getStatus();
        }
        if (now.isBefore(exam.getStartTime())) {
            return 0;
        } else if (now.isAfter(exam.getEndTime())) {
            return 2;
        } else {
            return 1;
        }
    }

    /**
     * 根据章节ID查询随堂测验
     */
    public Exam getByChapterId(Long chapterId) {
        Exam exam = examMapper.selectOne(
                new LambdaQueryWrapper<Exam>()
                        .eq(Exam::getChapterId, chapterId)
                        .eq(Exam::getExamType, 1)
                        .last("LIMIT 1"));
        if (exam != null) {
            exam.setStatus(calculateExamStatus(exam, LocalDateTime.now()));
        }
        return exam;
    }
}
