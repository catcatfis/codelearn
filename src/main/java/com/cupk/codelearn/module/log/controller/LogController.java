package com.cupk.codelearn.module.log.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.log.entity.SysLog;
import com.cupk.codelearn.module.log.service.LogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 操作日志控制器
 */
@Tag(name = "操作日志")
@RestController
@RequestMapping("/log")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('log:list')")
public class LogController {

    private final LogService logService;

    @Operation(summary = "分页查询日志")
    @GetMapping("/page")
    public R<Page<SysLog>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String username) {
        return R.ok(logService.pageLogs(page, size, module, username));
    }

    @Operation(summary = "查询日志详情")
    @GetMapping("/{id:[0-9]+}")
    public R<SysLog> detail(@PathVariable Long id) {
        return R.ok(logService.getDetail(id));
    }
}
