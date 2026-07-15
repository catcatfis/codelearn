package com.cupk.codelearn.module.courserecommend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.course.mapper.CourseMapper;
import com.cupk.codelearn.module.enrollment.entity.StudentCourse;
import com.cupk.codelearn.module.enrollment.mapper.StudentCourseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 课程推荐服务（推荐算法、热门、统计）
 */
@Service
@RequiredArgsConstructor
public class CourseRecommendService {

    private final CourseMapper courseMapper;
    private final StudentCourseMapper studentCourseMapper;

    /**
     * 推荐算法：基于协同过滤
     * 找到与目标学生选修了相同课程的其他学生，
     * 推荐那些其他学生选修了但目标学生没选的课程
     */
    public List<Course> recommendCourses(Long studentId, int limit) {
        // 1. 获取目标学生已选课程
        List<StudentCourse> myCourses = studentCourseMapper.selectList(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getStudentId, studentId));
        Set<Long> myCourseIds = myCourses.stream()
                .map(StudentCourse::getCourseId).collect(Collectors.toSet());

        if (myCourseIds.isEmpty()) {
            // 新用户：推荐热门课程
            return getHotCourses(limit);
        }

        // 2. 找到学过同一门课程的其他学生
        List<Long> similarStudentIds = studentCourseMapper.selectList(
                new LambdaQueryWrapper<StudentCourse>()
                        .in(StudentCourse::getCourseId, myCourseIds)
                        .ne(StudentCourse::getStudentId, studentId))
                .stream().map(StudentCourse::getStudentId)
                .distinct().collect(Collectors.toList());

        if (similarStudentIds.isEmpty()) {
            return getHotCourses(limit);
        }

        // 3. 获取相似学生选修的课程
        List<StudentCourse> similarCourses = studentCourseMapper.selectList(
                new LambdaQueryWrapper<StudentCourse>()
                        .in(StudentCourse::getStudentId, similarStudentIds));

        // 4. 统计课程出现次数（简单协同过滤）
        Map<Long, Long> courseScoreMap = similarCourses.stream()
                .filter(sc -> !myCourseIds.contains(sc.getCourseId()))
                .collect(Collectors.groupingBy(StudentCourse::getCourseId, Collectors.counting()));

        // 5. 按得分排序，返回推荐课程
        List<Long> recommendedIds = courseScoreMap.entrySet().stream()
                .sorted(Map.Entry.<Long, Long>comparingByValue().reversed())
                .limit(limit)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        if (recommendedIds.isEmpty()) {
            return getHotCourses(limit);
        }

        List<Course> recommended = courseMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Course>().in("id", recommendedIds));
        // 按推荐分数排序
        Map<Long, Course> courseMap = recommended.stream()
                .collect(Collectors.toMap(Course::getId, c -> c));
        List<Course> result = recommendedIds.stream()
                .map(courseMap::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        // 填充真实选课人数
        fillRealStudentCount(result);
        return result;
    }

    /**
     * 获取热门课程
     */
    public List<Course> getHotCourses(int limit) {
        List<Course> courses = courseMapper.selectList(new LambdaQueryWrapper<Course>()
                .eq(Course::getDeleted, 0)
                .eq(Course::getStatus, 1)
                .orderByDesc(Course::getStudentCount)
                .orderByDesc(Course::getRating)
                .last("LIMIT " + limit));
        // 填充真实选课人数并重新排序
        fillRealStudentCount(courses);
        courses.sort((a, b) -> Integer.compare(b.getStudentCount(), a.getStudentCount()));
        return courses;
    }

    /**
     * 填充真实选课人数
     */
    private void fillRealStudentCount(List<Course> courses) {
        if (courses == null || courses.isEmpty()) {
            return;
        }
        List<Long> courseIds = courses.stream()
                .map(Course::getId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        if (!courseIds.isEmpty()) {
            List<StudentCourse> enrollments = studentCourseMapper.selectList(
                    new LambdaQueryWrapper<StudentCourse>()
                            .in(StudentCourse::getCourseId, courseIds)
                            .ne(StudentCourse::getStatus, 0));
            Map<Long, Long> countMap = enrollments.stream()
                    .collect(Collectors.groupingBy(StudentCourse::getCourseId, Collectors.counting()));
            courses.forEach(c -> c.setStudentCount(countMap.getOrDefault(c.getId(), 0L).intValue()));
        }
    }

    /**
     * 获取课程分类统计
     */
    public List<Map<String, Object>> getCategoryStats() {
        List<Course> courses = courseMapper.selectList(new LambdaQueryWrapper<Course>().eq(Course::getDeleted, 0));
        Map<String, Long> categoryCount = courses.stream()
                .collect(Collectors.groupingBy(Course::getCategory, Collectors.counting()));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, Long> entry : categoryCount.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", entry.getKey());
            item.put("value", entry.getValue());
            result.add(item);
        }
        return result;
    }

    /**
     * 获取难度分布统计
     */
    public List<Map<String, Object>> getDifficultyStats() {
        List<Course> courses = courseMapper.selectList(new LambdaQueryWrapper<Course>().eq(Course::getDeleted, 0));
        String[] labels = {"入门", "初级", "中级", "高级"};
        Map<Integer, Long> diffCount = courses.stream()
                .collect(Collectors.groupingBy(Course::getDifficulty, Collectors.counting()));
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", labels[i - 1]);
            item.put("value", diffCount.getOrDefault(i, 0L));
            result.add(item);
        }
        return result;
    }
}
