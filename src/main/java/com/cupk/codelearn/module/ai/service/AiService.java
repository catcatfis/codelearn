package com.cupk.codelearn.module.ai.service;

import com.cupk.codelearn.module.ai.config.AiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * AI 大模型服务
 * 调用 OpenAI 兼容格式的 API，支持流式（SSE）和同步两种模式
 * 当 API 不可用时，自动降级到本地 Mock 生成
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiService {

    private final AiProperties aiProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostConstruct
    public void init() {
        log.info("========== AI 服务配置 ==========");
        log.info("API URL: {}", aiProperties.getApiUrl());
        log.info("模型: {}", aiProperties.getModel());
        log.info("连接超时: {}s", aiProperties.getConnectTimeout());
        log.info("请求超时: {}s", aiProperties.getRequestTimeout());

        // 检测代理配置
        String proxyHost = aiProperties.getProxyHost();
        int proxyPort = aiProperties.getProxyPort();
        if (proxyHost == null || proxyHost.isEmpty() || proxyPort <= 0) {
            String envProxy = System.getenv("HTTPS_PROXY");
            if (envProxy == null || envProxy.isEmpty()) {
                envProxy = System.getenv("HTTP_PROXY");
            }
            if (envProxy != null && !envProxy.isEmpty()) {
                log.info("系统代理: {}", envProxy);
            } else {
                log.warn("未配置代理！如果无法访问外网，AI 服务将超时。");
            }
        } else {
            log.info("配置文件代理: {}:{}", proxyHost, proxyPort);
        }
        log.info("================================");
    }

    /**
     * 创建 HttpClient，支持代理配置
     * 仅使用配置文件中显式设置的代理，不自动读取环境变量
     * （Windows 环境变量的代理通常给 PowerShell 用，Java 直连即可）
     */
    private HttpClient createHttpClient() {
        HttpClient.Builder builder = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(aiProperties.getConnectTimeout()));

        // 仅使用配置文件中显式配置的代理
        String proxyHost = aiProperties.getProxyHost();
        int proxyPort = aiProperties.getProxyPort();

        if (proxyHost != null && !proxyHost.isEmpty() && proxyPort > 0) {
            builder.proxy(ProxySelector.of(new InetSocketAddress(proxyHost, proxyPort)));
            log.info("AI 服务使用代理: {}:{}", proxyHost, proxyPort);
        }

        return builder.build();
    }

    /**
     * 流式调用大模型，通过 SseEmitter 实时推送 token 到前端
     */
    public SseEmitter chatStream(String userMessage) {
        SseEmitter emitter = new SseEmitter(300_000L);

        CompletableFuture.runAsync(() -> {
            try {
                String requestBody = buildRequestBody(userMessage, true);
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(aiProperties.getApiUrl()))
                        .header("Content-Type", "application/json")
                        .header("Authorization", "Bearer " + aiProperties.getApiKey())
                        .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                        .timeout(Duration.ofSeconds(aiProperties.getRequestTimeout()))
                        .build();

                HttpClient client = createHttpClient();
                HttpResponse<java.io.InputStream> response = client.send(request,
                        HttpResponse.BodyHandlers.ofInputStream());

                if (response.statusCode() != 200) {
                    String errorBody = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
                    log.error("AI API 调用失败，状态码: {}, 响应: {}", response.statusCode(), errorBody);
                    emitter.send(SseEmitter.event()
                            .name("error")
                            .data("AI 服务调用失败，状态码: " + response.statusCode()));
                    emitter.complete();
                    return;
                }

                // 逐行读取 SSE 流
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.isEmpty()) continue;
                        if ("data: [DONE]".equals(line.trim())) {
                            emitter.send(SseEmitter.event().name("done").data("[DONE]"));
                            break;
                        }
                        if (line.startsWith("data: ")) {
                            String jsonStr = line.substring(6).trim();
                            try {
                                JsonNode jsonNode = objectMapper.readTree(jsonStr);
                                JsonNode choices = jsonNode.get("choices");
                                if (choices != null && choices.size() > 0) {
                                    JsonNode delta = choices.get(0).get("delta");
                                    if (delta != null && delta.has("content")) {
                                        JsonNode contentNode = delta.get("content");
                                        // 跳过 null content（流式开头的 role 事件）
                                        if (contentNode.isNull() || contentNode.isMissingNode()) {
                                            continue;
                                        }
                                        String content = contentNode.asText("");
                                        if (!content.isEmpty()) {
                                            emitter.send(SseEmitter.event()
                                                    .name("message")
                                                    .data(content));
                                        }
                                    }
                                }
                            } catch (Exception e) {
                                log.debug("解析 SSE 数据跳过: {}", jsonStr);
                            }
                        }
                    }
                }
                emitter.complete();

            } catch (Exception e) {
                String errMsg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                // 获取根本原因
                Throwable cause = e.getCause();
                while (cause != null && cause != e) {
                    if (cause.getMessage() != null) {
                        errMsg += " [根本原因: " + cause.getClass().getSimpleName() + " - " + cause.getMessage() + "]";
                        break;
                    }
                    cause = cause.getCause();
                }
                log.error("AI 流式调用异常: {}", errMsg, e);
                try {
                    String detail = "AI 连接失败: " + errMsg
                            + "\n可能原因：1. API Key 无效或过期；2. 网络无法访问 " + aiProperties.getApiUrl()
                            + "；3. 代理配置不正确；4. 请求超时。";
                    emitter.send(SseEmitter.event().name("error").data(detail));
                    emitter.complete();
                } catch (Exception ex) {
                    emitter.completeWithError(ex);
                }
            }
        });

        emitter.onTimeout(() -> {
            log.warn("AI SSE 连接超时");
            emitter.complete();
        });
        emitter.onError(e -> log.debug("AI SSE 连接错误: {}", e.getMessage()));

        return emitter;
    }

    /**
     * 同步调用大模型，返回完整回复
     * 连接失败时抛出异常，由上层返回具体错误原因
     */
    public String chat(String userMessage) {
        try {
            String requestBody = buildRequestBody(userMessage, false);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(aiProperties.getApiUrl()))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + aiProperties.getApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                    .timeout(Duration.ofSeconds(aiProperties.getRequestTimeout()))
                    .build();

            HttpClient client = createHttpClient();
            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() != 200) {
                log.error("AI API 调用失败，状态码: {}, 响应: {}", response.statusCode(), response.body());
                throw new RuntimeException("AI API 返回错误 (HTTP " + response.statusCode() + "): " +
                        (response.body() != null ? response.body().substring(0, Math.min(300, response.body().length())) : "无响应内容"));
            }

            JsonNode jsonNode = objectMapper.readTree(response.body());
            JsonNode choices = jsonNode.get("choices");
            if (choices != null && choices.size() > 0) {
                JsonNode message = choices.get(0).get("message");
                if (message != null && message.has("content")) {
                    return message.get("content").asText();
                }
            }
            throw new RuntimeException("AI API 返回了异常格式的响应，未找到有效回复内容");

        } catch (RuntimeException re) {
            throw re;
        } catch (Exception e) {
            String errMsg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            Throwable cause = e.getCause();
            while (cause != null && cause != e) {
                if (cause.getMessage() != null) {
                    errMsg += " [根本原因: " + cause.getClass().getSimpleName() + " - " + cause.getMessage() + "]";
                    break;
                }
                cause = cause.getCause();
            }
            log.error("AI 同步调用异常: {}", errMsg, e);
            throw new RuntimeException("AI 连接失败: " + errMsg + "\n可能原因：1. API Key 无效或过期；2. 网络无法访问 " + aiProperties.getApiUrl() + "；3. 代理配置不正确；4. 请求超时。", e);
        }
    }

    /**
     * 使用自定义 System Prompt 调用大模型
     * 连接失败时抛出异常，返回具体错误原因
     */
    public String chatWithSystemPrompt(String systemPrompt, String userMessage) {
        try {
            String requestBody = buildRequestBodyWithSystem(systemPrompt, userMessage, false);
            log.info("AI 请求 URL: {}, 模型: {}", aiProperties.getApiUrl(), aiProperties.getModel());

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(aiProperties.getApiUrl()))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + aiProperties.getApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                    .timeout(Duration.ofSeconds(aiProperties.getRequestTimeout()))
                    .build();

            HttpClient client = createHttpClient();
            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() != 200) {
                log.error("AI API 调用失败，状态码: {}, 响应: {}", response.statusCode(),
                        response.body() != null ? response.body().substring(0, Math.min(500, response.body().length())) : "null");
                throw new RuntimeException("AI API 返回错误 (HTTP " + response.statusCode() + "): " +
                        (response.body() != null ? response.body().substring(0, Math.min(300, response.body().length())) : "无响应"));
            }

            JsonNode jsonNode = objectMapper.readTree(response.body());
            JsonNode choices = jsonNode.get("choices");
            if (choices != null && choices.size() > 0) {
                JsonNode message = choices.get(0).get("message");
                if (message != null && message.has("content")) {
                    return message.get("content").asText();
                }
            }
            throw new RuntimeException("AI API 返回了异常格式的响应，未找到有效回复内容");
        } catch (RuntimeException re) {
            throw re;
        } catch (Exception e) {
            String errMsg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            Throwable cause = e.getCause();
            while (cause != null && cause != e) {
                if (cause.getMessage() != null) {
                    errMsg += " [根本原因: " + cause.getClass().getSimpleName() + " - " + cause.getMessage() + "]";
                    break;
                }
                cause = cause.getCause();
            }
            log.error("AI 自定义Prompt调用异常: {}", errMsg, e);
            throw new RuntimeException("AI 连接失败: " + errMsg + "\n可能原因：1. API Key 无效或过期；2. 网络无法访问 " + aiProperties.getApiUrl() + "；3. 代理配置不正确；4. 请求超时。", e);
        }
    }

    /**
     * 当 AI API 不可用时，根据关键词生成本地回答
     */
    public String generateLocalAnswer(String question) {
        String q = question.toLowerCase();
        if (q.contains("java")) {
            return "Java是一种广泛使用的面向对象编程语言，具有跨平台特性。核心特点包括：\n1. 面向对象：支持封装、继承、多态\n2. 跨平台：通过JVM实现一次编写、到处运行\n3. 安全性：提供沙箱安全机制\n4. 多线程：内置多线程支持\n建议从基础语法开始学习，逐步深入框架开发。";
        } else if (q.contains("spring")) {
            return "Spring Boot是Spring框架的扩展，用于简化Spring应用开发。核心特性包括：\n1. 自动配置：根据依赖自动配置项目\n2. 起步依赖：简化依赖管理\n3. 内嵌服务器：无需部署WAR包\n4. Actuator：提供生产级监控功能\n建议从Spring Boot官方文档开始学习。";
        } else if (q.contains("python")) {
            return "Python是一种简洁优雅的高级编程语言，广泛应用于数据分析、人工智能、Web开发等领域。特点：语法简洁、丰富的标准库、跨平台。建议从基础语法、列表、字典开始学起。";
        } else if (q.contains("数据库") || q.contains("sql") || q.contains("mysql")) {
            return "MySQL是目前最流行的开源关系型数据库之一。学习重点包括：\n1. SQL基础：增删改查、聚合函数\n2. 索引优化：B+树索引、覆盖索引\n3. 事务管理：ACID特性、隔离级别\n4. 表设计：三大范式、反范式设计\n建议结合EXPLAIN分析查询性能。";
        } else if (q.contains("前端") || q.contains("vue") || q.contains("react") || q.contains("html") || q.contains("css") || q.contains("javascript") || q.contains("js")) {
            return "前端开发是构建Web用户界面的技术领域。核心技术栈：HTML（结构）、CSS（样式）、JavaScript（交互）。现代前端框架推荐Vue3或React，配合TypeScript和工程化工具（Vite/Webpack）使用。";
        } else if (q.contains("算法") || q.contains("数据结构") || q.contains("排序") || q.contains("leetcode")) {
            return "数据结构与算法是编程的基础。核心数据结构：数组、链表、栈、队列、树、图。常用算法：排序（快速排序、归并排序）、查找（二分查找）、动态规划、递归。建议每天刷2-3道LeetCode，循序渐进。";
        } else if (q.contains("linux") || q.contains("git") || q.contains("docker") || q.contains("部署")) {
            return "开发工具链是工程师的必备技能。Git用于版本控制（掌握add/commit/branch/merge/rebase）；Linux掌握常用命令（ls/cd/grep/ps/curl）；Docker用于容器化部署。这些工具能大幅提升开发效率。";
        } else if (q.contains("面试") || q.contains("工作") || q.contains("求职") || q.contains("简历")) {
            return "技术面试通常考察：\n1. 基础知识点（语言特性、框架原理）\n2. 算法题（LeetCode中等难度）\n3. 项目经验（STAR法则描述）\n4. 系统设计（高并发、数据库优化）\n建议提前准备，多模拟面试。";
        }
        return "感谢你的提问！作为AI智能教学助手，我建议你从基础知识开始系统学习。如果在学习过程中遇到困难，可以：\n1. 查看课程文档和视频资料\n2. 在讨论区与同学交流\n3. 完成课后练习巩固知识\n4. 向老师请教疑难问题\n继续加油！";
    }

    /**
     * 本地 Mock 生成试题（当 AI API 不可用时使用）
     */
    public List<Map<String, Object>> generateMockQuestions(String topic, int count, String difficulty) {
        log.info("使用本地 Mock 生成试题，主题: {}, 数量: {}, 难度: {}", topic, count, difficulty);
        List<Map<String, Object>> questions = new ArrayList<>();

        // 基于主题的题库
        Map<String, List<Map<String, Object>>> topicBank = new HashMap<>();

        // Java 基础题库
        topicBank.put("java", List.of(
                Map.of("question", "Java 中 String 类是不可变的，以下哪个说法是正确的？",
                        "options", "A. String 对象创建后可以被修改\nB. String 对象创建后内容不可变\nC. String 不是引用类型\nD. String 存储在栈内存中",
                        "answer", "B"),
                Map.of("question", "以下哪个不是 Java 的基本数据类型？",
                        "options", "A. int\nB. boolean\nC. String\nD. double",
                        "answer", "C"),
                Map.of("question", "Java 中接口和抽象类的主要区别是什么？",
                        "options", "A. 接口可以有构造方法\nB. 抽象类不能被继承\nC. 接口中的方法默认是 public abstract\nD. 抽象类不能包含普通方法",
                        "answer", "C"),
                Map.of("question", "以下哪个关键字用于实现多态？",
                        "options", "A. static\nB. final\nC. extends / implements\nD. private",
                        "answer", "C"),
                Map.of("question", "Java 中 ArrayList 和 LinkedList 的主要区别是什么？",
                        "options", "A. ArrayList 适合频繁插入删除\nB. LinkedList 适合随机访问\nC. ArrayList 基于数组实现\nD. 两者线程安全",
                        "answer", "C")
        ));

        // Python 基础题库
        topicBank.put("python", List.of(
                Map.of("question", "Python 中列表和元组的主要区别是什么？",
                        "options", "A. 列表是有序的\nB. 元组是不可变的\nC. 元组可以包含不同类型的元素\nD. 列表使用圆括号",
                        "answer", "B"),
                Map.of("question", "以下哪个函数用于获取列表的长度？",
                        "options", "A. size()\nB. length()\nC. len()\nD. count()",
                        "answer", "C"),
                Map.of("question", "Python 中字典的键必须是？",
                        "options", "A. 列表类型\nB. 可变类型\nC. 不可变类型\nD. 任意类型",
                        "answer", "C"),
                Map.of("question", "以下哪个不是 Python 的循环语句？",
                        "options", "A. for\nB. while\nC. do-while\nD. 列表推导式",
                        "answer", "C"),
                Map.of("question", "Python 中装饰器的作用是什么？",
                        "options", "A. 增加代码行数\nB. 在不修改原函数的情况下扩展功能\nC. 替代继承\nD. 提高运行速度",
                        "answer", "B")
        ));

        // 通用编程题库（默认）
        List<Map<String, Object>> defaultBank = List.of(
                Map.of("question", "在编程中，什么是变量？",
                        "options", "A. 不可改变的数据\nB. 用于存储数据的命名容器\nC. 程序的入口点\nD. 一种数据类型",
                        "answer", "B"),
                Map.of("question", "以下哪个是条件语句？",
                        "options", "A. for\nB. if / else\nC. while\nD. function",
                        "answer", "B"),
                Map.of("question", "什么是递归？",
                        "options", "A. 循环的一种\nB. 函数调用自身\nC. 多线程技术\nD. 数据库查询方式",
                        "answer", "B"),
                Map.of("question", "以下哪个数据结构遵循先进先出（FIFO）原则？",
                        "options", "A. 栈\nB. 队列\nC. 数组\nD. 链表",
                        "answer", "B"),
                Map.of("question", "什么是时间复杂度 O(n) 的含义？",
                        "options", "A. 执行时间与输入规模无关\nB. 执行时间与输入规模成正比\nC. 执行时间是固定的\nD. 执行时间与输入规模的平方成正比",
                        "answer", "B"),
                Map.of("question", "在面向对象编程中，封装的主要目的是？",
                        "options", "A. 增加代码量\nB. 隐藏实现细节，保护数据\nC. 提高运行速度\nD. 减少内存使用",
                        "answer", "B"),
                Map.of("question", "以下哪个排序算法的平均时间复杂度是 O(n log n)？",
                        "options", "A. 冒泡排序\nB. 快速排序\nC. 插入排序\nD. 选择排序",
                        "answer", "B"),
                Map.of("question", "什么是死锁？",
                        "options", "A. 程序崩溃\nB. 两个或多个线程互相等待对方释放资源\nC. 内存泄漏\nD. CPU 过载",
                        "answer", "B")
        );

        // 根据主题选择题库
        String key = topic.toLowerCase();
        List<Map<String, Object>> bank;
        if (key.contains("java")) {
            bank = topicBank.get("java");
        } else if (key.contains("python")) {
            bank = topicBank.get("python");
        } else {
            bank = defaultBank;
        }

        // 按需求数量返回题目
        int limit = Math.min(count, bank.size());
        for (int i = 0; i < limit; i++) {
            Map<String, Object> q = new HashMap<>(bank.get(i));
            q.put("id", i + 1);
            // 根据难度调整题目描述
            if ("困难".equals(difficulty)) {
                q.put("question", "【困难】" + q.get("question"));
            } else if ("简单".equals(difficulty)) {
                q.put("question", "【简单】" + q.get("question"));
            }
            questions.add(q);
        }

        return questions;
    }

    /**
     * 构建带自定义 System Prompt 的请求体
     */
    private String buildRequestBodyWithSystem(String systemPrompt, String userMessage, boolean stream) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", aiProperties.getModel());
            root.put("max_tokens", aiProperties.getMaxTokens());
            root.put("temperature", aiProperties.getTemperature());
            root.put("stream", stream);

            ArrayNode messages = objectMapper.createArrayNode();

            ObjectNode sysMsg = objectMapper.createObjectNode();
            sysMsg.put("role", "system");
            sysMsg.put("content", systemPrompt);
            messages.add(sysMsg);

            ObjectNode userMsg = objectMapper.createObjectNode();
            userMsg.put("role", "user");
            userMsg.put("content", userMessage);
            messages.add(userMsg);

            root.set("messages", messages);
            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("构建请求体失败", e);
        }
    }

    /**
     * 构建 OpenAI 兼容格式的请求体
     */
    private String buildRequestBody(String userMessage, boolean stream) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", aiProperties.getModel());
            root.put("max_tokens", aiProperties.getMaxTokens());
            root.put("temperature", aiProperties.getTemperature());
            root.put("stream", stream);

            ArrayNode messages = objectMapper.createArrayNode();

            ObjectNode systemMsg = objectMapper.createObjectNode();
            systemMsg.put("role", "system");
            systemMsg.put("content", aiProperties.getSystemPrompt());
            messages.add(systemMsg);

            ObjectNode userMsg = objectMapper.createObjectNode();
            userMsg.put("role", "user");
            userMsg.put("content", userMessage);
            messages.add(userMsg);

            root.set("messages", messages);
            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("构建请求体失败", e);
        }
    }
}
