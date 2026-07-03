package com.cupk.codelearn.module.log.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.codelearn.module.log.entity.SysLog;
import com.cupk.codelearn.module.log.mapper.SysLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 操作日志服务
 */
@Service
@RequiredArgsConstructor
public class LogService extends ServiceImpl<SysLogMapper, SysLog> {

    private final SysLogMapper sysLogMapper;

    /**
     * 分页查询日志
     */
    public Page<SysLog> pageLogs(int page, int size, String module, String username) {
        LambdaQueryWrapper<SysLog> wrapper = new LambdaQueryWrapper<SysLog>()
                .eq(module != null && !module.isEmpty(), SysLog::getModule, module)
                .like(username != null && !username.isEmpty(), SysLog::getUsername, username)
                .orderByDesc(SysLog::getCreateTime);
        return sysLogMapper.selectPage(new Page<>(page, size), wrapper);
    }

    /**
     * 查询日志详情
     */
    public SysLog getDetail(Long id) {
        return sysLogMapper.selectById(id);
    }
}
