package com.cupk.codelearn.module.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.course.mapper.CourseMapper;
import com.cupk.codelearn.module.exam.entity.Exam;
import com.cupk.codelearn.module.exam.entity.ExamRecord;
import com.cupk.codelearn.module.exam.mapper.ExamMapper;
import com.cupk.codelearn.module.exam.mapper.ExamRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 考试管理服务
 */
@Service
@RequiredArgsConstructor
public class ExamService extends ServiceImpl<ExamMapper, Exam> {

    private final ExamMapper examMapper;
    private final ExamRecordMapper examRecordMapper;
    private final CourseMapper courseMapper;

    /**
     * 分页查询考试，填充课程名称和状态
     */
    public Page<Exam> pageWithDetails(int page, int size, Long courseId) {
        LambdaQueryWrapper<Exam> wrapper = new LambdaQueryWrapper<Exam>()
                .eq(courseId != null, Exam::getCourseId, courseId)
                .orderByDesc(Exam::getCreateTime);
        Page<Exam> result = examMapper.selectPage(new Page<>(page, size), wrapper);
        LocalDateTime now = LocalDateTime.now();

        // 填充课程名称
        List<Long> courseIds = result.getRecords().stream()
                .map(Exam::getCourseId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> courseNameMap = new java.util.HashMap<>();
        if (!courseIds.isEmpty()) {
            List<Course> courses = courseMapper.selectBatchIds(courseIds);
            courseNameMap = courses.stream()
                    .collect(Collectors.toMap(Course::getId, Course::getCourseName));
        }

        for (Exam exam : result.getRecords()) {
            exam.setStatus(calculateExamStatus(exam, now));
            if (exam.getCourseId() != null) {
                exam.setCourseName(courseNameMap.get(exam.getCourseId()));
            }
        }
        return result;
    }

    /**
     * 查询考试详情，填充课程名称和状态
     */
    public Exam getDetail(Long id) {
        Exam exam = examMapper.selectById(id);
        if (exam != null) {
            exam.setStatus(calculateExamStatus(exam, LocalDateTime.now()));
            if (exam.getCourseId() != null) {
                Course course = courseMapper.selectById(exam.getCourseId());
                if (course != null) {
                    exam.setCourseName(course.getCourseName());
                }
            }
        }
        return exam;
    }

    /**
     * 创建考试
     */
    @Transactional(rollbackFor = Exception.class)
    public Exam createExam(Exam exam) {
        examMapper.insert(exam);
        return exam;
    }

    /**
     * 更新考试
     */
    @Transactional(rollbackFor = Exception.class)
    public Exam updateExam(Long id, Exam exam) {
        exam.setId(id);
        examMapper.updateById(exam);
        return examMapper.selectById(id);
    }

    /**
     * 删除考试
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteExam(Long id) {
        examMapper.deleteById(id);
    }

    /**
     * 提交考试
     */
    @Transactional(rollbackFor = Exception.class)
    public ExamRecord submitExam(ExamRecord record) {
        record.setSubmitTime(LocalDateTime.now());
        record.setStatus(2);

        Exam exam = examMapper.selectById(record.getExamId());
        if (exam != null && record.getScore() != null) {
            record.setIsPassed(record.getScore().compareTo(new BigDecimal(exam.getPassScore())) >= 0 ? 1 : 0);
        }

        LambdaQueryWrapper<ExamRecord> wrapper = new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getExamId, record.getExamId())
                .eq(ExamRecord::getStudentId, record.getStudentId());
        ExamRecord existing = examRecordMapper.selectOne(wrapper);

        if (existing != null) {
            record.setId(existing.getId());
            examRecordMapper.updateById(record);
        } else {
            examRecordMapper.insert(record);
        }
        return record;
    }

    /**
     * 查询考试记录
     */
    public List<ExamRecord> listRecords(Long studentId, Long examId) {
        return examRecordMapper.selectList(
                new LambdaQueryWrapper<ExamRecord>()
                        .eq(studentId != null, ExamRecord::getStudentId, studentId)
                        .eq(examId != null, ExamRecord::getExamId, examId)
                        .orderByDesc(ExamRecord::getSubmitTime));
    }

    /**
     * 查询学生已提交的考试ID列表
     */
    public List<Long> listSubmittedExamIds(Long studentId) {
        List<ExamRecord> records = examRecordMapper.selectList(
                new LambdaQueryWrapper<ExamRecord>()
                        .eq(ExamRecord::getStudentId, studentId)
                        .select(ExamRecord::getExamId));
        return records.stream()
                .map(ExamRecord::getExamId)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 获取考试统计数据
     */
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("totalExams", examMapper.selectCount(null));
        stats.put("totalRecords", examRecordMapper.selectCount(null));

        List<ExamRecord> records = examRecordMapper.selectList(null);
        BigDecimal avgScore = records.stream()
                .filter(r -> r.getScore() != null)
                .map(ExamRecord::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(new BigDecimal(Math.max(records.size(), 1)), 2, java.math.RoundingMode.HALF_UP);
        stats.put("avgScore", avgScore);

        long passedCount = records.stream().filter(r -> r.getIsPassed() != null && r.getIsPassed() == 1).count();
        double passRate = records.isEmpty() ? 0 : (double) passedCount / records.size() * 100;
        stats.put("passRate", Math.round(passRate * 100.0) / 100.0);
        stats.put("passedCount", passedCount);

        return stats;
    }

    /**
     * 根据当前时间动态计算考试状态
     */
    private Integer calculateExamStatus(Exam exam, LocalDateTime now) {
        if (exam.getStartTime() == null || exam.getEndTime() == null) {
            return exam.getStatus();
        }
        if (now.isBefore(exam.getStartTime())) {
            return 0;
        } else if (now.isAfter(exam.getEndTime())) {
            return 2;
        } else {
            return 1;
        }
    }
}
