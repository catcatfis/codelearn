package com.cupk.codelearn.module.chapter.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.codelearn.module.chapter.entity.Chapter;
import com.cupk.codelearn.module.chapter.mapper.ChapterMapper;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.course.mapper.CourseMapper;
import com.cupk.codelearn.module.exam.entity.Exam;
import com.cupk.codelearn.module.exam.mapper.ExamMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 章节管理服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChapterService extends ServiceImpl<ChapterMapper, Chapter> {

    private final ChapterMapper chapterMapper;
    private final CourseMapper courseMapper;
    private final ExamMapper examMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 查询课程的所有章节（树形结构）
     */
    public List<Chapter> getTreeByCourseId(Long courseId) {
        List<Chapter> allChapters = this.list(new LambdaQueryWrapper<Chapter>()
                .eq(Chapter::getCourseId, courseId)
                .orderByAsc(Chapter::getSortOrder));

        Course course = courseMapper.selectById(courseId);
        for (Chapter chapter : allChapters) {
            chapter.setCourseName(course != null ? course.getCourseName() : "");
            if (chapter.getChapterType() != null && chapter.getChapterType() == 3 && chapter.getContent() != null) {
                chapter.setQuizJson(chapter.getContent()); // quiz stored in content field
            }
        }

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

        setChildren(roots, childrenMap);
        return roots;
    }

    private void setChildren(List<Chapter> nodes, Map<Long, List<Chapter>> childrenMap) {
        for (Chapter node : nodes) {
            List<Chapter> children = childrenMap.get(node.getId());
            if (children != null && !children.isEmpty()) {
                node.setChildren(children);
                setChildren(children, childrenMap);
            }
        }
    }

    public Chapter getDetail(Long id) {
        Chapter chapter = chapterMapper.selectById(id);
        if (chapter != null && chapter.getChapterType() != null && chapter.getChapterType() == 3 && chapter.getContent() != null) {
            chapter.setQuizJson(chapter.getContent());
        }
        return chapter;
    }

    @Transactional(rollbackFor = Exception.class)
    public Chapter createChapter(Chapter chapter) {
        // 测验类型：存储 quizJson 到 content 字段
        if (chapter.getChapterType() != null && chapter.getChapterType() == 3 && chapter.getQuizJson() != null) {
            chapter.setContent(chapter.getQuizJson());
        }
        chapterMapper.insert(chapter);

        // 自动创建/同步 Exam 记录
        syncQuizExam(chapter);
        return chapter;
    }

    @Transactional(rollbackFor = Exception.class)
    public Chapter updateChapter(Long id, Chapter chapter) {
        chapter.setId(id);
        // 测验类型：存储 quizJson 到 content 字段
        if (chapter.getChapterType() != null && chapter.getChapterType() == 3 && chapter.getQuizJson() != null) {
            chapter.setContent(chapter.getQuizJson());
        }
        chapterMapper.updateById(chapter);

        // 自动创建/同步 Exam 记录
        syncQuizExam(chapter);
        return chapter;
    }

    /**
     * 同步章节测验到 Exam 表（用于教师查看学生成绩）
     */
    private void syncQuizExam(Chapter chapter) {
        if (chapter.getChapterType() == null || chapter.getChapterType() != 3) return;
        if (chapter.getContent() == null || chapter.getContent().trim().isEmpty()) return;

        try {
            // 解析题目计算总分
            List<Map<String, Object>> questions = objectMapper.readValue(
                    chapter.getContent(),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, Map.class));
            int totalScore = 0;
            for (Map<String, Object> q : questions) {
                Object score = q.get("score");
                if (score instanceof Number) totalScore += ((Number) score).intValue();
                else totalScore += 5;
            }

            // 查找是否已有关联的 Exam
            Exam existing = examMapper.selectOne(
                    new LambdaQueryWrapper<Exam>()
                            .eq(Exam::getChapterId, chapter.getId())
                            .eq(Exam::getExamType, 1)
                            .last("LIMIT 1"));

            if (existing != null) {
                existing.setExamName(chapter.getChapterName());
                existing.setQuestionsJson(chapter.getContent());
                existing.setTotalScore(totalScore);
                existing.setPassScore((int) Math.ceil(totalScore * 0.6));
                existing.setDuration(30);
                existing.setDifficulty(1);
                existing.setStatus(1);
                existing.setStartTime(LocalDateTime.now().minusDays(1));
                existing.setEndTime(LocalDateTime.now().plusYears(1));
                existing.setCourseId(chapter.getCourseId());
                examMapper.updateById(existing);
            } else {
                Exam exam = new Exam();
                exam.setChapterId(chapter.getId());
                exam.setCourseId(chapter.getCourseId());
                exam.setExamType(1);
                exam.setExamName(chapter.getChapterName());
                exam.setQuestionsJson(chapter.getContent());
                exam.setTotalScore(totalScore);
                exam.setPassScore((int) Math.ceil(totalScore * 0.6));
                exam.setDuration(30);
                exam.setDifficulty(1);
                exam.setStatus(1);
                exam.setStartTime(LocalDateTime.now().minusDays(1));
                exam.setEndTime(LocalDateTime.now().plusYears(1));
                examMapper.insert(exam);
            }
        } catch (Exception e) {
            log.error("同步随堂测验 Exam 失败: {}", e.getMessage());
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteChapter(Long id) {
        // 删除关联的随堂测验 Exam（如果有）
        examMapper.delete(
                new LambdaQueryWrapper<Exam>()
                        .eq(Exam::getChapterId, id)
                        .eq(Exam::getExamType, 1));
        chapterMapper.deleteById(id);
    }
}
