package com.cupk.codelearn.module.course.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.course.entity.StudentCourse;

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
}
