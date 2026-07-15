package com.cupk.codelearn.module.category.controller;

import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.category.entity.CourseCategory;
import com.cupk.codelearn.module.category.service.CourseCategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "课程分类管理")
@RestController
@RequestMapping("/course-categories")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class CourseCategoryController {

    private final CourseCategoryService courseCategoryService;

    @Operation(summary = "获取所有课程分类")
    @GetMapping
    public R<List<CourseCategory>> list() {
        return R.ok(courseCategoryService.listAll());
    }

    @Operation(summary = "新增课程分类")
    @PostMapping
    @PreAuthorize("hasAuthority('course:add')")
    public R<CourseCategory> add(@RequestBody CourseCategory category) {
        return R.ok(courseCategoryService.add(category.getCategoryName(), category.getSortOrder()));
    }

    @Operation(summary = "更新课程分类")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('course:edit')")
    public R<CourseCategory> update(@PathVariable Long id, @RequestBody CourseCategory category) {
        category.setId(id);
        return R.ok(courseCategoryService.update(category));
    }

    @Operation(summary = "删除课程分类")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('course:delete')")
    public R<Void> delete(@PathVariable Long id) {
        courseCategoryService.delete(id);
        return R.ok();
    }
}
