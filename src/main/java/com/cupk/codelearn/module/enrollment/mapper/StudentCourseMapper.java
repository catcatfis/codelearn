package com.cupk.codelearn.module.enrollment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cupk.codelearn.module.enrollment.entity.StudentCourse;
import org.apache.ibatis.annotations.Mapper;

/**
 * 学生选课 Mapper
 */
@Mapper
public interface StudentCourseMapper extends BaseMapper<StudentCourse> {
}
