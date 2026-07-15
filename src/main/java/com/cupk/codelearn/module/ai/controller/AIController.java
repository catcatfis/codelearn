package com.cupk.codelearn.module.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.codelearn.common.result.R;
import com.cupk.codelearn.module.ai.service.AiService;
import com.cupk.codelearn.module.course.entity.Course;
import com.cupk.codelearn.module.exam.entity.Exam;
import com.cupk.codelearn.module.exam.mapper.ExamMapper;
import com.cupk.codelearn.module.examrecord.entity.ExamRecord;
import com.cupk.codelearn.module.examrecord.mapper.ExamRecordMapper;
import com.cupk.codelearn.module.prerequisite.entity.CoursePrerequisite;
import com.cupk.codelearn.module.prerequisite.service.CoursePrerequisiteService;
import com.cupk.codelearn.module.course.service.CourseService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AI 智能辅助控制器
 * 提供智能问答、学习建议、自动出题等AI功能
 */
@Tag(name = "AI智能辅助")
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
@Slf4j
public class AIController {

    private final AiService aiService;
    private final ObjectMapper objectMapper;
    private final CourseService courseService;
    private final CoursePrerequisiteService coursePrerequisiteService;
    private final ExamRecordMapper examRecordMapper;
    private final ExamMapper examMapper;
    private static final Random RANDOM = new Random();

    @Operation(summary = "AI智能问答（同步）")
    @PostMapping("/chat")
    @PreAuthorize("hasAuthority('ai:assistant')")
    public R<Map<String, Object>> chat(@RequestBody Map<String, String> request) {
        String question = request.getOrDefault("question", "");
        String answer = aiService.chat(question);
        Map<String, Object> response = new HashMap<>();
        response.put("question", question);
        response.put("answer", answer);
        response.put("timestamp", System.currentTimeMillis());
        return R.ok(response);
    }

    @Operation(summary = "AI智能问答（流式SSE）")
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("hasAuthority('ai:assistant')")
    public SseEmitter chatStream(@RequestBody Map<String, String> request) {
        String question = request.getOrDefault("question", "");
        return aiService.chatStream(question);
    }

    @Operation(summary = "AI学习建议")
    @GetMapping("/study-advice")
    @PreAuthorize("hasAuthority('ai:assistant')")
    public R<Map<String, Object>> studyAdvice(@RequestParam Long studentId,
                                               @RequestParam(required = false) Long courseId) {
        // 计算学生平均分（与首页一致：只统计章节测试 examType=2 和期末考试 examType=3）
        BigDecimal avgScore = calculateAvgScore(studentId);
        double avg = avgScore != null ? avgScore.doubleValue() : 0.0;

        Map<String, Object> advice = new HashMap<>();
        advice.put("studentId", studentId);
        advice.put("avgScore", avg);
        advice.put("advice", generatePersonalizedAdvice(avg));
        advice.put("focusPoints", generateFocusPoints(avg));
        advice.put("nextSteps", generateNextSteps(avg));
        return R.ok(advice);
    }

    /**
     * 计算学生平均分（与首页/数据分析页一致：只统计章节测试和期末考试）
     */
    private BigDecimal calculateAvgScore(Long studentId) {
        List<ExamRecord> records = examRecordMapper.selectList(
                new LambdaQueryWrapper<ExamRecord>()
                        .eq(ExamRecord::getStudentId, studentId)
                        .isNotNull(ExamRecord::getScore));
        if (records.isEmpty()) {
            return null;
        }
        // 只统计章节测试(2)和期末考试(3)
        List<Long> examIds = records.stream().map(ExamRecord::getExamId).distinct().collect(Collectors.toList());
        if (examIds.isEmpty()) return null;
        List<Exam> exams = examMapper.selectList(
                new LambdaQueryWrapper<Exam>()
                        .in(Exam::getId, examIds)
                        .in(Exam::getExamType, Arrays.asList(2, 3)));
        Set<Long> validExamIds = exams.stream().map(Exam::getId).collect(Collectors.toSet());

        List<ExamRecord> validRecords = records.stream()
                .filter(r -> validExamIds.contains(r.getExamId()))
                .collect(Collectors.toList());
        if (validRecords.isEmpty()) return null;

        BigDecimal total = validRecords.stream()
                .map(r -> r.getScore().add(r.getSubjectiveScore() != null ? r.getSubjectiveScore() : BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return total.divide(new BigDecimal(validRecords.size()), 1, RoundingMode.HALF_UP);
    }

    /**
     * 根据平均分生成个性化建议
     */
    private String generatePersonalizedAdvice(double avg) {
        if (avg == 0) {
            return "## 欢迎开始学习！\n\n"
                    + "你目前还没有参加考试记录。建议从基础课程开始，"
                    + "按部就班地完成每个章节的学习和测试，逐步建立知识体系。";
        } else if (avg < 60) {
            return "## 学习建议\n\n"
                    + "你的当前平均分为 **" + avg + "** 分，还有较大的提升空间。\n\n"
                    + "**主要原因分析：**\n"
                    + "- 基础概念理解不够扎实\n"
                    + "- 课后练习完成率较低\n"
                    + "- 知识点之间的联系没有建立起来\n\n"
                    + "**改进方向：** 建议回归教材，重新梳理基础概念，多做课后练习巩固。";
        } else if (avg < 75) {
            return "## 学习建议\n\n"
                    + "你的当前平均分为 **" + avg + "** 分，处于中等水平。\n\n"
                    + "**现状分析：**\n"
                    + "- 基础知识掌握尚可，但存在薄弱点\n"
                    + "- 部分章节测试成绩不稳定\n"
                    + "- 综合应用能力有待提升\n\n"
                    + "**改进方向：** 针对错题进行专项复习，加强知识点的串联和应用。";
        } else if (avg < 85) {
            return "## 学习建议\n\n"
                    + "你的当前平均分为 **" + avg + "** 分，表现良好！\n\n"
                    + "**现状分析：**\n"
                    + "- 基础知识掌握较扎实\n"
                    + "- 大部分章节测试成绩稳定\n"
                    + "- 具备一定的综合应用能力\n\n"
                    + "**提升方向：** 可以尝试挑战更高难度的题目，拓展知识深度。";
        } else {
            return "## 学习建议\n\n"
                    + "你的当前平均分为 **" + avg + "** 分，表现优秀！\n\n"
                    + "**现状分析：**\n"
                    + "- 基础知识掌握非常扎实\n"
                    + "- 章节测试和期末考试成绩优异\n"
                    + "- 综合应用能力强\n\n"
                    + "**提升方向：** 可以尝试进阶课程，或者参与实际项目锻炼工程能力。";
        }
    }

    private List<String> generateFocusPoints(double avg) {
        if (avg == 0) {
            return List.of(
                    "制定学习计划，保持每日学习的节奏",
                    "先完成基础章节的视频学习和课后测试",
                    "遇到不懂的问题及时在讨论区提问"
            );
        } else if (avg < 60) {
            return List.of(
                    "回归教材，重新梳理基础概念和核心知识点",
                    "针对错题进行专项复习，建立错题本",
                    "每天至少完成 1-2 道编程练习",
                    "积极参与课程讨论，向老师和同学请教"
            );
        } else if (avg < 75) {
            return List.of(
                    "分析错题，找出知识薄弱点并针对性复习",
                    "加强知识点之间的联系，构建知识体系",
                    "适当增加练习难度，提升解题能力",
                    "定期回顾已学内容，防止遗忘"
            );
        } else if (avg < 85) {
            return List.of(
                    "保持当前学习节奏，继续巩固基础知识",
                    "尝试挑战更高难度的算法和项目",
                    "关注知识的实际应用场景",
                    "可以提前预习下一阶段的课程内容"
            );
        } else {
            return List.of(
                    "保持领先优势，尝试进阶课程",
                    "参与开源项目或实战项目锻炼工程能力",
                    "帮助其他同学解答问题，教学相长",
                    "关注行业动态，拓展技术视野"
            );
        }
    }

    private List<String> generateNextSteps(double avg) {
        if (avg == 0) {
            return List.of(
                    "完成第一个基础章节的学习",
                    "完成章节测试，检验学习效果",
                    "浏览课程讨论区，了解常见问题"
            );
        } else if (avg < 60) {
            return List.of(
                    "重新学习得分较低的章节",
                    "完成课后练习和编程作业",
                    "参加补考或重新测试巩固知识"
            );
        } else if (avg < 75) {
            return List.of(
                    "针对薄弱章节进行专项复习",
                    "完成综合练习题",
                    "准备即将到来的期末考试"
            );
        } else if (avg < 85) {
            return List.of(
                    "挑战高难度练习题",
                    "尝试完成综合项目",
                    "提前预习进阶内容"
            );
        } else {
            return List.of(
                    "尝试进阶课程或高级专题",
                    "参与实际项目开发",
                    "准备技术面试或竞赛"
            );
        }
    }

    @Operation(summary = "AI自动出题")
    @PostMapping("/generate-questions")
    @PreAuthorize("hasAuthority('ai:assistant')")
    public R<Map<String, Object>> generateQuestions(@RequestBody Map<String, Object> request) {
        String topic = (String) request.getOrDefault("topic", "Java基础");
        int count = (int) request.getOrDefault("count", 5);
        String difficulty = (String) request.getOrDefault("difficulty", "中等");

        String systemPrompt = "你是一个专业的出题老师。请根据指定主题、数量和难度，生成不重复的单选题。"
                + "必须返回纯 JSON 数组，不要包含 markdown 代码块标记或任何其他文字。"
                + "JSON 格式要求：[{\"question\": 题目文本, \"options\": A/B/C/D四个选项（每行一个，格式为 \"A. xxx\\nB. xxx\\nC. xxx\\nD. xxx\"）, \"answer\": 正确选项字母（如 \"B\"）}]"
                + "要求：题目互不相同，覆盖该主题的不同知识点，选项要有干扰性。";

        String userMsg = String.format("主题：%s，数量：%d，难度：%s", topic, count, difficulty);

        Map<String, Object> result = new HashMap<>();
        result.put("topic", topic);
        result.put("difficulty", difficulty);

        try {
            String aiReply = aiService.chatWithSystemPrompt(systemPrompt, userMsg);
            String json = aiReply;
            if (json.contains("[")) {
                json = json.substring(json.indexOf("["));
            }
            if (json.endsWith("]")) {
                json = json.substring(0, json.lastIndexOf("]") + 1);
            }
            List<Map<String, Object>> questions = objectMapper.readValue(json, List.class);
            // 为每道题补上序号
            for (int i = 0; i < questions.size(); i++) {
                questions.get(i).put("id", i + 1);
            }
            result.put("questions", questions);
            result.put("totalCount", questions.size());
            result.put("source", "ai");
        } catch (Exception e) {
            log.warn("AI 出题失败: {}", e.getMessage());
            return R.error("AI 出题失败: " + e.getMessage());
        }
        return R.ok(result);
    }

    @Operation(summary = "AI知识图谱分析")
    @GetMapping("/knowledge-graph")
    @PreAuthorize("hasAuthority('ai:assistant')")
    public R<Map<String, Object>> knowledgeGraph(@RequestParam Long studentId) {
        Map<String, Object> graph = new HashMap<>();
        graph.put("studentId", studentId);

        List<Map<String, Object>> nodes = new ArrayList<>();
        List<Map<String, Object>> edges = new ArrayList<>();

        // 1. 从数据库获取所有已发布的课程
        List<Course> courses = courseService.listCourses(1, 100, null, null, null, 1).getRecords();
        
        // 2. 将课程转换为知识图谱节点
        Map<Long, Course> courseMap = courses.stream()
                .collect(Collectors.toMap(Course::getId, c -> c));
        
        for (Course course : courses) {
            Map<String, Object> node = new HashMap<>();
            node.put("id", course.getId());
            node.put("name", course.getCourseName());
            node.put("category", course.getCategory());
            node.put("difficulty", course.getDifficulty());
            // 根据学生选课情况计算掌握度（这里简化处理，实际应该查询student_course表）
            node.put("mastery", RANDOM.nextInt(40) + 60); // 掌握度 60-100
            nodes.add(node);
        }

        // 3. 从数据库获取课程先修关系
        List<CoursePrerequisite> prerequisites = coursePrerequisiteService.getAllPrerequisites();
        
        for (CoursePrerequisite prerequisite : prerequisites) {
            // 确保源和目标课程都在节点中
            if (courseMap.containsKey(prerequisite.getCourseId()) && 
                courseMap.containsKey(prerequisite.getPrerequisiteId())) {
                Map<String, Object> edge = new HashMap<>();
                edge.put("source", prerequisite.getPrerequisiteId());
                edge.put("target", prerequisite.getCourseId());
                edge.put("relation", prerequisite.getRelationType());
                edge.put("description", prerequisite.getDescription());
                edge.put("confidence", prerequisite.getConfidence());
                edges.add(edge);
            }
        }

        graph.put("nodes", nodes);
        graph.put("edges", edges);
        return R.ok(graph);
    }

    @Operation(summary = "AI学习路径规划")
    @GetMapping("/learning-path")
    @PreAuthorize("hasAuthority('ai:assistant')")
    public R<Map<String, Object>> learningPath(@RequestParam Long studentId,
                                                @RequestParam String goal) {
        String systemPrompt = "你是一个专业的学习路径规划师。请根据用户的学习目标，生成一个详细的学习路径。"
                + "必须返回纯 JSON 数组，不要包含 markdown 代码块标记或任何其他文字。"
                + "JSON 格式要求：[{\"stage\": 阶段序号, \"name\": 阶段名称, \"duration\": 预计时长, \"content\": 具体学习内容描述}]"
                + "请规划 3-5 个阶段，每个阶段的 duration 用中文（如 '2周'、'1个月'），content 要详细具体。";

        String userMsg = "我的学习目标是：" + goal;

        Map<String, Object> result = new HashMap<>();
        result.put("studentId", studentId);
        result.put("goal", goal);

        try {
            String aiReply = aiService.chatWithSystemPrompt(systemPrompt, userMsg);
            // 提取 JSON 数组（兼容大模型返回带 markdown 代码块的情况）
            String json = aiReply;
            if (json.contains("[")) {
                json = json.substring(json.indexOf("["));
            }
            if (json.endsWith("]")) {
                json = json.substring(0, json.lastIndexOf("]") + 1);
            }
            List<?> stages = objectMapper.readValue(json, List.class);
            result.put("stages", stages);
            result.put("source", "ai");
        } catch (Exception e) {
            log.warn("AI 学习路径生成失败: {}", e.getMessage());
            return R.error("AI 学习路径生成失败: " + e.getMessage());
        }
        return R.ok(result);
    }

    // ========== 私有辅助方法 ==========

    private String generateAIAnswer(String question) {
        if (question.contains("Java") || question.contains("java")) {
            return "Java是一种广泛使用的面向对象编程语言，具有跨平台特性。"
                   + "Java的核心特点包括：\n1. 面向对象：支持封装、继承、多态\n"
                   + "2. 跨平台：通过JVM实现一次编写、到处运行\n"
                   + "3. 安全性：提供沙箱安全机制\n"
                   + "4. 多线程：内置多线程支持\n建议从基础语法开始学习，逐步深入框架开发。";
        } else if (question.contains("Spring") || question.contains("spring")) {
            return "Spring Boot是Spring框架的扩展，用于简化Spring应用开发。"
                   + "核心特性包括：\n1. 自动配置：根据依赖自动配置项目\n"
                   + "2. 起步依赖：简化依赖管理\n"
                   + "3. 内嵌服务器：无需部署WAR包\n"
                   + "4. Actuator：提供生产级监控功能\n"
                   + "建议从Spring Boot官方文档开始学习。";
        } else if (question.contains("数据库") || question.contains("SQL") || question.contains("MySQL")) {
            return "MySQL是目前最流行的开源关系型数据库之一。"
                   + "学习重点包括：\n1. SQL基础：增删改查、聚合函数\n"
                   + "2. 索引优化：B+树索引、覆盖索引\n"
                   + "3. 事务管理：ACID特性、隔离级别\n"
                   + "4. 表设计：三大范式、反范式设计\n建议结合EXPLAIN分析查询性能。";
        }
        return "感谢你的提问！作为AI智能教学助手，我建议你从基础知识开始系统学习。"
               + "如果在学习过程中遇到困难，可以：\n"
               + "1. 查看课程文档和视频资料\n"
               + "2. 在讨论区与同学交流\n"
               + "3. 完成课后练习巩固知识\n"
               + "4. 向老师请教疑难问题\n继续加油！";
    }

    private List<Map<String, Object>> generateMockLearningPath(String goal) {
        log.info("使用本地 Mock 生成学习路径，目标: {}", goal);
        List<Map<String, Object>> stages = new ArrayList<>();

        if (goal == null || goal.isEmpty()) {
            goal = "Java高级工程师";
        }

        if (goal.toLowerCase().contains("java") || goal.toLowerCase().contains("后端") || goal.toLowerCase().contains("spring")) {
            stages.add(Map.of("stage", 1, "name", "Java 基础夯实", "duration", "3周",
                    "content", "系统学习 Java 基本语法、面向对象思想（封装、继承、多态）、集合框架、异常处理和 IO 流。完成 50+ 基础练习题，掌握常用 API 的使用。"));
            stages.add(Map.of("stage", 2, "name", "数据库与 SQL", "duration", "2周",
                    "content", "学习 MySQL 数据库操作、SQL 语句编写、索引优化、事务管理。了解 JDBC 和数据库连接池的使用。"));
            stages.add(Map.of("stage", 3, "name", "Web 开发入门", "duration", "3周",
                    "content", "学习 Servlet/JSP 基础、HTTP 协议、RESTful API 设计。掌握前端基础（HTML/CSS/JavaScript），理解前后端交互。"));
            stages.add(Map.of("stage", 4, "name", "Spring 框架全家桶", "duration", "4周",
                    "content", "深入学习 Spring Core（IoC/DI/AOP）、Spring MVC、Spring Boot 自动配置。学习 MyBatis/MyBatis-Plus 数据库操作。完成一个完整的 CRUD 项目。"));
            stages.add(Map.of("stage", 5, "name", "项目实战与进阶", "duration", "4周",
                    "content", "完成 2-3 个综合项目（如电商系统、博客平台），学习 Redis 缓存、消息队列、Docker 部署。阅读开源项目源码，建立自己的技术博客。"));
        } else if (goal.toLowerCase().contains("前端") || goal.toLowerCase().contains("vue") || goal.toLowerCase().contains("react")) {
            stages.add(Map.of("stage", 1, "name", "前端基础", "duration", "3周",
                    "content", "系统学习 HTML5、CSS3、JavaScript ES6+ 语法。掌握 Flex/Grid 布局、响应式设计和浏览器调试技巧。"));
            stages.add(Map.of("stage", 2, "name", "框架学习", "duration", "3周",
                    "content", "学习 Vue3 Composition API、React Hooks（根据你的选择）。掌握组件化开发、路由管理、状态管理（Pinia/Redux）。"));
            stages.add(Map.of("stage", 3, "name", "工程化与工具链", "duration", "2周",
                    "content", "学习 Webpack/Vite 构建工具、ESLint 代码规范、Git 版本控制。了解 npm 包管理和 Monorepo 架构。"));
            stages.add(Map.of("stage", 4, "name", "TypeScript 与进阶", "duration", "3周",
                    "content", "学习 TypeScript 类型系统、泛型、装饰器。学习性能优化、SSR 服务端渲染、单元测试。"));
            stages.add(Map.of("stage", 5, "name", "全栈与部署", "duration", "3周",
                    "content", "学习 Node.js 后端基础、数据库操作。完成全栈项目并部署到云服务器（Nginx + PM2）。建立个人作品集网站。"));
        } else {
            stages.add(Map.of("stage", 1, "name", "编程基础", "duration", "3周",
                    "content", "选择一门编程语言（推荐 Python 或 Java），系统学习基本语法、数据类型、控制流程、函数和面向对象编程。"));
            stages.add(Map.of("stage", 2, "name", "数据结构与算法", "duration", "4周",
                    "content", "学习数组、链表、栈、队列、树、图等数据结构。掌握排序、查找、动态规划等常用算法。每天刷 2-3 道 LeetCode。"));
            stages.add(Map.of("stage", 3, "name", "数据库基础", "duration", "2周",
                    "content", "学习关系型数据库（MySQL）和非关系型数据库（Redis/MongoDB）的基本操作和 SQL 语句。"));
            stages.add(Map.of("stage", 4, "name", "框架与工具", "duration", "4周",
                    "content", "根据方向学习对应的开发框架（Web/移动端/数据分析）。掌握版本控制（Git）、Linux 基本命令和开发环境搭建。"));
            stages.add(Map.of("stage", 5, "name", "项目实战", "duration", "4周",
                    "content", "完成 2-3 个完整项目，从需求分析、设计、编码到测试部署全流程实践。总结学习笔记，准备技术面试。"));
        }

        return stages;
    }

    private List<Map<String, Object>> generateQuestions(String topic, int count, String difficulty) {
        List<Map<String, Object>> questions = new ArrayList<>();

        String[][] questionBank = {
            {"Java中 == 和 equals() 的区别是什么？", "A. ==比较引用，equals比较值\nB. ==比较值，equals比较引用\nC. 两者完全相同\nD. 两者完全不同", "A"},
            {"下列哪个不是Java的基本数据类型？", "A. int\nB. String\nC. boolean\nD. double", "B"},
            {"Spring Boot的自动配置原理基于什么？", "A. @Autowired\nB. @Conditional\nC. @ComponentScan\nD. @ConfigurationProperties", "B"},
            {"MySQL中，哪种索引类型支持最左前缀原则？", "A. Hash索引\nB. B+Tree索引\nC. Full-text索引\nD. R-tree索引", "B"},
            {"关于多线程，以下说法正确的是？", "A. synchronized是悲观锁\nB. volatile保证原子性\nC. Lock不支持中断\nD. ThreadLocal是全局变量", "A"},
            {"以下哪个是Java 8的新特性？", "A. 泛型\nB. Lambda表达式\nC. 注解\nD. 枚举", "B"},
            {"HTTP协议中，200状态码表示什么？", "A. 重定向\nB. 请求成功\nC. 服务器错误\nD. 未授权", "B"},
            {"在Vue3中，ref和reactive的区别是？", "A. ref用于基本类型，reactive用于对象\nB. 两者完全相同\nC. ref不能用于对象\nD. reactive不能用于数组", "A"}
        };

        for (int i = 0; i < Math.min(count, questionBank.length); i++) {
            String[] q = questionBank[RANDOM.nextInt(questionBank.length)];
            Map<String, Object> question = new LinkedHashMap<>();
            question.put("id", i + 1);
            question.put("topic", topic);
            question.put("difficulty", difficulty);
            question.put("question", q[0]);
            question.put("options", q[1]);
            question.put("answer", q[2]);
            question.put("score", 10);
            questions.add(question);
        }
        return questions;
    }
}
