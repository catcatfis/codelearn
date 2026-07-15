package com.cupk.codelearn.module.enrollment.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 学生选课表（多对多：user ↔ course）
 */
@Data
@TableName("t_student_course")
public class StudentCourse implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private Long courseId;
    private BigDecimal progress;
    private Integer completedChapters;
    private LocalDateTime enrollTime;
    private LocalDateTime finishTime;
    private Integer status;
    private BigDecimal score;
    private Integer rating;         // 学生评分（1-5分）
    private String ratingContent;   // 评分内容/评语
    private LocalDateTime ratingTime; // 评分时间

    @TableField(exist = false)
    private String studentName;   // 学生姓名
    @TableField(exist = false)
    private String studentAvatar; // 学生头像
    @TableField(exist = false)
    private String courseName;    // 课程名称
    @TableField(exist = false)
    private String teacherName;  // 教师姓名
    @TableField(exist = false)
    private String coverUrl;     // 课程封面
    @TableField(exist = false)
    private Integer difficulty;  // 课程难度
    @TableField(exist = false)
    private String category;     // 课程分类
}
