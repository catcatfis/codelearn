package com.cupk.codelearn.module.prerequisite.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.prerequisite.entity.CoursePrerequisite;
import com.cupk.codelearn.module.prerequisite.service.CoursePrerequisiteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 课程先修关系管理控制器
 */
@Tag(name = "课程先修关系管理")
@RestController
@RequestMapping("/course-prerequisites")
@RequiredArgsConstructor
public class CoursePrerequisiteController {

    private final CoursePrerequisiteService coursePrerequisiteService;

    @Operation(summary = "分页查询所有先修关系")
    @GetMapping
    @PreAuthorize("hasAuthority('prerequisite:manage')")
    public R<Page<CoursePrerequisite>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        List<CoursePrerequisite> list = coursePrerequisiteService.getAllPrerequisites();
        // 手动分页
        int total = list.size();
        int fromIndex = (page - 1) * size;
        int toIndex = Math.min(fromIndex + size, total);
        List<CoursePrerequisite> records = fromIndex < total ? list.subList(fromIndex, toIndex) : List.of();
        Page<CoursePrerequisite> result = new Page<>(page, size, total);
        result.setRecords(records);
        return R.ok(result);
    }

    @Operation(summary = "添加课程先修关系")
    @PostMapping
    @PreAuthorize("hasAuthority('prerequisite:manage')")
    public R<CoursePrerequisite> add(@RequestBody CoursePrerequisite prerequisite) {
        CoursePrerequisite saved = coursePrerequisiteService.addPrerequisite(
                prerequisite.getCourseId(),
                prerequisite.getPrerequisiteId(),
                prerequisite.getRelationType(),
                prerequisite.getDescription(),
                prerequisite.getConfidence() != null ? prerequisite.getConfidence().doubleValue() : 1.0,
                "manual"
        );
        return R.ok(saved);
    }

    @Operation(summary = "更新课程先修关系")
    @PutMapping("/{id:[0-9]+}")
    @PreAuthorize("hasAuthority('prerequisite:manage')")
    public R<CoursePrerequisite> update(@PathVariable Long id, @RequestBody CoursePrerequisite prerequisite) {
        prerequisite.setId(id);
        CoursePrerequisite updated = coursePrerequisiteService.updatePrerequisite(prerequisite);
        return R.ok(updated);
    }

    @Operation(summary = "删除课程先修关系")
    @DeleteMapping("/{id:[0-9]+}")
    @PreAuthorize("hasAuthority('prerequisite:manage')")
    public R<Void> delete(@PathVariable Long id) {
        boolean success = coursePrerequisiteService.removeById(id);
        return success ? R.ok() : R.error("删除失败");
    }

    @Operation(summary = "查询某课程的所有先修课程")
    @GetMapping("/course/{courseId:[0-9]+}")
    @PreAuthorize("hasAuthority('prerequisite:manage')")
    public R<List<CoursePrerequisite>> getByCourseId(@PathVariable Long courseId) {
        return R.ok(coursePrerequisiteService.getPrerequisitesByCourseId(courseId));
    }
}
