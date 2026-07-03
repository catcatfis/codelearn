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
     * 优先级：配置文件 > HTTPS_PROXY/HTTP_PROXY 环境变量 > 无代理
     */
    private HttpClient createHttpClient() {
        HttpClient.Builder builder = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(aiProperties.getConnectTimeout()));

        String proxyHost = aiProperties.getProxyHost();
        int proxyPort = aiProperties.getProxyPort();

        // 如果配置文件中没有代理，尝试读取系统环境变量
        if ((proxyHost == null || proxyHost.isEmpty() || proxyPort <= 0)) {
            String envProxy = System.getenv("HTTPS_PROXY");
            if (envProxy == null || envProxy.isEmpty()) {
                envProxy = System.getenv("HTTP_PROXY");
            }
            if (envProxy != null && !envProxy.isEmpty()) {
                try {
                    // 解析环境变量格式: http://host:port 或 host:port
                    String url = envProxy.trim();
                    if (url.contains("://")) {
                        url = url.substring(url.indexOf("://") + 3);
                    }
                    String[] parts = url.split(":");
                    proxyHost = parts[0];
                    proxyPort = Integer.parseInt(parts[1].replaceAll("/", ""));
                    log.info("AI 服务从环境变量读取代理: {}:{}", proxyHost, proxyPort);
                } catch (Exception e) {
                    log.warn("解析代理环境变量失败: {}", envProxy);
                }
            }
        }

        // 配置代理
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
                        errMsg += " (" + cause.getClass().getSimpleName() + ": " + cause.getMessage() + ")";
                        break;
                    }
                    cause = cause.getCause();
                }
                log.error("AI 流式调用异常: {}", errMsg, e);
                try {
                    emitter.send(SseEmitter.event()
                            .name("error")
                            .data("AI 服务异常: " + errMsg));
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
                return "AI 服务暂时不可用，请稍后再试。";
            }

            JsonNode jsonNode = objectMapper.readTree(response.body());
            JsonNode choices = jsonNode.get("choices");
            if (choices != null && choices.size() > 0) {
                JsonNode message = choices.get(0).get("message");
                if (message != null && message.has("content")) {
                    return message.get("content").asText();
                }
            }
            return "AI 未能生成有效回复，请重新提问。";

        } catch (Exception e) {
            String errMsg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            log.error("AI 同步调用异常: {}", errMsg, e);
            return "AI 服务异常: " + errMsg;
        }
    }

    /**
     * 使用自定义 System Prompt 调用大模型
     * 当 API 不可用时，如果启用了 mock 模式则返回本地生成的内容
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
                return "AI API 返回错误(状态码" + response.statusCode() + "): " +
                       (response.body() != null ? response.body().substring(0, Math.min(200, response.body().length())) : "无响应");
            }

            JsonNode jsonNode = objectMapper.readTree(response.body());
            JsonNode choices = jsonNode.get("choices");
            if (choices != null && choices.size() > 0) {
                JsonNode message = choices.get(0).get("message");
                if (message != null && message.has("content")) {
                    return message.get("content").asText();
                }
            }
            log.error("AI API 响应格式异常: {}", response.body());
            return "AI API 返回了异常格式的响应";
        } catch (Exception e) {
            String errMsg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            log.error("AI 自定义Prompt调用异常: {}", errMsg, e);
            // 如果启用了 mock 模式，不返回错误，而是让调用方处理
            if (aiProperties.isMockEnabled()) {
                log.info("Mock 模式已启用，将使用本地生成内容");
                return null;
            }
            return "AI 调用异常: " + errMsg;
        }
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
