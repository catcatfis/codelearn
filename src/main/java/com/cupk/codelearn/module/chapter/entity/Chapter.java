package com.cupk.codelearn.module.chapter.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 章节表（一对多：course → chapters）
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("t_chapter")
public class Chapter implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long courseId;
    private Long parentId;
    private String chapterName;
    private Integer chapterType;
    private String videoUrl;
    private String content;
    private Integer duration;
    private Integer sortOrder;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String courseName;  // 课程名称（关联查询）

    @TableField(exist = false)
    private List<Chapter> children = new ArrayList<>();  // 子章节列表（树形结构）

    @TableField(exist = false)
    private String quizJson;  // 随堂测验题目JSON（从 content 解析，仅 chapterType=3）
}
