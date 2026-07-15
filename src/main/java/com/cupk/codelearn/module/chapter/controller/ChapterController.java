package com.cupk.codelearn.module.chapter.controller;

import com.cupk.codelearn.common.annotation.LogOperation;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.chapter.entity.Chapter;
import com.cupk.codelearn.module.chapter.service.ChapterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 章节管理控制器
 */
@Tag(name = "章节管理")
@RestController
@RequestMapping("/chapter")
@RequiredArgsConstructor
public class ChapterController {

    private final ChapterService chapterService;

    @Operation(summary = "查询课程的所有章节（树形结构）")
    @GetMapping("/course/{courseId}")
    @PreAuthorize("isAuthenticated()")
    public R<List<Chapter>> tree(@PathVariable Long courseId) {
        return R.ok(chapterService.getTreeByCourseId(courseId));
    }

    @Operation(summary = "查询章节详情")
    @GetMapping("/{id:[0-9]+}")
    @PreAuthorize("isAuthenticated()")
    public R<Chapter> detail(@PathVariable Long id) {
        return R.ok(chapterService.getDetail(id));
    }

    @Operation(summary = "新增章节")
    @PostMapping
    @LogOperation(module = "章节管理", operation = "ADD", description = "新增章节")
    @PreAuthorize("hasAuthority('chapter:manage')")
    public R<Chapter> add(@RequestBody Chapter chapter) {
        return R.ok("新增成功", chapterService.createChapter(chapter));
    }

    @Operation(summary = "更新章节")
    @PutMapping("/{id}")
    @LogOperation(module = "章节管理", operation = "UPDATE", description = "更新章节")
    @PreAuthorize("hasAuthority('chapter:manage')")
    public R<Chapter> update(@PathVariable Long id, @RequestBody Chapter chapter) {
        return R.ok("更新成功", chapterService.updateChapter(id, chapter));
    }

    @Operation(summary = "删除章节")
    @DeleteMapping("/{id}")
    @LogOperation(module = "章节管理", operation = "DELETE", description = "删除章节")
    @PreAuthorize("hasAuthority('chapter:manage')")
    public R<Void> delete(@PathVariable Long id) {
        chapterService.deleteChapter(id);
        return R.ok();
    }
}
