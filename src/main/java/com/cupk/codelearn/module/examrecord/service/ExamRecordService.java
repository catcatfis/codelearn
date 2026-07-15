package com.cupk.codelearn.module.examrecord.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.codelearn.module.exam.entity.Exam;
import com.cupk.codelearn.module.exam.mapper.ExamMapper;
import com.cupk.codelearn.module.examrecord.entity.ExamRecord;
import com.cupk.codelearn.module.examrecord.mapper.ExamRecordMapper;
import com.cupk.codelearn.module.user.entity.SysUser;
import com.cupk.codelearn.module.user.mapper.SysUserMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 考试记录管理服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExamRecordService extends ServiceImpl<ExamRecordMapper, ExamRecord> {

    private final ExamRecordMapper examRecordMapper;
    private final ExamMapper examMapper;
    private final SysUserMapper sysUserMapper;

    /**
     * 提交考试（自动评分）
     */
    @Transactional(rollbackFor = Exception.class)
    public ExamRecord submitExam(ExamRecord record) {
        Exam exam = examMapper.selectById(record.getExamId());
        if (exam == null) {
            throw new RuntimeException("考试不存在");
        }

        if (record.getStartTime() == null) {
            record.setStartTime(LocalDateTime.now());
        }
        record.setSubmitTime(LocalDateTime.now());
        record.setStatus(2);

        // 如果前端已经提供了分数（如随堂测验），直接使用，不再自动评分
        if (record.getScore() != null) {
            record.setIsPassed(record.getScore().compareTo(new BigDecimal(exam.getPassScore())) >= 0 ? 1 : 0);
        } else {
            BigDecimal totalScore = BigDecimal.ZERO;

        try {
            ObjectMapper objectMapper = new ObjectMapper();
            List<Map<String, Object>> questions = new ArrayList<>();
            if (exam.getQuestionsJson() != null && !exam.getQuestionsJson().trim().isEmpty()) {
                questions = objectMapper.readValue(exam.getQuestionsJson(),
                        new TypeReference<List<Map<String, Object>>>() {});
            }

            Map<String, String> answers = new HashMap<>();
            String answersJson = record.getAnswersJson();
            if (answersJson != null && !answersJson.trim().isEmpty()) {
                Object parsed = objectMapper.readValue(answersJson, Object.class);
                if (parsed instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> rawMap = (Map<String, Object>) parsed;
                    for (Map.Entry<String, Object> entry : rawMap.entrySet()) {
                        Object val = entry.getValue();
                        if (val != null) {
                            if (val instanceof List) {
                                answers.put(entry.getKey(),
                                        String.join(",", ((List<?>) val).stream()
                                                .map(Object::toString).collect(Collectors.toList())));
                            } else {
                                answers.put(entry.getKey(), val.toString());
                            }
                        }
                    }
                } else if (parsed instanceof List) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> list = (List<Map<String, Object>>) parsed;
                    for (Map<String, Object> item : list) {
                        Object qId = item.get("questionId");
                        Object ans = item.get("answer");
                        if (qId != null && ans != null) {
                            if (ans instanceof List) {
                                answers.put(qId.toString(),
                                        String.join(",", ((List<?>) ans).stream()
                                                .map(Object::toString).collect(Collectors.toList())));
                            } else {
                                answers.put(qId.toString(), ans.toString());
                            }
                        }
                    }
                }
            }

            for (Map<String, Object> q : questions) {
                Integer type = toInt(q.get("type"));
                Object idObj = q.get("id");
                if (idObj == null) continue;
                String qId = idObj.toString();
                Object scoreObj = q.get("score");
                BigDecimal qScore = scoreObj != null ? new BigDecimal(scoreObj.toString()) : BigDecimal.ZERO;
                Object answerObj = q.get("answer");
                String correctAnswer = answerObj != null ? answerObj.toString().trim() : "";

                String studentAnswer = answers.get(qId);
                if (studentAnswer == null) continue;
                studentAnswer = studentAnswer.trim();

                if (type != null && (type == 1 || type == 2 || type == 3)) {
                    if (isAnswerCorrect(type, correctAnswer, studentAnswer)) {
                        totalScore = totalScore.add(qScore);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("考试自动评分JSON解析失败，examId={}: {}", record.getExamId(), e.getMessage());
            if (record.getScore() != null) {
                totalScore = record.getScore();
            }
        }

        record.setScore(totalScore);
        record.setIsPassed(totalScore.compareTo(new BigDecimal(exam.getPassScore())) >= 0 ? 1 : 0);
        } // end of else block for auto-grading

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
     * 查询考试记录，填充学生姓名
     */
    public List<ExamRecord> listRecords(Long studentId, Long examId) {
        List<ExamRecord> records = examRecordMapper.selectList(
                new LambdaQueryWrapper<ExamRecord>()
                        .eq(studentId != null, ExamRecord::getStudentId, studentId)
                        .eq(examId != null, ExamRecord::getExamId, examId)
                        .orderByDesc(ExamRecord::getSubmitTime));

        if (!records.isEmpty()) {
            List<Long> studentIds = records.stream()
                    .map(ExamRecord::getStudentId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            if (!studentIds.isEmpty()) {
                List<SysUser> users = sysUserMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<SysUser>()
                                .in("id", studentIds));
                Map<Long, String> userNameMap = users.stream()
                        .collect(Collectors.toMap(SysUser::getId,
                                u -> u.getRealName() != null && !u.getRealName().isEmpty() ? u.getRealName() : u.getUsername()));
                for (ExamRecord record : records) {
                    if (record.getStudentId() != null) {
                        record.setStudentName(userNameMap.getOrDefault(record.getStudentId(), "未知用户"));
                    }
                }
            }

            // 填充考试类型
            List<Long> examIds = records.stream()
                    .map(ExamRecord::getExamId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            if (!examIds.isEmpty()) {
                List<Exam> exams = examMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Exam>().in("id", examIds));
                Map<Long, Integer> examTypeMap = exams.stream()
                        .collect(Collectors.toMap(Exam::getId, Exam::getExamType));
                for (ExamRecord record : records) {
                    if (record.getExamId() != null) {
                        record.setExamType(examTypeMap.get(record.getExamId()));
                    }
                }
            }
        }
        return records;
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
    public Map<String, Object> getStats(Long examId) {
        Map<String, Object> stats = new HashMap<>();
        LambdaQueryWrapper<ExamRecord> wrapper = new LambdaQueryWrapper<>();
        if (examId != null) {
            wrapper.eq(ExamRecord::getExamId, examId);
        }
        stats.put("totalExams", examMapper.selectCount(null));
        stats.put("totalRecords", examRecordMapper.selectCount(wrapper));

        List<ExamRecord> records = examRecordMapper.selectList(wrapper);
        List<ExamRecord> scoredRecords = records.stream()
                .filter(r -> r.getScore() != null)
                .collect(Collectors.toList());
        BigDecimal avgScore = scoredRecords.stream()
                .map(ExamRecord::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(new BigDecimal(Math.max(scoredRecords.size(), 1)), 2, RoundingMode.HALF_UP);
        stats.put("avgScore", avgScore);

        List<ExamRecord> judgedRecords = records.stream()
                .filter(r -> r.getIsPassed() != null)
                .collect(Collectors.toList());
        long passedCount = judgedRecords.stream().filter(r -> r.getIsPassed() == 1).count();
        double passRate = judgedRecords.isEmpty() ? 0 : (double) passedCount / judgedRecords.size() * 100;
        stats.put("passRate", Math.round(passRate * 100.0) / 100.0);
        stats.put("passedCount", passedCount);

        return stats;
    }

    /**
     * 获取待批改记录（有主观题的考试）
     */
    public List<ExamRecord> listPendingGrade(Long examId) {
        Exam exam = examMapper.selectById(examId);
        if (exam == null || exam.getQuestionsJson() == null || exam.getQuestionsJson().isEmpty()) {
            return new ArrayList<>();
        }
        try {
            List<Map<String, Object>> questions = new ObjectMapper().readValue(exam.getQuestionsJson(),
                    new TypeReference<List<Map<String, Object>>>() {});
            boolean hasSubjective = questions.stream()
                    .anyMatch(q -> "4".equals(String.valueOf(q.get("type"))) || "5".equals(String.valueOf(q.get("type"))));
            if (!hasSubjective) return new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }

        List<ExamRecord> records = examRecordMapper.selectList(
                new LambdaQueryWrapper<ExamRecord>()
                        .eq(ExamRecord::getExamId, examId)
                        .eq(ExamRecord::getStatus, 2)
                        .eq(ExamRecord::getIsGraded, 0)
                        .orderByAsc(ExamRecord::getSubmitTime));

        for (ExamRecord r : records) {
            if (r.getStudentId() != null) {
                SysUser user = sysUserMapper.selectById(r.getStudentId());
                if (user != null) {
                    r.setStudentName(user.getRealName() != null ? user.getRealName() : user.getUsername());
                }
            }
        }
        return records;
    }

    /**
     * 教师评分（主观题打分）
     */
    @Transactional(rollbackFor = Exception.class)
    public void grade(Long recordId, BigDecimal subjectiveScore) {
        ExamRecord record = examRecordMapper.selectById(recordId);
        if (record == null) {
            throw new RuntimeException("考试记录不存在");
        }
        // 保存主观题得分（单独存储，不叠加到客观题得分）
        record.setSubjectiveScore(subjectiveScore);
        record.setIsGraded(1);

        // 计算总分用于判断是否通过
        BigDecimal objectiveScore = record.getScore() != null ? record.getScore() : BigDecimal.ZERO;
        BigDecimal totalScore = objectiveScore.add(subjectiveScore);

        Exam exam = examMapper.selectById(record.getExamId());
        if (exam != null && exam.getPassScore() != null) {
            record.setIsPassed(totalScore.compareTo(new BigDecimal(exam.getPassScore())) >= 0 ? 1 : 0);
        }
        examRecordMapper.updateById(record);
    }

    // ===================== 私有辅助方法 =====================

    private Integer toInt(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Number) return ((Number) obj).intValue();
        try { return Integer.parseInt(obj.toString()); } catch (NumberFormatException e) { return null; }
    }

    private boolean isAnswerCorrect(Integer type, String correctAnswer, String studentAnswer) {
        if (correctAnswer == null || correctAnswer.isEmpty() || studentAnswer == null || studentAnswer.isEmpty()) {
            return false;
        }
        switch (type) {
            case 1:
                return correctAnswer.equalsIgnoreCase(studentAnswer.trim());
            case 2: {
                List<String> cl = Arrays.stream(correctAnswer.split(",")).map(String::trim).filter(s -> !s.isEmpty()).sorted().collect(Collectors.toList());
                List<String> sl = Arrays.stream(studentAnswer.split(",")).map(String::trim).filter(s -> !s.isEmpty()).sorted().collect(Collectors.toList());
                return cl.equals(sl);
            }
            case 3:
                String nc = correctAnswer.trim();
                String ns = studentAnswer.trim();
                if (nc.equals("正确") || nc.equals("对") || nc.equalsIgnoreCase("T") || nc.equals("true")) {
                    return ns.equals("正确") || ns.equals("对") || ns.equalsIgnoreCase("T") || ns.equals("true");
                } else {
                    return ns.equals("错误") || ns.equals("错") || ns.equalsIgnoreCase("F") || ns.equals("false");
                }
            default:
                return false;
        }
    }

    /**
     * 获取试题回顾：返回考试题目 + 学生答案 + 正确答案 + 得分详情
     */
    public Map<String, Object> getReview(Long examId, Long studentId) {
        Map<String, Object> result = new HashMap<>();

        // 获取考试信息
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw new RuntimeException("考试不存在");
        }

        // 获取学生提交记录
        LambdaQueryWrapper<ExamRecord> wrapper = new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getExamId, examId)
                .eq(ExamRecord::getStudentId, studentId);
        ExamRecord record = examRecordMapper.selectOne(wrapper);
        if (record == null) {
            throw new RuntimeException("未找到考试记录");
        }

        // 解析题目
        List<Map<String, Object>> questions = new ArrayList<>();
        if (exam.getQuestionsJson() != null && !exam.getQuestionsJson().trim().isEmpty()) {
            try {
                questions = new ObjectMapper().readValue(exam.getQuestionsJson(),
                        new TypeReference<List<Map<String, Object>>>() {});
            } catch (Exception e) {
                log.warn("解析题目JSON失败: {}", e.getMessage());
            }
        }

        // 解析学生答案
        Map<String, String> studentAnswers = new HashMap<>();
        if (record.getAnswersJson() != null && !record.getAnswersJson().trim().isEmpty()) {
            try {
                Object parsed = new ObjectMapper().readValue(record.getAnswersJson(), Object.class);
                if (parsed instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> rawMap = (Map<String, Object>) parsed;
                    for (Map.Entry<String, Object> entry : rawMap.entrySet()) {
                        Object val = entry.getValue();
                        if (val != null) {
                            if (val instanceof List) {
                                studentAnswers.put(entry.getKey(),
                                        String.join(",", ((List<?>) val).stream()
                                                .map(Object::toString).collect(Collectors.toList())));
                            } else {
                                studentAnswers.put(entry.getKey(), val.toString());
                            }
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("解析学生答案JSON失败: {}", e.getMessage());
            }
        }

        // 组装回顾数据
        List<Map<String, Object>> reviews = new ArrayList<>();
        for (Map<String, Object> q : questions) {
            Map<String, Object> item = new LinkedHashMap<>();
            Object idObj = q.get("id");
            String qId = idObj != null ? idObj.toString() : "";
            Integer type = toInt(q.get("type"));

            item.put("id", qId);
            item.put("type", type);
            item.put("questionText", q.getOrDefault("questionText", q.getOrDefault("question", "")));
            item.put("options", q.get("options"));

            String correctAnswer = q.get("answer") != null ? q.get("answer").toString().trim() : "";
            String studentAnswer = studentAnswers.getOrDefault(qId, "");
            item.put("correctAnswer", correctAnswer);
            item.put("studentAnswer", studentAnswer);

            Object scoreObj = q.get("score");
            BigDecimal qScore = scoreObj != null ? new BigDecimal(scoreObj.toString()) : BigDecimal.ZERO;
            item.put("score", qScore);

            // 判断是否正确
            if (type != null && (type == 1 || type == 2 || type == 3)) {
                boolean correct = isAnswerCorrect(type, correctAnswer, studentAnswer);
                item.put("correct", correct);
                item.put("earnedScore", correct ? qScore : BigDecimal.ZERO);
            } else {
                // 主观题：检查是否已批改
                if (record.getIsGraded() != null && record.getIsGraded() == 1) {
                    // 已批改，显示为正确（已批改状态）
                    item.put("correct", true);
                    // 如果有主观题总分，按比例分配或全部分配给第一道主观题
                    // 这里简化处理：如果有主观题得分，按题目分值比例分配
                    BigDecimal subjectiveTotal = record.getSubjectiveScore() != null ? record.getSubjectiveScore() : BigDecimal.ZERO;
                    if (subjectiveTotal.compareTo(BigDecimal.ZERO) > 0) {
                        // 计算所有主观题的总分
                        BigDecimal allSubjectiveMaxScore = BigDecimal.ZERO;
                        for (Map<String, Object> sq : questions) {
                            Integer sqType = toInt(sq.get("type"));
                            if (sqType != null && (sqType == 4 || sqType == 5)) {
                                Object sqScoreObj = sq.get("score");
                                if (sqScoreObj != null) {
                                    allSubjectiveMaxScore = allSubjectiveMaxScore.add(new BigDecimal(sqScoreObj.toString()));
                                }
                            }
                        }
                        // 按比例分配
                        if (allSubjectiveMaxScore.compareTo(BigDecimal.ZERO) > 0) {
                            BigDecimal ratio = subjectiveTotal.divide(allSubjectiveMaxScore, 4, RoundingMode.HALF_UP);
                            BigDecimal earnedScore = qScore.multiply(ratio).setScale(2, RoundingMode.HALF_UP);
                            item.put("earnedScore", earnedScore);
                        } else {
                            item.put("earnedScore", BigDecimal.ZERO);
                        }
                    } else {
                        item.put("earnedScore", BigDecimal.ZERO);
                    }
                } else {
                    // 未批改
                    item.put("correct", null);
                    item.put("earnedScore", BigDecimal.ZERO);
                }
            }

            reviews.add(item);
        }

        result.put("examName", exam.getExamName());
        result.put("totalScore", exam.getTotalScore());
        result.put("passScore", exam.getPassScore());
        // 学生总分 = 客观题得分 + 主观题得分
        BigDecimal objectiveScore = record.getScore() != null ? record.getScore() : BigDecimal.ZERO;
        BigDecimal subjectiveScore = record.getSubjectiveScore() != null ? record.getSubjectiveScore() : BigDecimal.ZERO;
        result.put("studentScore", objectiveScore.add(subjectiveScore));
        result.put("isPassed", record.getIsPassed());
        result.put("questions", reviews);

        return result;
    }
}
