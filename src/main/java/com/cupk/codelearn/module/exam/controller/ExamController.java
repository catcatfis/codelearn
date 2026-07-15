package com.cupk.codelearn.module.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cupk.codelearn.common.annotation.LogOperation;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.exam.entity.Exam;
import com.cupk.codelearn.module.exam.service.ExamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 考试管理控制器（考试CRUD）
 */
@Tag(name = "考试管理")
@RestController
@RequestMapping("/exam")
@RequiredArgsConstructor
public class ExamController {

    private final ExamService examService;

    @Operation(summary = "分页查询考试（支持 examType 过滤：1/2/3=考试, 4=作业）")
    @GetMapping("/page")
    @PreAuthorize("isAuthenticated()")
    public R<Page<Exam>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Integer examType) {
        return R.ok(examService.pageWithDetails(page, size, courseId, examType));
    }

    @Operation(summary = "考试详情")
    @GetMapping("/{id:[0-9]+}")
    @PreAuthorize("isAuthenticated()")
    public R<Exam> detail(@PathVariable Long id) {
        return R.ok(examService.getDetail(id));
    }

    @Operation(summary = "创建考试")
    @PostMapping
    @LogOperation(module = "考试管理", operation = "ADD", description = "创建考试")
    @PreAuthorize("hasAuthority('exam:add')")
    public R<Exam> add(@RequestBody Exam exam) {
        return R.ok("创建成功", examService.createExam(exam));
    }

    @Operation(summary = "更新考试")
    @PutMapping("/{id}")
    @LogOperation(module = "考试管理", operation = "UPDATE", description = "更新考试")
    @PreAuthorize("hasAuthority('exam:edit')")
    public R<Exam> update(@PathVariable Long id, @RequestBody Exam exam) {
        return R.ok("更新成功", examService.updateExam(id, exam));
    }

    @Operation(summary = "删除考试")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('exam:delete')")
    public R<Void> delete(@PathVariable Long id) {
        examService.deleteExam(id);
        return R.ok();
    }

    @Operation(summary = "查询章节对应的随堂测验")
    @GetMapping("/by-chapter/{chapterId}")
    @PreAuthorize("isAuthenticated()")
    public R<Exam> byChapter(@PathVariable Long chapterId) {
        Exam quiz = examService.getByChapterId(chapterId);
        return quiz != null ? R.ok(quiz) : R.ok();
    }
}
