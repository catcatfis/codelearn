package com.cupk.codelearn.module.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cupk.codelearn.common.annotation.LogOperation;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.exam.entity.Exam;
import com.cupk.codelearn.module.exam.entity.ExamRecord;
import com.cupk.codelearn.module.exam.service.ExamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 考试管理控制器
 */
@Tag(name = "考试管理")
@RestController
@RequestMapping("/exam")
@RequiredArgsConstructor
public class ExamController {

    private final ExamService examService;

    @Operation(summary = "分页查询考试")
    @GetMapping("/page")
    public R<Page<Exam>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long courseId) {
        return R.ok(examService.pageWithDetails(page, size, courseId));
    }

    @Operation(summary = "考试详情")
    @GetMapping("/{id:[0-9]+}")
    public R<Exam> detail(@PathVariable Long id) {
        return R.ok(examService.getDetail(id));
    }

    @Operation(summary = "创建考试")
    @PostMapping
    @LogOperation(module = "考试管理", operation = "ADD", description = "创建考试")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER')")
    public R<Exam> add(@RequestBody Exam exam) {
        return R.ok("创建成功", examService.createExam(exam));
    }

    @Operation(summary = "更新考试")
    @PutMapping("/{id}")
    @LogOperation(module = "考试管理", operation = "UPDATE", description = "更新考试")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER')")
    public R<Exam> update(@PathVariable Long id, @RequestBody Exam exam) {
        return R.ok("更新成功", examService.updateExam(id, exam));
    }

    @Operation(summary = "删除考试")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER')")
    public R<Void> delete(@PathVariable Long id) {
        examService.deleteExam(id);
        return R.ok();
    }

    @Operation(summary = "提交考试")
    @PostMapping("/submit")
    @LogOperation(module = "考试管理", operation = "SUBMIT", description = "提交考试")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER', 'ROLE_STUDENT')")
    public R<ExamRecord> submit(@RequestBody ExamRecord record) {
        return R.ok("提交成功", examService.submitExam(record));
    }

    @Operation(summary = "查询考试记录")
    @GetMapping("/records")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER', 'ROLE_STUDENT')")
    public R<List<ExamRecord>> records(@RequestParam(required = false) Long studentId,
                                        @RequestParam(required = false) Long examId) {
        return R.ok(examService.listRecords(studentId, examId));
    }

    @Operation(summary = "查询学生已提交的考试ID列表")
    @GetMapping("/submitted")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER', 'ROLE_STUDENT')")
    public R<List<Long>> submittedExamIds(@RequestParam Long studentId) {
        return R.ok(examService.listSubmittedExamIds(studentId));
    }

    @Operation(summary = "获取考试统计数据")
    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_TEACHER')")
    public R<Map<String, Object>> stats() {
        return R.ok(examService.getStats());
    }
}
