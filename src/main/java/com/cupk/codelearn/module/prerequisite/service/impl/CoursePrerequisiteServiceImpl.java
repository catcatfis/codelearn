package com.cupk.codelearn.module.prerequisite.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.codelearn.common.exception.BusinessException;
import com.cupk.codelearn.module.prerequisite.entity.CoursePrerequisite;
import com.cupk.codelearn.module.prerequisite.mapper.CoursePrerequisiteMapper;
import com.cupk.codelearn.module.prerequisite.service.CoursePrerequisiteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 课程先修关系服务实现
 */
@Service
@RequiredArgsConstructor
public class CoursePrerequisiteServiceImpl extends ServiceImpl<CoursePrerequisiteMapper, CoursePrerequisite> 
        implements CoursePrerequisiteService {

    private final CoursePrerequisiteMapper coursePrerequisiteMapper;

    @Override
    public List<CoursePrerequisite> getPrerequisitesByCourseId(Long courseId) {
        return coursePrerequisiteMapper.selectPrerequisitesByCourseId(courseId);
    }

    @Override
    public List<CoursePrerequisite> getDependentsByCourseId(Long courseId) {
        return coursePrerequisiteMapper.selectDependentsByCourseId(courseId);
    }

    @Override
    public List<CoursePrerequisite> getAllPrerequisites() {
        return coursePrerequisiteMapper.selectAllPrerequisites();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CoursePrerequisite addPrerequisite(Long courseId, Long prerequisiteId, 
                                            String relationType, String description, 
                                            Double confidence, String source) {
        // 检查课程是否存在
        if (courseId == null || prerequisiteId == null) {
            throw new BusinessException("课程ID不能为空");
        }
        
        // 检查是否已存在相同关系
        long count = count(new LambdaQueryWrapper<CoursePrerequisite>()
                .eq(CoursePrerequisite::getCourseId, courseId)
                .eq(CoursePrerequisite::getPrerequisiteId, prerequisiteId));
        
        if (count > 0) {
            throw new BusinessException("该先修关系已存在");
        }
        
        // 检查不能自己依赖自己
        if (courseId.equals(prerequisiteId)) {
            throw new BusinessException("课程不能将自己设为先修课程");
        }
        
        CoursePrerequisite prerequisite = new CoursePrerequisite();
        prerequisite.setCourseId(courseId);
        prerequisite.setPrerequisiteId(prerequisiteId);
        prerequisite.setRelationType(relationType != null ? relationType : "前置知识");
        prerequisite.setDescription(description);
        prerequisite.setConfidence(confidence != null ? BigDecimal.valueOf(confidence) : BigDecimal.ONE);
        prerequisite.setSource(source != null ? source : "manual");
        prerequisite.setCreateTime(LocalDateTime.now());
        
        save(prerequisite);
        return prerequisite;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removePrerequisite(Long courseId, Long prerequisiteId) {
        return remove(new LambdaQueryWrapper<CoursePrerequisite>()
                .eq(CoursePrerequisite::getCourseId, courseId)
                .eq(CoursePrerequisite::getPrerequisiteId, prerequisiteId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchAddPrerequisites(List<CoursePrerequisite> prerequisites) {
        if (prerequisites == null || prerequisites.isEmpty()) {
            return 0;
        }
        
        int count = 0;
        for (CoursePrerequisite prerequisite : prerequisites) {
            try {
                addPrerequisite(prerequisite.getCourseId(), 
                              prerequisite.getPrerequisiteId(),
                              prerequisite.getRelationType(),
                              prerequisite.getDescription(),
                              prerequisite.getConfidence() != null ? 
                                  prerequisite.getConfidence().doubleValue() : 1.0,
                              prerequisite.getSource());
                count++;
            } catch (BusinessException e) {
                // 记录日志但继续处理其他关系
                System.out.println("添加先修关系失败: " + e.getMessage());
            }
        }
        return count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CoursePrerequisite updatePrerequisite(CoursePrerequisite prerequisite) {
        if (prerequisite.getId() == null) {
            throw new BusinessException("先修关系ID不能为空");
        }

        // 检查记录是否存在
        CoursePrerequisite existing = getById(prerequisite.getId());
        if (existing == null) {
            throw new BusinessException("该先修关系不存在");
        }

        // 检查不能自己依赖自己
        if (prerequisite.getCourseId() != null && prerequisite.getPrerequisiteId() != null
                && prerequisite.getCourseId().equals(prerequisite.getPrerequisiteId())) {
            throw new BusinessException("课程不能将自己设为先修课程");
        }

        // 如果修改了课程或先修课程，检查是否已存在相同关系（排除自身）
        if ((prerequisite.getCourseId() != null && !prerequisite.getCourseId().equals(existing.getCourseId()))
                || (prerequisite.getPrerequisiteId() != null && !prerequisite.getPrerequisiteId().equals(existing.getPrerequisiteId()))) {
            Long courseId = prerequisite.getCourseId() != null ? prerequisite.getCourseId() : existing.getCourseId();
            Long prereqId = prerequisite.getPrerequisiteId() != null ? prerequisite.getPrerequisiteId() : existing.getPrerequisiteId();
            long count = count(new LambdaQueryWrapper<CoursePrerequisite>()
                    .eq(CoursePrerequisite::getCourseId, courseId)
                    .eq(CoursePrerequisite::getPrerequisiteId, prereqId)
                    .ne(CoursePrerequisite::getId, prerequisite.getId()));
            if (count > 0) {
                throw new BusinessException("该先修关系已存在");
            }
        }

        // 更新字段
        if (prerequisite.getCourseId() != null) existing.setCourseId(prerequisite.getCourseId());
        if (prerequisite.getPrerequisiteId() != null) existing.setPrerequisiteId(prerequisite.getPrerequisiteId());
        if (prerequisite.getRelationType() != null) existing.setRelationType(prerequisite.getRelationType());
        if (prerequisite.getDescription() != null) existing.setDescription(prerequisite.getDescription());
        if (prerequisite.getConfidence() != null) existing.setConfidence(prerequisite.getConfidence());

        updateById(existing);
        return existing;
    }
}
