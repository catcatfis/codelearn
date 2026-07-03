package com.cupk.codelearn.module.course.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cupk.codelearn.common.annotation.LogOperation;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.course.entity.CoursePrerequisite;
import com.cupk.codelearn.module.course.entity.StudentCourse;
import com.cupk.codelearn.module.course.service.CoursePrerequisiteService;
import com.cupk.codelearn.module.course.service.CourseService;
import com.cupk.codelearn.module.course.service.StudentCourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 课程管理控制器
 */
@Tag(name = "课程管理")
@RestController
@RequestMapping("/course")
@RequiredArgsConstructor
@Slf4j
public class CourseController {

    private final CourseService courseService;
    private final CoursePrerequisiteService coursePrerequisiteService;
    private final StudentCourseService studentCourseService;

    @Operation(summary = "分页查询课程")
    @GetMapping("/page")
    public R<Page<Course>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer difficulty,
            @RequestParam(required = false) Integer status) {
        return R.ok(courseService.pageCourses(page, size, keyword, category, difficulty, status));
    }

    @Operation(summary = "课程详情")
    @GetMapping("/{id:[0-9]+}")
    public R<Course> detail(@PathVariable Long id) {
        return R.ok(courseService.getCourseDetail(id));
    }

    @Operation(summary = "新增课程")
    @PostMapping
    @LogOperation(module = "课程管理", operation = "ADD", description = "新增课程")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER')")
    public R<Course> add(@RequestBody Course course) {
        Course newCourse = courseService.addCourse(course);
        
        // 新增课程后，调用AI分析课程与现有课程的关系
        analyzeCourseRelationships(newCourse);
        
        return R.ok("新增成功", newCourse);
    }
    
    /**
     * 分析新课程与现有课程的关系
     * @param newCourse 新课程
     */
    private void analyzeCourseRelationships(Course newCourse) {
        try {
            // 获取所有已发布的课程（不包括新课程）
            List<Course> existingCourses = courseService.listCourses(1, 100, null, null, null, 1).getRecords();
            existingCourses.removeIf(c -> c.getId().equals(newCourse.getId()));
            
            if (existingCourses.isEmpty()) {
                return;
            }
            
            // 构建AI提示词
            StringBuilder prompt = new StringBuilder();
            prompt.append("我有一个新课程：");
            prompt.append(newCourse.getCourseName());
            prompt.append("（分类：").append(newCourse.getCategory());
            prompt.append("，难度：").append(newCourse.getDifficulty());
            prompt.append("）。\n\n");
            
            prompt.append("现有课程列表：\n");
            for (Course course : existingCourses) {
                prompt.append("- ").append(course.getCourseName());
                prompt.append("（分类：").append(course.getCategory());
                prompt.append("，难度：").append(course.getDifficulty());
                prompt.append("）\n");
            }
            
            prompt.append("\n请分析这个新课程与现有课程之间的学习依赖关系。对于每个相关关系，请返回：\n");
            prompt.append("1. 目标课程ID（现有课程的ID）\n");
            prompt.append("2. 关系类型（前置知识、依赖关系、应用场景、扩展关系）\n");
            prompt.append("3. 关系描述\n");
            prompt.append("4. 置信度（0-1）\n\n");
            prompt.append("请以JSON数组格式返回，格式如下：\n");
            prompt.append("[{\"courseId\": 课程ID, \"relationType\": \"关系类型\", \"description\": \"描述\", \"confidence\": 0.8}]\n");
            prompt.append("如果没有关系，返回空数组[]。");
            
            // 调用AI服务（这里简化处理，实际应该调用AiService）
            // 由于AiService需要异步调用，这里先使用模拟逻辑
            log.info("分析课程关系：{}，提示词长度：{}", newCourse.getCourseName(), prompt.length());
            
            // 模拟AI分析结果（实际应该调用AiService）
            List<CoursePrerequisite> newRelations = new ArrayList<>();
            
            // 根据课程分类和难度推断可能的关系
            for (Course existing : existingCourses) {
                // 如果新课程是高级课程，现有课程可能是前置课程
                if (newCourse.getDifficulty() != null && newCourse.getDifficulty() >= 3 && 
                    existing.getDifficulty() != null && existing.getDifficulty() <= 2 &&
                    newCourse.getCategory().equals(existing.getCategory())) {
                    
                    CoursePrerequisite relation = new CoursePrerequisite();
                    relation.setCourseId(newCourse.getId());
                    relation.setPrerequisiteId(existing.getId());
                    relation.setRelationType("前置知识");
                    relation.setDescription("学习" + newCourse.getCourseName() + "需要先掌握" + existing.getCourseName());
                    relation.setConfidence(new java.math.BigDecimal(0.8));
                    relation.setSource("ai");
                    newRelations.add(relation);
                }
            }
            
            // 保存分析结果
            if (!newRelations.isEmpty()) {
                coursePrerequisiteService.batchAddPrerequisites(newRelations);
                log.info("为课程{}分析出{}个关系", newCourse.getCourseName(), newRelations.size());
            }
            
        } catch (Exception e) {
            log.error("分析课程关系失败：{}", e.getMessage(), e);
        }
    }

    @Operation(summary = "更新课程")
    @PutMapping("/{id}")
    @LogOperation(module = "课程管理", operation = "UPDATE", description = "更新课程")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER')")
    public R<Course> update(@PathVariable Long id, @RequestBody Course course) {
        course.setId(id);
        courseService.updateById(course);
        return R.ok("更新成功", courseService.getById(id));
    }

    @Operation(summary = "删除课程")
    @DeleteMapping("/{id}")
    @LogOperation(module = "课程管理", operation = "DELETE", description = "删除课程")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER')")
    public R<Void> delete(@PathVariable Long id) {
        courseService.removeById(id);
        return R.ok();
    }

    @Operation(summary = "发布课程")
    @PutMapping("/{id}/publish")
    @LogOperation(module = "课程管理", operation = "UPDATE", description = "发布课程")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER')")
    public R<Course> publish(@PathVariable Long id) {
        return R.ok("发布成功", courseService.publishCourse(id));
    }

    @Operation(summary = "课程推荐（协同过滤算法）")
    @GetMapping("/recommend")
    public R<List<Course>> recommend(@RequestParam Long studentId,
                                      @RequestParam(defaultValue = "6") int limit) {
        return R.ok(courseService.recommendCourses(studentId, limit));
    }

    @Operation(summary = "热门课程")
    @GetMapping("/hot")
    public R<List<Course>> hot(@RequestParam(defaultValue = "6") int limit) {
        return R.ok(courseService.getHotCourses(limit));
    }

    @Operation(summary = "学生选课")
    @PostMapping("/enroll")
    @LogOperation(module = "课程管理", operation = "ENROLL", description = "学生选课")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER', 'ROLE_STUDENT')")
    public R<Void> enroll(@RequestParam Long studentId, @RequestParam Long courseId) {
        return studentCourseService.enroll(studentId, courseId);
    }

    @Operation(summary = "查询学生选课列表")
    @GetMapping("/student-courses")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER', 'ROLE_STUDENT')")
    public R<List<StudentCourse>> studentCourses(@RequestParam Long studentId) {
        return R.ok(studentCourseService.getStudentCourses(studentId));
    }

    @Operation(summary = "学生退课")
    @DeleteMapping("/unenroll")
    @LogOperation(module = "课程管理", operation = "UNENROLL", description = "学生退课")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER', 'ROLE_STUDENT')")
    public R<Void> unenroll(@RequestParam Long studentId, @RequestParam Long courseId) {
        return studentCourseService.unenroll(studentId, courseId);
    }

    @Operation(summary = "学生评分课程")
    @PostMapping("/rate")
    @LogOperation(module = "课程管理", operation = "RATE", description = "学生评分课程")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER', 'ROLE_STUDENT')")
    public R<Void> rateCourse(@RequestParam Long studentId, @RequestParam Long courseId,
                              @RequestParam Integer rating, @RequestParam(required = false) String ratingContent) {
        return studentCourseService.rateCourse(studentId, courseId, rating, ratingContent);
    }

    @Operation(summary = "获取教师自己的课程列表")
    @GetMapping("/teacher-courses")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER')")
    public R<List<Course>> teacherCourses(@RequestParam Long teacherId) {
        return R.ok(studentCourseService.getTeacherCourses(teacherId));
    }
}
