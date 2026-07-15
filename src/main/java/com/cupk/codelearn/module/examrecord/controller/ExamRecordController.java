package com.cupk.codelearn.module.examrecord.controller;

import com.cupk.codelearn.common.annotation.LogOperation;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.examrecord.entity.ExamRecord;
import com.cupk.codelearn.module.examrecord.service.ExamRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 考试记录管理控制器
 */
@Tag(name = "考试记录管理")
@RestController
@RequestMapping("/exam-record")
@RequiredArgsConstructor
public class ExamRecordController {

    private final ExamRecordService examRecordService;

    @Operation(summary = "提交考试")
    @PostMapping("/submit")
    @LogOperation(module = "考试管理", operation = "SUBMIT", description = "提交考试")
    @PreAuthorize("isAuthenticated()")
    public R<ExamRecord> submit(@RequestBody ExamRecord record) {
        return R.ok("提交成功", examRecordService.submitExam(record));
    }

    @Operation(summary = "查询考试记录")
    @GetMapping("/records")
    @PreAuthorize("isAuthenticated()")
    public R<List<ExamRecord>> records(@RequestParam(required = false) Long studentId,
                                        @RequestParam(required = false) Long examId) {
        return R.ok(examRecordService.listRecords(studentId, examId));
    }

    @Operation(summary = "查询学生已提交的考试ID列表")
    @GetMapping("/submitted")
    @PreAuthorize("isAuthenticated()")
    public R<List<Long>> submittedExamIds(@RequestParam Long studentId) {
        return R.ok(examRecordService.listSubmittedExamIds(studentId));
    }

    @Operation(summary = "获取考试统计数据")
    @GetMapping("/stats")
    @PreAuthorize("isAuthenticated()")
    public R<Map<String, Object>> stats(@RequestParam(required = false) Long examId) {
        return R.ok(examRecordService.getStats(examId));
    }

    @Operation(summary = "教师批改试卷 - 获取待批改记录")
    @GetMapping("/pending-grade/{examId}")
    @PreAuthorize("hasAuthority('exam:grade')")
    public R<List<ExamRecord>> pendingGrade(@PathVariable Long examId) {
        return R.ok(examRecordService.listPendingGrade(examId));
    }

    @Operation(summary = "教师批改试卷 - 提交评分")
    @PostMapping("/grade")
    @PreAuthorize("hasAuthority('exam:grade')")
    @LogOperation(module = "考试管理", operation = "GRADE", description = "批改试卷")
    public R<Void> grade(@RequestBody Map<String, Object> params) {
        Long recordId = Long.valueOf(params.get("recordId").toString());
        BigDecimal subjectiveScore = new BigDecimal(params.get("subjectiveScore").toString());
        examRecordService.grade(recordId, subjectiveScore);
        return R.ok();
    }

    @Operation(summary = "查看试题回顾（题目+答案+得分）")
    @GetMapping("/review/{examId}")
    @PreAuthorize("isAuthenticated()")
    public R<Map<String, Object>> review(
            @PathVariable Long examId,
            @RequestParam Long studentId) {
        return R.ok(examRecordService.getReview(examId, studentId));
    }
}
