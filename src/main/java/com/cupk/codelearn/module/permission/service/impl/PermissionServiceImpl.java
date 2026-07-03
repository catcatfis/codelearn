package com.cupk.codelearn.module.permission.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.codelearn.module.permission.entity.SysPermission;
import com.cupk.codelearn.module.permission.mapper.SysPermissionMapper;
import com.cupk.codelearn.module.permission.service.PermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 权限服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionServiceImpl extends ServiceImpl<SysPermissionMapper, SysPermission> implements PermissionService {

    @Override
    public List<SysPermission> tree() {
        log.info("获取权限树");
        List<SysPermission> all = list();
        // 按 parentId 分组
        Map<Long, List<SysPermission>> childrenMap = all.stream()
                .filter(p -> p.getParentId() != null && p.getParentId() != 0)
                .collect(Collectors.groupingBy(SysPermission::getParentId));

        List<SysPermission> roots = new ArrayList<>();
        for (SysPermission p : all) {
            if (p.getParentId() == 0 || p.getParentId() == null) {
                p.setChildren(buildChildren(p.getId(), childrenMap));
                roots.add(p);
            }
        }
        return roots;
    }

    /**
     * 递归构建树形结构
     */
    private List<SysPermission> buildChildren(Long parentId, Map<Long, List<SysPermission>> childrenMap) {
        List<SysPermission> children = childrenMap.get(parentId);
        if (children == null) return null;
        for (SysPermission child : children) {
            child.setChildren(buildChildren(child.getId(), childrenMap));
        }
        return children;
    }
}
