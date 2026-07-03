package com.cupk.codelearn.module.chapter.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.codelearn.module.chapter.entity.Chapter;
import com.cupk.codelearn.module.chapter.mapper.ChapterMapper;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.course.mapper.CourseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 章节管理服务
 */
@Service
@RequiredArgsConstructor
public class ChapterService extends ServiceImpl<ChapterMapper, Chapter> {

    private final ChapterMapper chapterMapper;
    private final CourseMapper courseMapper;

    /**
     * 查询课程的所有章节（树形结构）
     */
    public List<Chapter> getTreeByCourseId(Long courseId) {
        // 查询该课程下所有章节
        List<Chapter> allChapters = this.list(new LambdaQueryWrapper<Chapter>()
                .eq(Chapter::getCourseId, courseId)
                .orderByAsc(Chapter::getSortOrder));

        // 设置课程名称
        Course course = courseMapper.selectById(courseId);
        for (Chapter chapter : allChapters) {
            chapter.setCourseName(course != null ? course.getCourseName() : "");
        }

        // 构建树形结构
        Map<Long, List<Chapter>> childrenMap = new HashMap<>();
        List<Chapter> roots = new ArrayList<>();

        for (Chapter chapter : allChapters) {
            Long parentId = chapter.getParentId();
            if (parentId == null || parentId == 0) {
                roots.add(chapter);
            } else {
                childrenMap.computeIfAbsent(parentId, k -> new ArrayList<>()).add(chapter);
            }
        }

        // 递归设置子节点
        setChildren(roots, childrenMap);
        return roots;
    }

    /**
     * 递归设置子节点
     */
    private void setChildren(List<Chapter> nodes, Map<Long, List<Chapter>> childrenMap) {
        for (Chapter node : nodes) {
            List<Chapter> children = childrenMap.get(node.getId());
            if (children != null && !children.isEmpty()) {
                node.setChildren(children);
                setChildren(children, childrenMap);
            }
        }
    }

    /**
     * 查询章节详情
     */
    public Chapter getDetail(Long id) {
        return chapterMapper.selectById(id);
    }

    /**
     * 新增章节
     */
    @Transactional(rollbackFor = Exception.class)
    public Chapter createChapter(Chapter chapter) {
        chapterMapper.insert(chapter);
        return chapter;
    }

    /**
     * 更新章节
     */
    @Transactional(rollbackFor = Exception.class)
    public Chapter updateChapter(Long id, Chapter chapter) {
        chapter.setId(id);
        chapterMapper.updateById(chapter);
        return chapter;
    }

    /**
     * 删除章节
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteChapter(Long id) {
        chapterMapper.deleteById(id);
    }
}
