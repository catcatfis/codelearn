package com.cupk.codelearn.module.enrollment.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.enrollment.entity.StudentCourse;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;

/**
 * 学生选课服务接口
 */
public interface StudentCourseService extends IService<StudentCourse> {

    /** 学生选课 */
    R<Void> enroll(Long studentId, Long courseId);

    /** 学生退课 */
    R<Void> unenroll(Long studentId, Long courseId);

    /** 查询学生选课列表（带课程名称） */
    List<StudentCourse> getStudentCourses(Long studentId);

    /** 学生评分课程 */
    R<Void> rateCourse(Long studentId, Long courseId, Integer rating, String ratingContent);

    /** 查询教师课程列表 */
    List<Course> getTeacherCourses(Long teacherId);

    /** 更新课程评分（内部方法） */
    void updateCourseRating(Long courseId);

    /** 更新学习进度 */
    R<Void> updateProgress(Long studentId, Long courseId, Integer completedChapters, Integer totalChapters);

    /** 分页查询所有学生选课记录（管理员用） */
    Page<StudentCourse> pageAll(int page, int size, String studentName, String courseName, Long teacherId);

    /** 查询课程的所有评分记录 */
    List<StudentCourse> getCourseRatings(Long courseId);
}
