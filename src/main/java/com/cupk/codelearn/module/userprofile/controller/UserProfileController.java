package com.cupk.codelearn.module.userprofile.controller;

import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.user.entity.SysUser;
import com.cupk.codelearn.module.userprofile.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 用户个人中心控制器
 */
@Tag(name = "用户个人中心")
@RestController
@RequestMapping("/user-profile")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileService userProfileService;

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/current")
    @PreAuthorize("isAuthenticated()")
    public R<SysUser> current() {
        return R.ok(userProfileService.getCurrentUser());
    }

    @Operation(summary = "更新个人资料")
    @PutMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public R<SysUser> profile(@RequestBody Map<String, Object> data) {
        return R.ok("更新成功", userProfileService.updateProfile(data));
    }

    @Operation(summary = "修改密码")
    @PutMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    public R<Void> changePassword(@RequestParam String oldPwd,
                                   @RequestParam String newPwd) {
        userProfileService.changePassword(oldPwd, newPwd);
        return R.ok();
    }
}
