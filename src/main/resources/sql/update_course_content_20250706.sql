-- ============================================================
-- 课程数据内容填充脚本
-- 为现有课程添加封面、丰富描述、章节文档内容和视频
-- ============================================================

-- -----------------------------------------------------------
-- 1. 更新课程封面和详细描述
-- -----------------------------------------------------------

UPDATE `t_course` SET
    `cover_url` = 'https://picsum.photos/seed/javacourse/800/450',
    `description` = '本课程是一门全面系统的 Java 编程入门到进阶课程，适合零基础学员和有一定编程经验希望深入学习 Java 的开发者。\n\n课程内容涵盖：\n- Java 语言基础：数据类型、运算符、流程控制\n- 面向对象编程：类与对象、继承、多态、接口、抽象类\n- 集合框架：List、Map、Set、Stream 流操作\n- 异常处理、IO 流、反射机制\n- 多线程与并发编程\n- 网络编程基础\n\n通过大量实战案例和项目练习，帮助学员建立扎实的 Java 编程能力，为后续学习 Spring 框架和企业级开发打下坚实基础。'
WHERE `id` = 1;

UPDATE `t_course` SET
    `cover_url` = 'https://picsum.photos/seed/springboot3/800/450',
    `description` = '深入学习 Spring Boot 3.x 框架，掌握现代化企业级应用开发的核心技能。本课程基于最新的 Spring Boot 3.x 和 JDK 21，涵盖从基础到高级的完整知识体系。\n\n课程内容涵盖：\n- Spring Boot 快速入门与项目搭建\n- 自动配置原理与自定义 Starter\n- Spring Data JPA 与 MyBatis-Plus 数据访问\n- RESTful API 设计与 Swagger 文档\n- Spring Security 安全框架与 JWT 认证\n- 全局异常处理与日志管理\n- 微服务架构基础与 Spring Cloud Gateway\n\n课程配套完整的企业级项目实战，带你从零搭建一个可投产的后端服务。'
WHERE `id` = 2;

UPDATE `t_course` SET
    `cover_url` = 'https://picsum.photos/seed/vue3front/800/450',
    `description` = '从零开始学习 Vue3 框架，结合 Element Plus 组件库，打造现代化、响应式的前端应用。本课程采用最新的 Vue3 Composition API 风格，让你掌握前端开发的主流技术栈。\n\n课程内容涵盖：\n- Vue3 新特性与组合式 API（Composition API）\n- 响应式系统：ref、reactive、computed、watch\n- 组件化开发：组件注册、Props、Emit、插槽\n- Vue Router 路由管理与导航守卫\n- Pinia 状态管理\n- Element Plus 组件库实战\n- Axios 网络请求封装与拦截器\n- 项目实战：后台管理系统开发\n\n课程注重实战，每章都有配套练习项目，帮助你快速上手 Vue3 生态。'
WHERE `id` = 3;

UPDATE `t_course` SET
    `cover_url` = 'https://picsum.photos/seed/dsalgo/800/450',
    `description` = '系统学习计算机科学中最核心的数据结构与经典算法，提升编程思维和解决复杂问题的能力。本课程是程序员进阶的必修课，也是大厂面试的必备知识。\n\n课程内容涵盖：\n- 基础数据结构：数组、链表、栈、队列、树、图\n- 经典排序算法：冒泡、选择、插入、归并、快速排序\n- 查找算法：二分查找、哈希查找、二叉搜索树\n- 动态规划：背包问题、最长公共子序列、最短路径\n- 贪心算法与分治策略\n- 图论算法：DFS、BFS、Dijkstra、Floyd\n-  LeetCode 高频真题精讲\n\n通过可视化演示和大量编码练习，帮助你真正理解算法本质，从容应对技术面试。'
WHERE `id` = 4;

UPDATE `t_course` SET
    `cover_url` = 'https://picsum.photos/seed/pythondata/800/450',
    `description` = '使用 Python 进行数据分析、可视化和机器学习入门，掌握数据科学领域的核心工具和方法。本课程适合希望转型数据分析或提升数据处理能力的学员。\n\n课程内容涵盖：\n- Python 数据分析环境搭建：Anaconda、Jupyter Notebook\n- NumPy 数值计算与数组操作\n- Pandas 数据处理：清洗、转换、聚合\n- Matplotlib 与 Seaborn 数据可视化\n- 时间序列数据分析\n- 机器学习入门：Scikit-learn 使用\n- 分类、回归、聚类算法实战\n- 数据分析项目：用户行为分析、销售预测\n\n课程配套真实数据集和完整项目代码，让你学完就能上手实际工作。'
WHERE `id` = 5;

UPDATE `t_course` SET
    `cover_url` = 'https://picsum.photos/seed/mysqldeep/800/450',
    `description` = '深入理解 MySQL 数据库底层原理，掌握 SQL 优化、索引设计、事务管理、高可用架构等高级特性。本课程适合有一定 SQL 基础，希望成为数据库专家的开发者。\n\n课程内容涵盖：\n- MySQL 体系结构与存储引擎\n- SQL 语句优化与执行计划分析\n- 索引原理与设计：B+树、覆盖索引、最左前缀\n- 事务与锁机制：ACID、隔离级别、行锁、表锁\n- InnoDB 存储引擎原理\n- 主从复制与读写分离架构\n- 分库分表与中间件方案\n- 数据库监控与性能调优\n\n课程结合大量生产环境案例，帮助你掌握 MySQL 在企业级应用中的最佳实践。'
WHERE `id` = 6;


-- -----------------------------------------------------------
-- 2. 为课程1（Java）现有章节添加文档内容
-- -----------------------------------------------------------

UPDATE `t_chapter` SET `content` = '<h2>Java 发展史</h2>
<p>Java 语言由 Sun Microsystems 公司于 1995 年推出，最初名为 Oak，后改名为 Java。其设计理念是"一次编写，到处运行"（Write Once, Run Anywhere）。</p>
<h3>JDK 安装与配置</h3>
<ol>
<li>下载 JDK 21（LTS 长期支持版本）</li>
<li>配置环境变量：JAVA_HOME 和 PATH</li>
<li>验证安装：命令行输入 <code>java -version</code></li>
</ol>
<h3>第一个 Java 程序</h3>
<pre><code>public class HelloWorld {
    public static void main(String[] args) {
        System.out.println("Hello, World!");
    }
}</code></pre>
<p>使用 <code>javac HelloWorld.java</code> 编译，<code>java HelloWorld</code> 运行。</p>'
WHERE `id` = 2;

UPDATE `t_chapter` SET `content` = '<h2>基本数据类型</h2>
<p>Java 有 8 种基本数据类型：</p>
<table border="1" cellpadding="8">
<tr><th>类型</th><th>大小</th><th>默认值</th><th>范围</th></tr>
<tr><td>byte</td><td>1字节</td><td>0</td><td>-128 ~ 127</td></tr>
<tr><td>short</td><td>2字节</td><td>0</td><td>-32768 ~ 32767</td></tr>
<tr><td>int</td><td>4字节</td><td>0</td><td>-2^31 ~ 2^31-1</td></tr>
<tr><td>long</td><td>8字节</td><td>0L</td><td>-2^63 ~ 2^63-1</td></tr>
<tr><td>float</td><td>4字节</td><td>0.0f</td><td>单精度浮点</td></tr>
<tr><td>double</td><td>8字节</td><td>0.0d</td><td>双精度浮点</td></tr>
<tr><td>char</td><td>2字节</td><td>''\u0000''</td><td>Unicode 字符</td></tr>
<tr><td>boolean</td><td>1位</td><td>false</td><td>true/false</td></tr>
</table>
<h3>运算符</h3>
<p>Java 支持算术运算符（+、-、*、/、%）、关系运算符（==、!=、>、<）、逻辑运算符（&&、||、!）和位运算符等。</p>'
WHERE `id` = 3;

UPDATE `t_chapter` SET `content` = '<h2>条件语句</h2>
<pre><code>int score = 85;
if (score >= 90) {
    System.out.println("优秀");
} else if (score >= 80) {
    System.out.println("良好");
} else {
    System.out.println("继续努力");
}</code></pre>
<h3>switch 语句</h3>
<pre><code>String day = "Monday";
switch (day) {
    case "Monday" -> System.out.println("周一");
    case "Friday" -> System.out.println("周五");
    default -> System.out.println("其他");
}</code></pre>
<h3>循环语句</h3>
<p>for 循环、while 循环、do-while 循环以及增强 for 循环（for-each）：</p>
<pre><code>for (int i = 0; i < 10; i++) {
    System.out.println(i);
}

int[] nums = {1, 2, 3, 4, 5};
for (int n : nums) {
    System.out.println(n);
}</code></pre>'
WHERE `id` = 4;

UPDATE `t_chapter` SET `content` = '<h2>类与对象</h2>
<p>类是对象的模板，对象是类的实例。</p>
<pre><code>public class Student {
    // 属性
    private String name;
    private int age;
    
    // 构造方法
    public Student(String name, int age) {
        this.name = name;
        this.age = age;
    }
    
    // 方法
    public void study() {
        System.out.println(name + "正在学习");
    }
    
    // Getter 和 Setter
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}</code></pre>
<h3>创建对象</h3>
<pre><code>Student stu = new Student("张三", 20);
stu.study();
System.out.println(stu.getName());</code></pre>'
WHERE `id` = 6;

UPDATE `t_chapter` SET `content` = '<h2>继承</h2>
<p>继承是面向对象的核心特性之一，使用 <code>extends</code> 关键字实现。</p>
<pre><code>public class Animal {
    protected String name;
    public void eat() {
        System.out.println(name + "正在吃东西");
    }
}

public class Dog extends Animal {
    public void bark() {
        System.out.println(name + "汪汪叫");
    }
}</code></pre>
<h3>多态</h3>
<p>多态允许父类引用指向子类对象，运行时根据实际对象调用对应方法：</p>
<pre><code>Animal animal = new Dog();
animal.eat(); // 调用 Dog 重写的 eat 方法</code></pre>
<h3>方法重写 @Override</h3>
<p>子类可以重写父类的方法，使用 <code>@Override</code> 注解标记。</p>'
WHERE `id` = 7;

UPDATE `t_chapter` SET `content` = '<h2>抽象类</h2>
<p>使用 <code>abstract</code> 关键字修饰，不能被实例化，可以包含抽象方法。</p>
<pre><code>public abstract class Shape {
    protected String color;
    public abstract double getArea();
    public void setColor(String color) {
        this.color = color;
    }
}</code></pre>
<h2>接口</h2>
<p>接口使用 <code>interface</code> 关键字定义，Java 8 之后支持默认方法和静态方法。</p>
<pre><code>public interface Flyable {
    void fly(); // 抽象方法
    
    default void land() {
        System.out.println("降落");
    }
}

public class Bird implements Flyable {
    @Override
    public void fly() {
        System.out.println("鸟在飞");
    }
}</code></pre>'
WHERE `id` = 8;

UPDATE `t_chapter` SET `content` = '<h2>List 接口</h2>
<p>List 是有序集合，允许重复元素。常用实现类有 ArrayList 和 LinkedList。</p>
<pre><code>List&lt;String&gt; list = new ArrayList<>();
list.add("Java");
list.add("Python");
list.add("JavaScript");

// 遍历
for (String lang : list) {
    System.out.println(lang);
}

// Lambda 遍历
list.forEach(System.out::println);</code></pre>
<h3>ArrayList vs LinkedList</h3>
<ul>
<li><strong>ArrayList</strong>：基于数组，随机访问快，插入删除慢</li>
<li><strong>LinkedList</strong>：基于链表，插入删除快，随机访问慢</li>
</ul>'
WHERE `id` = 10;

UPDATE `t_chapter` SET `content` = '<h2>Map 接口</h2>
<p>Map 存储键值对，键不能重复。常用实现类有 HashMap 和 TreeMap。</p>
<pre><code>Map&lt;String, Integer&gt; scores = new HashHashMap<>();
scores.put("张三", 90);
scores.put("李四", 85);
scores.put("王五", 92);

// 遍历
scores.forEach((name, score) -> {
    System.out.println(name + ": " + score);
});</code></pre>
<h2>Set 接口</h2>
<p>Set 不允许重复元素，常用实现类有 HashSet 和 TreeSet。</p>
<pre><code>Set&lt;String&gt; set = new HashSet<>();
set.add("Java");
set.add("Python");
set.add("Java"); // 重复，不会被添加
System.out.println(set.size()); // 输出 2</code></pre>'
WHERE `id` = 11;

UPDATE `t_chapter` SET `content` = '<h2>Stream API</h2>
<p>Stream 是 Java 8 引入的函数式编程特性，用于对集合数据进行过滤、映射、排序、聚合等操作。</p>
<pre><code>List&lt;Integer&gt; numbers = Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

// 过滤偶数并求平方
List&lt;Integer&gt; result = numbers.stream()
    .filter(n -> n % 2 == 0)
    .map(n -> n * n)
    .collect(Collectors.toList());
// 结果: [4, 16, 36, 64, 100]</code></pre>
<h3>常用操作</h3>
<ul>
<li><code>filter()</code>：过滤元素</li>
<li><code>map()</code>：映射转换</li>
<li><code>sorted()</code>：排序</li>
<li><code>collect()</code>：收集结果</li>
<li><code>reduce()</code>：归约操作</li>
</ul>'
WHERE `id` = 12;


-- -----------------------------------------------------------
-- 3. 为课程2（Spring Boot）添加章节
-- -----------------------------------------------------------

INSERT INTO `t_chapter` (`id`, `course_id`, `parent_id`, `chapter_name`, `chapter_type`, `duration`, `sort_order`, `is_free`, `content`) VALUES
(13, 2, 0, '第一章 Spring Boot 基础', 1, 180, 1, 1, NULL),
(14, 2, 13, '1.1 Spring Boot 简介与快速入门', 2, 60, 1, 1, '<h2>Spring Boot 简介</h2><p>Spring Boot 是 Spring 框架的扩展，旨在简化 Spring 应用的初始搭建和开发过程。它提供了自动配置、起步依赖和内嵌服务器等特性。</p><h3>快速创建一个项目</h3><p>使用 Spring Initializr（<a href="https://start.spring.io">https://start.spring.io</a>）可以快速生成项目骨架。选择 Java 21、Spring Boot 3.x、依赖选择 Spring Web。</p><pre><code>@SpringBootApplication
public class DemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
}</code></pre>'),
(15, 2, 13, '1.2 自动配置原理', 2, 60, 2, 0, '<h2>自动配置原理</h2><p>Spring Boot 的自动配置基于 <code>@EnableAutoConfiguration</code> 注解实现。它通过扫描 classpath 下的 jar 包和类，根据条件自动配置 Spring 容器。</p><h3>@Conditional 注解</h3><p>Spring Boot 使用条件注解来决定是否应用某项配置：</p><ul><li><code>@ConditionalOnClass</code>：类存在时生效</li><li><code>@ConditionalOnMissingBean</code>：Bean 不存在时生效</li><li><code>@ConditionalOnProperty</code>：配置属性满足条件时生效</li></ul>'),
(16, 2, 13, '1.3 配置文件详解', 2, 60, 3, 0, '<h2>配置文件</h2><p>Spring Boot 支持 properties 和 YAML 两种格式的配置文件，推荐使用 YAML。</p><h3>application.yml 示例</h3><pre><code>server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/mydb
    username: root
    password: 123456

myapp:
  name: CodeLearn
  version: 1.0.0</code></pre><h3>多环境配置</h3><p>使用 <code>spring.profiles.active</code> 激活不同环境的配置文件，如 <code>application-dev.yml</code>、<code>application-prod.yml</code>。</p>'),
(17, 2, 0, '第二章 数据访问', 1, 180, 2, 0, NULL),
(18, 2, 17, '2.1 Spring Data JPA', 2, 60, 1, 0, '<h2>Spring Data JPA</h2><p>JPA（Java Persistence API）是 Java 持久化规范，Spring Data JPA 在此基础上提供了更简单的数据访问层实现。</p><h3>定义实体类</h3><pre><code>@Entity
@Table(name = "t_user")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String username;
    private String email;
    // getter/setter...
}</code></pre><h3>Repository 接口</h3><pre><code>public interface UserRepository extends JpaRepository&lt;User, Long&gt; {
    User findByUsername(String username);
    List&lt;User&gt; findByEmailContaining(String email);
}</code></pre>'),
(19, 2, 17, '2.2 MyBatis-Plus 集成', 2, 60, 2, 0, '<h2>MyBatis-Plus</h2><p>MyBatis-Plus 是 MyBatis 的增强工具，提供了通用的 CRUD 操作、分页插件、代码生成器等功能，极大地简化了数据访问层的开发。</p><h3>快速开始</h3><pre><code>@Mapper
public interface UserMapper extends BaseMapper&lt;User&gt; {
    // 自定义 SQL
    @Select("SELECT * FROM t_user WHERE age > #{age}")
    List&lt;User&gt; selectByAge(@Param("age") int age);
}</code></pre><h3>分页查询</h3><pre><code>Page&lt;User&gt; page = new Page<>(1, 10);
userMapper.selectPage(page, Wrappers.&lt;User&gt;lambdaQuery()
    .eq(User::getStatus, 1)
    .orderByDesc(User::getCreateTime));
List&lt;User&gt; records = page.getRecords();</code></pre>'),
(20, 2, 17, '2.3 事务管理', 2, 60, 3, 0, '<h2>Spring 事务管理</h2><p>Spring 提供了声明式事务管理，通过 <code>@Transactional</code> 注解即可实现。</p><h3>基本用法</h3><pre><code>@Service
public class OrderService {
    @Transactional(rollbackFor = Exception.class)
    public void createOrder(Order order) {
        // 扣减库存
        stockService.deduct(order.getProductId(), order.getQuantity());
        // 创建订单
        orderMapper.insert(order);
        // 两者任一失败都会回滚
    }
}</code></pre><h3>事务传播行为</h3><p>常用传播行为包括 REQUIRED（默认）、REQUIRES_NEW、NESTED 等，用于控制方法在事务中的行为。</p>'),
(21, 2, 0, '第三章 Web 开发与安全', 1, 180, 3, 0, NULL),
(22, 2, 21, '3.1 RESTful API 设计', 2, 60, 1, 0, '<h2>RESTful API 设计规范</h2><p>REST（Representational State Transfer）是一种软件架构风格，设计良好的 RESTful API 应该遵循以下规范：</p><ul><li>使用名词表示资源，如 <code>/users</code>、<code>/orders</code></li><li>使用 HTTP 方法表示操作：GET（查询）、POST（创建）、PUT（更新）、DELETE（删除）</li><li>使用状态码表示结果：200 成功、201 创建、400 错误请求、401 未授权、404 不存在</li></ul><h3>示例</h3><pre><code>GET    /api/users       // 查询用户列表
GET    /api/users/1     // 查询用户详情
POST   /api/users       // 创建用户
PUT    /api/users/1     // 更新用户
DELETE /api/users/1     // 删除用户</code></pre>'),
(23, 2, 21, '3.2 Spring Security 认证授权', 2, 60, 2, 0, '<h2>Spring Security</h2><p>Spring Security 是一个功能强大且高度可定制的安全框架，为 Spring 应用提供认证、授权和防护功能。</p><h3>基本配置</h3><pre><code>@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .anyRequest().authenticated()
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            );
        return http.build();
    }
}</code></pre>'),
(24, 2, 21, '3.3 JWT 令牌机制', 2, 60, 3, 0, '<h2>JWT（JSON Web Token）</h2><p>JWT 是一种开放标准（RFC 7519），用于在各方之间安全地传输信息。它由三部分组成：Header、Payload、Signature。</p><h3>JWT 结构</h3><pre><code>eyJhbGciOiJIUzI1NiJ9.
eyJzdWIiOiJ1c2VyMSIsImlhdCI6MTcwNDA2MDgwMH0.
SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c</code></pre><h3>Spring Security + JWT 集成</h3><p>在登录成功后生成 JWT 令牌返回给客户端，客户端在后续请求中将令牌放入请求头（Authorization: Bearer {token}），服务端验证令牌的有效性。</p>');


-- -----------------------------------------------------------
-- 4. 为课程3（Vue3）添加章节
-- -----------------------------------------------------------

INSERT INTO `t_chapter` (`id`, `course_id`, `parent_id`, `chapter_name`, `chapter_type`, `duration`, `sort_order`, `is_free`, `content`) VALUES
(25, 3, 0, '第一章 Vue3 核心基础', 1, 150, 1, 1, NULL),
(26, 3, 25, '1.1 Vue3 新特性与组合式 API', 2, 50, 1, 1, '<h2>Vue3 新特性</h2><p>Vue3 于 2020 年发布，带来了众多改进：</p><ul><li><strong>组合式 API（Composition API）</strong>：更灵活的逻辑复用方式</li><li><strong>性能提升</strong>：重写的响应式系统，渲染性能提升 1.3~2 倍</li><li><strong>Tree-shaking</strong>：更小的打包体积</li><li><strong>TypeScript 支持</strong>：源码使用 TypeScript 重写</li><li><strong>Fragment、Teleport、Suspense</strong>：新组件特性</li></ul><h3>选项式 API vs 组合式 API</h3><pre><code>// 选项式 API
export default {
  data() { return { count: 0 } },
  methods: { increment() { this.count++ } }
}

// 组合式 API
import { ref } from ''vue''
export default {
  setup() {
    const count = ref(0)
    const increment = () => count.value++
    return { count, increment }
  }
}</code></pre>'),
(27, 3, 25, '1.2 响应式系统与 ref/reactive', 2, 50, 2, 0, '<h2>ref</h2><p><code>ref</code> 用于将基本类型数据变成响应式对象，访问和修改需要通过 <code>.value</code>。</p><pre><code>import { ref } from ''vue''

const count = ref(0)
console.log(count.value) // 0
count.value++

// 在模板中使用时自动解包
// &lt;template&gt;&lt;div&gt;{{ count }}&lt;/div&gt;&lt;/template&gt;</code></pre>
<h2>reactive</h2><p><code>reactive</code> 用于将对象变成响应式，只能用于对象类型（Object、Array、Map、Set）。</p><pre><code>import { reactive } from ''vue''

const state = reactive({
  name: ''张三'',
  age: 20,
  hobbies: [''读书'', ''编程'']
})
state.age++ // 直接修改即可</code></pre>'),
(28, 3, 25, '1.3 生命周期与钩子函数', 2, 50, 3, 0, '<h2>组合式 API 生命周期钩子</h2><p>Vue3 提供了与选项式 API 对应的生命周期钩子，前缀为 <code>on</code>：</p><table border="1" cellpadding="8"><tr><th>选项式 API</th><th>组合式 API</th></tr><tr><td>beforeCreate/created</td><td>setup()</td></tr><tr><td>beforeMount</td><td>onBeforeMount</td></tr><tr><td>mounted</td><td>onMounted</td></tr><tr><td>beforeUpdate</td><td>onBeforeUpdate</td></tr><tr><td>updated</td><td>onUpdated</td></tr><tr><td>beforeUnmount</td><td>onBeforeUnmount</td></tr><tr><td>unmounted</td><td>onUnmounted</td></tr></table><h3>示例</h3><pre><code>import { onMounted, onUnmounted } from ''vue''

onMounted(() => {
  console.log(''组件已挂载'')
  fetchData()
})

onUnmounted(() => {
  console.log(''组件已卸载'')
  clearInterval(timer)
})</code></pre>'),
(29, 3, 0, '第二章 组件化开发', 1, 150, 2, 0, NULL),
(30, 3, 29, '2.1 组件注册与通信', 2, 50, 1, 0, '<h2>组件注册</h2><p>Vue3 支持全局注册和局部注册两种方式。</p><h3>Props 父传子</h3><pre><code>// 子组件 Child.vue
const props = defineProps({
  title: { type: String, required: true },
  count: { type: Number, default: 0 }
})

// 父组件
&lt;Child title="Hello" :count="10" /&gt;</code></pre>
<h3>Emit 子传父</h3><pre><code>// 子组件
const emit = defineEmits([''update'', ''delete''])
emit(''update'', { id: 1, name: ''张三'' })

// 父组件
&lt;Child @update="handleUpdate" /&gt;</code></pre>'),
(31, 3, 29, '2.2 插槽与渲染函数', 2, 50, 2, 0, '<h2>插槽（Slots）</h2><p>插槽允许在组件中预留内容位置，使用时填充自定义内容。</p><h3>默认插槽</h3><pre><code>// Card.vue
&lt;template&gt;
  &lt;div class="card"&gt;
    &lt;slot&gt;默认内容&lt;/slot&gt;
  &lt;/div&gt;
&lt;/template&gt;

// 使用
&lt;Card&gt;自定义卡片内容&lt;/Card&gt;</code></pre>
<h3>具名插槽</h3><pre><code>&lt;slot name="header"&gt;&lt;/slot&gt;
&lt;slot name="footer"&gt;&lt;/slot&gt;

// 使用
&lt;Card&gt;
  &lt;template #header&gt;标题&lt;/template&gt;
  &lt;template #footer&gt;底部&lt;/template&gt;
&lt;/Card&gt;</code></pre>'),
(32, 3, 29, '2.3 自定义指令与插件', 2, 50, 3, 0, '<h2>自定义指令</h2><p>Vue 允许注册自定义指令来操作 DOM。</p><pre><code>const vFocus = {
  mounted: (el) => el.focus()
}

// 使用
&lt;input v-focus /&gt;</code></pre>
<h2>插件</h2><p>插件用于为 Vue 添加全局功能，如全局组件、全局方法、全局属性等。</p><pre><code>const myPlugin = {
  install(app, options) {
    app.config.globalProperties.$api = api
    app.component(''GlobalComponent'', GlobalComponent)
  }
}

app.use(myPlugin)</code></pre>'),
(33, 3, 0, '第三章 Element Plus 实战', 1, 150, 3, 0, NULL),
(34, 3, 33, '3.1 常用组件使用', 2, 50, 1, 0, '<h2>Element Plus 简介</h2><p>Element Plus 是一套基于 Vue 3 的桌面端组件库，提供了丰富的 UI 组件，包括表单、表格、弹窗、导航等。</p><h3>快速开始</h3><pre><code>import { createApp } from ''vue''
import ElementPlus from ''element-plus''
import ''element-plus/dist/index.css''

const app = createApp(App)
app.use(ElementPlus)</code></pre>
<h3>常用组件</h3><pre><code>&lt;!-- 按钮 --&gt;
&lt;el-button type="primary"&gt;主要按钮&lt;/el-button&gt;

&lt;!-- 输入框 --&gt;
&lt;el-input v-model="input" placeholder="请输入" /&gt;

&lt;!-- 表单 --&gt;
&lt;el-form :model="form" label-width="80px"&gt;
  &lt;el-form-item label="用户名"&gt;
    &lt;el-input v-model="form.username" /&gt;
  &lt;/el-form-item&gt;
&lt;/el-form&gt;</code></pre>'),
(35, 3, 33, '3.2 表单验证与表格', 2, 50, 2, 0, '<h2>表单验证</h2><p>Element Plus 的表单组件内置了验证功能，基于 async-validator。</p><pre><code>&lt;el-form :model="form" :rules="rules" ref="formRef"&gt;
  &lt;el-form-item label="邮箱" prop="email"&gt;
    &lt;el-input v-model="form.email" /&gt;
  &lt;/el-form-item&gt;
&lt;/el-form&gt;

// 验证规则
const rules = {
  email: [
    { required: true, message: ''请输入邮箱'', trigger: ''blur'' },
    { type: ''email'', message: ''邮箱格式不正确'', trigger: ''blur'' }
  ]
}

// 提交时验证
formRef.value.validate((valid) => {
  if (valid) { /* 提交 */ }
})</code></pre>
<h2>表格</h2><pre><code>&lt;el-table :data="tableData"&gt;
  &lt;el-table-column prop="name" label="姓名" /&gt;
  &lt;el-table-column prop="age" label="年龄" /&gt;
  &lt;el-table-column label="操作"&gt;
    &lt;template #default="{ row }"&gt;
      &lt;el-button @click="edit(row)"&gt;编辑&lt;/el-button&gt;
    &lt;/template&gt;
  &lt;/el-table-column&gt;
&lt;/el-table&gt;</code></pre>'),
(36, 3, 33, '3.3 项目实战：后台管理系统', 2, 50, 3, 0, '<h2>项目实战</h2><p>本章将综合运用前面学到的知识，开发一个完整的后台管理系统，包含以下功能模块：</p><ul><li><strong>用户管理</strong>：用户列表、新增、编辑、删除</li><li><strong>角色权限</strong>：角色分配、权限控制</li><li><strong>课程管理</strong>：课程 CRUD、章节管理</li><li><strong>数据看板</strong>：ECharts 图表展示</li></ul><h3>项目架构</h3><pre><code>src/
  api/          # 接口封装
  components/   # 公共组件
  router/       # 路由配置
  stores/       # Pinia 状态管理
  styles/       # 全局样式
  utils/        # 工具函数
  views/        # 页面组件</code></pre><p>通过实战项目，你将掌握 Vue3 + Element Plus 企业级项目的开发流程和最佳实践。</p>');


-- -----------------------------------------------------------
-- 5. 为课程4（数据结构与算法）添加章节
-- -----------------------------------------------------------

INSERT INTO `t_chapter` (`id`, `course_id`, `parent_id`, `chapter_name`, `chapter_type`, `duration`, `sort_order`, `is_free`, `content`) VALUES
(37, 4, 0, '第一章 基础数据结构', 1, 150, 1, 1, NULL),
(38, 4, 37, '1.1 数组与链表', 2, 50, 1, 1, '<h2>数组（Array）</h2><p>数组是内存中连续存储的相同类型元素的集合，支持随机访问。</p><h3>特点</h3><ul><li>随机访问时间复杂度：<strong>O(1)</strong></li><li>插入/删除时间复杂度：<strong>O(n)</strong></li><li>需要预先分配固定大小的内存空间</li></ul><h2>链表（Linked List）</h2><p>链表由节点组成，每个节点包含数据和指向下一个节点的指针。</p><h3>特点</h3><ul><li>随机访问时间复杂度：<strong>O(n)</strong></li><li>插入/删除时间复杂度：<strong>O(1)</strong></li><li>不需要连续内存，可以动态扩展</li></ul><h3>常见类型</h3><p>单链表、双链表、循环链表。</p>'),
(39, 4, 37, '1.2 栈与队列', 2, 50, 2, 0, '<h2>栈（Stack）</h2><p>栈是一种后进先出（LIFO）的数据结构，只允许在一端（栈顶）进行插入和删除操作。</p><h3>基本操作</h3><ul><li><code>push(x)</code>：入栈</li><li><code>pop()</code>：出栈</li><li><code>peek()</code>：查看栈顶元素</li><li><code>isEmpty()</code>：判断是否为空</li></ul><h3>应用场景</h3><p>函数调用栈、表达式求值、括号匹配、浏览器前进后退。</p><h2>队列（Queue）</h2><p>队列是一种先进先出（FIFO）的数据结构，在一端入队，另一端出队。</p><h3>应用场景</h3><p>任务调度、消息队列、BFS 广度优先搜索、缓冲区。</p>'),
(40, 4, 37, '1.3 树与二叉树', 2, 50, 3, 0, '<h2>树（Tree）</h2><p>树是一种层次结构的数据结构，由节点和边组成，没有环。</p><h3>二叉树（Binary Tree）</h3><p>每个节点最多有两个子节点的树。</p><h3>二叉搜索树（BST）</h3><p>左子树所有节点值小于根节点，右子树所有节点值大于根节点。</p><pre><code>        8
       / \
      3   10
     / \    \
    1   6    14
       / \   /
      4   7 13</code></pre>
<h3>树的遍历</h3><ul><li><strong>前序遍历</strong>：根 → 左 → 右</li><li><strong>中序遍历</strong>：左 → 根 → 右（BST 中序遍历结果为有序序列）</li><li><strong>后序遍历</strong>：左 → 右 → 根</li><li><strong>层序遍历</strong>：按层从上到下、从左到右</li></ul>'),
(41, 4, 0, '第二章 经典算法', 1, 150, 2, 0, NULL),
(42, 4, 41, '2.1 排序算法', 2, 50, 1, 0, '<h2>常见排序算法</h2><table border="1" cellpadding="8"><tr><th>算法</th><th>平均时间</th><th>最坏时间</th><th>空间</th><th>稳定性</th></tr><tr><td>冒泡排序</td><td>O(n²)</td><td>O(n²)</td><td>O(1)</td><td>稳定</td></tr><tr><td>选择排序</td><td>O(n²)</td><td>O(n²)</td><td>O(1)</td><td>不稳定</td></tr><tr><td>插入排序</td><td>O(n²)</td><td>O(n²)</td><td>O(1)</td><td>稳定</td></tr><tr><td>归并排序</td><td>O(n log n)</td><td>O(n log n)</td><td>O(n)</td><td>稳定</td></tr><tr><td>快速排序</td><td>O(n log n)</td><td>O(n²)</td><td>O(log n)</td><td>不稳定</td></tr><tr><td>堆排序</td><td>O(n log n)</td><td>O(n log n)</td><td>O(1)</td><td>不稳定</td></tr></table><h3>快速排序代码</h3><pre><code>public void quickSort(int[] arr, int left, int right) {
    if (left >= right) return;
    int pivot = partition(arr, left, right);
    quickSort(arr, left, pivot - 1);
    quickSort(arr, pivot + 1, right);
}</code></pre>'),
(43, 4, 41, '2.2 查找算法', 2, 50, 2, 0, '<h2>顺序查找</h2><p>逐个遍历元素，时间复杂度 O(n)。</p><h2>二分查找</h2><p>针对有序数组，每次将搜索范围缩小一半，时间复杂度 O(log n)。</p><pre><code>public int binarySearch(int[] arr, int target) {
    int left = 0, right = arr.length - 1;
    while (left <= right) {
        int mid = left + (right - left) / 2;
        if (arr[mid] == target) return mid;
        if (arr[mid] < target) left = mid + 1;
        else right = mid - 1;
    }
    return -1;
}</code></pre>
<h2>哈希查找</h2><p>通过哈希函数将键映射到数组索引，理想情况下时间复杂度 O(1)。</p><h3>冲突解决方法</h3><p>链地址法（Separate Chaining）、开放寻址法（Open Addressing）。</p>'),
(44, 4, 41, '2.3 动态规划入门', 2, 50, 3, 0, '<h2>动态规划（Dynamic Programming）</h2><p>动态规划是一种将复杂问题分解成子问题来求解的算法思想，核心思想是<strong>最优子结构</strong>和<strong>重叠子问题</strong>。</p><h3>解题步骤</h3><ol><li>定义状态（dp 数组的含义）</li><li>确定状态转移方程</li><li>初始化边界条件</li><li>确定遍历顺序</li></ol><h3>经典问题：斐波那契数列</h3><pre><code>// 递归（有大量重复计算）
public int fib(int n) {
    if (n <= 1) return n;
    return fib(n - 1) + fib(n - 2);
}

// 动态规划
public int fib(int n) {
    if (n <= 1) return n;
    int[] dp = new int[n + 1];
    dp[0] = 0; dp[1] = 1;
    for (int i = 2; i <= n; i++) {
        dp[i] = dp[i - 1] + dp[i - 2];
    }
    return dp[n];
}</code></pre>'),
(45, 4, 0, '第三章 高级数据结构', 1, 150, 3, 0, NULL),
(46, 4, 45, '3.1 图论基础', 2, 50, 1, 0, '<h2>图（Graph）</h2><p>图由顶点（Vertex）和边（Edge）组成，分为有向图和无向图。</p><h3>图的表示</h3><ul><li><strong>邻接矩阵</strong>：二维数组，适合稠密图</li><li><strong>邻接表</strong>：链表/列表数组，适合稀疏图</li></ul><h3>图的遍历</h3><p><strong>DFS（深度优先搜索）</strong>：递归或使用栈，尽可能深入。</p><p><strong>BFS（广度优先搜索）</strong>：使用队列，一层一层扩展。</p><pre><code>// BFS
public void bfs(int start, List&lt;Integer&gt;[] graph) {
    boolean[] visited = new boolean[graph.length];
    Queue&lt;Integer&gt; queue = new LinkedList<>();
    queue.offer(start);
    visited[start] = true;
    while (!queue.isEmpty()) {
        int node = queue.poll();
        for (int neighbor : graph[node]) {
            if (!visited[neighbor]) {
                visited[neighbor] = true;
                queue.offer(neighbor);
            }
        }
    }
}</code></pre>'),
(47, 4, 45, '3.2 哈希表', 2, 50, 2, 0, '<h2>哈希表（Hash Table）</h2><p>哈希表通过哈希函数将键映射到表中的位置，实现 O(1) 时间复杂度的插入、删除和查找。</p><h3>哈希函数设计</h3><p>好的哈希函数应该满足：</p><ul><li>计算速度快</li><li>散列均匀，减少冲突</li><li>键的微小变化导致哈希值大幅变化</li></ul><h3>Java 中的 HashMap</h3><pre><code>Map&lt;String, Integer&gt; map = new HashMap<>();
map.put("apple", 100);
map.put("banana", 200);

// 底层结构：数组 + 链表/红黑树
// JDK 8：链表长度超过 8 转为红黑树，提高查找效率</code></pre>'),
(48, 4, 45, '3.3 并查集与Trie树', 2, 50, 3, 0, '<h2>并查集（Union-Find）</h2><p>并查集用于处理不相交集合的合并与查询问题，常用于连通性判断。</p><h3>核心操作</h3><ul><li><code>find(x)</code>：查找 x 所在集合的根</li><li><code>union(x, y)</code>：合并 x 和 y 所在的集合</li></ul><h3>优化</h3><p>路径压缩（Path Compression）+ 按秩合并（Union by Rank），使时间复杂度接近 O(α(n))，α 是阿克曼函数的反函数，可视为常数。</p><h2>Trie 树（前缀树）</h2><p>Trie 树是一种树形数据结构，用于高效地存储和检索字符串集合，常用于自动补全和拼写检查。</p>');


-- -----------------------------------------------------------
-- 6. 为课程5（Python数据分析）添加章节
-- -----------------------------------------------------------

INSERT INTO `t_chapter` (`id`, `course_id`, `parent_id`, `chapter_name`, `chapter_type`, `duration`, `sort_order`, `is_free`, `content`) VALUES
(49, 5, 0, '第一章 Python 基础回顾', 1, 150, 1, 1, NULL),
(50, 5, 49, '1.1 NumPy 数组操作', 2, 50, 1, 1, '<h2>NumPy 简介</h2><p>NumPy（Numerical Python）是 Python 科学计算的基础库，提供了高效的多维数组对象 ndarray。</p><h3>创建数组</h3><pre><code>import numpy as np

# 从列表创建
arr = np.array([1, 2, 3, 4, 5])

# 创建特殊数组
zeros = np.zeros((3, 3))      # 3x3 零矩阵
ones = np.ones((2, 4))        # 2x4 全1矩阵
random = np.random.rand(3, 3) # 3x3 随机矩阵

# 等差数列
arange = np.arange(0, 10, 2)  # [0, 2, 4, 6, 8]
linspace = np.linspace(0, 1, 5) # [0, 0.25, 0.5, 0.75, 1]</code></pre><h3>数组运算</h3><pre><code>a = np.array([1, 2, 3])
b = np.array([4, 5, 6])
print(a + b)  # [5, 7, 9]
print(a * 2)  # [2, 4, 6]
print(a.dot(b)) # 32 (点积)</code></pre>'),
(51, 5, 49, '1.2 Pandas 数据处理', 2, 50, 2, 0, '<h2>Pandas 简介</h2><p>Pandas 是 Python 数据分析的核心库，提供了 DataFrame 和 Series 两种数据结构。</p><h3>DataFrame 基本操作</h3><pre><code>import pandas as pd

# 创建 DataFrame
df = pd.DataFrame({
    ''name'': [''张三'', ''李四'', ''王五''],
    ''age'': [25, 30, 28],
    ''city'': [''北京'', ''上海'', ''广州'']
})

# 读取 CSV
df = pd.read_csv(''data.csv'')

# 查看数据
print(df.head())      # 前5行
print(df.info())      # 数据信息
print(df.describe())  # 统计摘要</code></pre><h3>数据筛选</h3><pre><code># 条件筛选
adults = df[df[''age''] >= 18]

# 多条件筛选
result = df[(df[''age''] > 20) & (df[''city''] == ''北京'')]

# 分组聚合
grouped = df.groupby(''city'').agg({''age'': ''mean''})</code></pre>'),
(52, 5, 49, '1.3 数据清洗与预处理', 2, 50, 3, 0, '<h2>数据清洗</h2><p>真实数据往往存在缺失值、重复值、异常值等问题，需要进行清洗。</p><h3>处理缺失值</h3><pre><code># 查看缺失值
print(df.isnull().sum())

# 删除缺失值
df_clean = df.dropna()

# 填充缺失值
df[''age''].fillna(df[''age''].mean(), inplace=True)
df[''city''].fillna(''未知'', inplace=True)</code></pre>
<h3>处理重复值</h3><pre><code># 查看重复值
duplicates = df.duplicated().sum()

# 删除重复值
df_unique = df.drop_duplicates()

# 按指定列去重
df_unique = df.drop_duplicates(subset=[''name''])</code></pre>
<h3>数据类型转换</h3><pre><code>df[''age''] = df[''age''].astype(int)
df[''date''] = pd.to_datetime(df[''date''])</code></pre>'),
(53, 5, 0, '第二章 数据可视化', 1, 150, 2, 0, NULL),
(54, 5, 53, '2.1 Matplotlib 基础绘图', 2, 50, 1, 0, '<h2>Matplotlib 简介</h2><p>Matplotlib 是 Python 最基础的绘图库，可以绘制折线图、柱状图、散点图、饼图等多种图表。</p><h3>折线图</h3><pre><code>import matplotlib.pyplot as plt

x = [1, 2, 3, 4, 5]
y = [2, 3, 5, 7, 11]

plt.plot(x, y, marker=''o'', linestyle=''-'', color=''b'')
plt.title(''折线图示例'')
plt.xlabel(''X轴'')
plt.ylabel(''Y轴'')
plt.grid(True)
plt.show()</code></pre><h3>柱状图</h3><pre><code>categories = [''A'', ''B'', ''C'', ''D'']
values = [23, 45, 56, 78]

plt.bar(categories, values, color=[''red'', ''green'', ''blue'', ''orange''])
plt.title(''柱状图示例'')
plt.show()</code></pre>'),
(55, 5, 53, '2.2 Seaborn 高级可视化', 2, 50, 2, 0, '<h2>Seaborn 简介</h2><p>Seaborn 是基于 Matplotlib 的统计数据可视化库，提供了更美观的默认样式和更高级的图表类型。</p><h3>分布图</h3><pre><code>import seaborn as sns

# 直方图 + 核密度估计
sns.histplot(data=df, x=''age'', kde=True)

# 箱线图
sns.boxplot(data=df, x=''city'', y=''age'')

# 热力图（相关性矩阵）
corr = df.corr()
sns.heatmap(corr, annot=True, cmap=''coolwarm'')</code></pre><h3>关系图</h3><pre><code># 散点图
sns.scatterplot(data=df, x=''age'', y=''salary'', hue=''city'')

# 回归图
sns.regplot(data=df, x=''age'', y=''salary'')</code></pre>'),
(56, 5, 53, '2.3 交互式图表', 2, 50, 3, 0, '<h2>Plotly 交互式图表</h2><p>Plotly 是一个强大的交互式可视化库，支持在浏览器中生成可交互的图表。</p><pre><code>import plotly.express as px

# 散点图
fig = px.scatter(df, x=''age'', y=''salary'', color=''city'',
                 title=''年龄与薪资关系'',
                 hover_data=[''name''])
fig.show()

# 地图
fig = px.choropleth(df_map, locations=''country'',
                    color=''value'', hover_name=''country'')
fig.show()</code></pre><h2>Pyecharts</h2><p>Pyecharts 是百度 ECharts 的 Python 封装，可以生成精美的中文图表。</p>'),
(57, 5, 0, '第三章 机器学习入门', 1, 150, 3, 0, NULL),
(58, 5, 57, '3.1 监督学习概述', 2, 50, 1, 0, '<h2>机器学习简介</h2><p>机器学习是人工智能的一个分支，让计算机通过数据学习规律，而不是通过显式编程。</p><h3>学习类型</h3><ul><li><strong>监督学习</strong>：使用带标签的数据训练模型（分类、回归）</li><li><strong>无监督学习</strong>：使用无标签的数据发现隐藏结构（聚类、降维）</li><li><strong>强化学习</strong>：通过与环境交互学习最优策略</li></ul><h3>Scikit-learn</h3><p>Scikit-learn 是 Python 最流行的机器学习库，提供了简单且高效的数据挖掘和数据分析工具。</p><pre><code>from sklearn.model_selection import train_test_split
from sklearn.preprocessing import StandardScaler

# 划分训练集和测试集
X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2)

# 特征标准化
scaler = StandardScaler()
X_train_scaled = scaler.fit_transform(X_train)</code></pre>'),
(59, 5, 57, '3.2 分类与回归算法', 2, 50, 2, 0, '<h2>分类算法</h2><p>分类是预测离散标签的任务。</p><h3>逻辑回归</h3><pre><code>from sklearn.linear_model import LogisticRegression

model = LogisticRegression()
model.fit(X_train, y_train)
predictions = model.predict(X_test)

# 评估
from sklearn.metrics import accuracy_score, classification_report
print(accuracy_score(y_test, predictions))
print(classification_report(y_test, predictions))</code></pre><h3>决策树</h3><pre><code>from sklearn.tree import DecisionTreeClassifier

model = DecisionTreeClassifier(max_depth=5)
model.fit(X_train, y_train)</code></pre><h2>回归算法</h2><p>回归是预测连续值的任务。</p><pre><code>from sklearn.linear_model import LinearRegression
from sklearn.metrics import mean_squared_error, r2_score

model = LinearRegression()
model.fit(X_train, y_train)
predictions = model.predict(X_test)
print(f''R² Score: {r2_score(y_test, predictions)}'')</code></pre>'),
(60, 5, 57, '3.3 模型评估与优化', 2, 50, 3, 0, '<h2>模型评估指标</h2><table border="1" cellpadding="8"><tr><th>任务类型</th><th>指标</th><th>说明</th></tr><tr><td>分类</td><td>Accuracy</td><td>准确率</td></tr><tr><td>分类</td><td>Precision</td><td>精确率</td></tr><tr><td>分类</td><td>Recall</td><td>召回率</td></tr><tr><td>分类</td><td>F1-Score</td><td>精确率和召回率的调和平均</td></tr><tr><td>回归</td><td>MSE</td><td>均方误差</td></tr><tr><td>回归</td><td>RMSE</td><td>均方根误差</td></tr><tr><td>回归</td><td>R²</td><td>决定系数</td></tr></table><h2>交叉验证</h2><pre><code>from sklearn.model_selection import cross_val_score

scores = cross_val_score(model, X, y, cv=5)
print(f''交叉验证分数: {scores.mean():.4f} (+/- {scores.std():.4f})'')</code></pre><h2>超参数调优</h2><pre><code>from sklearn.model_selection import GridSearchCV

param_grid = {
    ''n_estimators'': [100, 200, 300],
    ''max_depth'': [3, 5, 7]
}
grid_search = GridSearchCV(model, param_grid, cv=5)
grid_search.fit(X_train, y_train)
print(f''最佳参数: {grid_search.best_params_}'')</code></pre>');


-- -----------------------------------------------------------
-- 7. 为课程6（MySQL）添加章节
-- -----------------------------------------------------------

INSERT INTO `t_chapter` (`id`, `course_id`, `parent_id`, `chapter_name`, `chapter_type`, `duration`, `sort_order`, `is_free`, `content`) VALUES
(61, 6, 0, '第一章 SQL 基础与进阶', 1, 150, 1, 1, NULL),
(62, 6, 61, '1.1 SQL 语句详解', 2, 50, 1, 1, '<h2>SQL 分类</h2><p>SQL（Structured Query Language）分为以下几类：</p><ul><li><strong>DDL</strong>（数据定义语言）：CREATE、ALTER、DROP、TRUNCATE</li><li><strong>DML</strong>（数据操作语言）：INSERT、UPDATE、DELETE</li><li><strong>DQL</strong>（数据查询语言）：SELECT</li><li><strong>DCL</strong>（数据控制语言）：GRANT、REVOKE</li><li><strong>TCL</strong>（事务控制语言）：COMMIT、ROLLBACK</li></ul><h3>SELECT 语句</h3><pre><code>SELECT DISTINCT column1, column2
FROM table_name
WHERE condition
GROUP BY column1
HAVING group_condition
ORDER BY column1 DESC
LIMIT 10 OFFSET 20;</code></pre><h3>INSERT 语句</h3><pre><code>INSERT INTO users (username, email, created_at)
VALUES (''zhangsan'', ''zs@example.com'', NOW());

-- 批量插入
INSERT INTO users (username, email) VALUES
(''lisi'', ''ls@example.com''),
(''wangwu'', ''ww@example.com'');</code></pre>'),
(63, 6, 61, '1.2 多表查询与连接', 2, 50, 2, 0, '<h2>JOIN 类型</h2><table border="1" cellpadding="8"><tr><th>连接类型</th><th>说明</th></tr><tr><td>INNER JOIN</td><td>返回两个表中匹配的记录</td></tr><tr><td>LEFT JOIN</td><td>返回左表所有记录，右表不匹配填 NULL</td></tr><tr><td>RIGHT JOIN</td><td>返回右表所有记录，左表不匹配填 NULL</td></tr><tr><td>FULL JOIN</td><td>返回两个表所有记录（MySQL 不支持，可用 UNION）</td></tr><tr><td>CROSS JOIN</td><td>笛卡尔积</td></tr></table><h3>INNER JOIN 示例</h3><pre><code>SELECT u.username, o.order_id, o.amount
FROM users u
INNER JOIN orders o ON u.id = o.user_id
WHERE o.amount > 100
ORDER BY o.amount DESC;</code></pre><h3>子查询</h3><pre><code>-- 查询订单金额大于平均值的用户
SELECT username
FROM users
WHERE id IN (
    SELECT user_id FROM orders
    WHERE amount > (SELECT AVG(amount) FROM orders)
);</code></pre>'),
(64, 6, 61, '1.3 子查询与视图', 2, 50, 3, 0, '<h2>相关子查询</h2><p>子查询依赖外部查询的值，每行外部查询都会执行一次子查询。</p><pre><code>-- 查询每个用户超过其平均订单金额的订单
SELECT o1.user_id, o1.order_id, o1.amount
FROM orders o1
WHERE o1.amount > (
    SELECT AVG(o2.amount)
    FROM orders o2
    WHERE o2.user_id = o1.user_id
);</code></pre><h2>视图（View）</h2><p>视图是基于 SQL 查询结果的虚拟表，可以简化复杂查询、控制数据访问。</p><pre><code>-- 创建视图
CREATE VIEW v_user_orders AS
SELECT u.id, u.username, COUNT(o.id) as order_count, SUM(o.amount) as total_amount
FROM users u
LEFT JOIN orders o ON u.id = o.user_id
GROUP BY u.id, u.username;

-- 查询视图
SELECT * FROM v_user_orders WHERE total_amount > 1000;</code></pre>'),
(65, 6, 0, '第二章 索引与优化', 1, 150, 2, 0, NULL),
(66, 6, 65, '2.1 索引原理与类型', 2, 50, 1, 0, '<h2>索引原理</h2><p>索引是帮助 MySQL 高效获取数据的数据结构，类似于书籍的目录。MySQL 默认使用 <strong>B+树</strong>索引。</p><h3>索引类型</h3><ul><li><strong>主键索引</strong>（PRIMARY KEY）：唯一标识每行记录</li><li><strong>唯一索引</strong>（UNIQUE）：保证列值唯一</li><li><strong>普通索引</strong>（INDEX）：加速查询</li><li><strong>全文索引</strong>（FULLTEXT）：用于文本搜索</li><li><strong>组合索引</strong>：多列联合索引</li></ul><h3>创建索引</h3><pre><code>CREATE INDEX idx_username ON users(username);
CREATE UNIQUE INDEX idx_email ON users(email);

-- 组合索引（最左前缀原则）
CREATE INDEX idx_name_age ON users(username, age);</code></pre>'),
(67, 6, 65, '2.2 执行计划分析', 2, 50, 2, 0, '<h2>EXPLAIN 命令</h2><p>使用 <code>EXPLAIN</code> 可以查看 SQL 的执行计划，分析查询性能。</p><pre><code>EXPLAIN SELECT * FROM users WHERE username = ''zhangsan'';</code></pre><h3>关键字段</h3><table border="1" cellpadding="8"><tr><th>字段</th><th>说明</th></tr><tr><td>id</td><td>查询标识符</td></tr><tr><td>select_type</td><td>查询类型（SIMPLE、PRIMARY、SUBQUERY）</td></tr><tr><td>table</td><td>访问的表</td></tr><tr><td>type</td><td>访问类型（system > const > eq_ref > ref > range > index > ALL）</td></tr><tr><td>possible_keys</td><td>可能使用的索引</td></tr><tr><td>key</td><td>实际使用的索引</td></tr><tr><td>rows</td><td>扫描的行数（越少越好）</td></tr><tr><td>Extra</td><td>额外信息（Using index、Using where、Using filesort）</td></tr></table>'),
(68, 6, 65, '2.3 SQL 优化实战', 2, 50, 3, 0, '<h2>SQL 优化原则</h2><ol><li><strong>避免 SELECT *</strong>：只查询需要的字段</li><li><strong>使用索引</strong>：WHERE、JOIN、ORDER BY 的字段加索引</li><li><strong>避免在索引列上使用函数</strong>：<code>WHERE YEAR(create_time) = 2024</code> 不会走索引</li><li><strong>避免隐式类型转换</strong>：字符串字段不要传数字</li><li><strong>大分页优化</strong>：<code>LIMIT 1000000, 10</code> 很慢，使用覆盖索引或游标</li><li><strong>避免大事务</strong>：长时间持有锁，影响并发</li></ol><h3>分页优化</h3><pre><code>-- 慢
SELECT * FROM orders LIMIT 1000000, 10;

-- 快（使用覆盖索引 + 子查询）
SELECT * FROM orders
WHERE id >= (SELECT id FROM orders ORDER BY id LIMIT 1000000, 1)
LIMIT 10;</code></pre>'),
(69, 6, 0, '第三章 高级特性', 1, 150, 3, 0, NULL),
(70, 6, 69, '3.1 事务与锁机制', 2, 50, 1, 0, '<h2>事务 ACID</h2><ul><li><strong>原子性（Atomicity）</strong>：要么全成功，要么全失败</li><li><strong>一致性（Consistency）</strong>：事务前后数据完整性约束不被破坏</li><li><strong>隔离性（Isolation）</strong>：事务之间相互隔离</li><li><strong>持久性（Durability）</strong>：事务提交后永久保存</li></ul><h3>隔离级别</h3><table border="1" cellpadding="8"><tr><th>隔离级别</th><th>脏读</th><th>不可重复读</th><th>幻读</th></tr><tr><td>READ UNCOMMITTED</td><td>可能</td><td>可能</td><td>可能</td></tr><tr><td>READ COMMITTED</td><td>不可能</td><td>可能</td><td>可能</td></tr><tr><td>REPEATABLE READ（默认）</td><td>不可能</td><td>不可能</td><td>可能（InnoDB 通过 MVCC 避免）</td></tr><tr><td>SERIALIZABLE</td><td>不可能</td><td>不可能</td><td>不可能</td></tr></table><h3>锁类型</h3><p><strong>行锁</strong>：Record Lock、Gap Lock、Next-Key Lock<br><strong>表锁</strong>：开销小、并发低</p>'),
(71, 6, 69, '3.2 主从复制架构', 2, 50, 2, 0, '<h2>主从复制原理</h2><p>MySQL 主从复制（Replication）将主库的变更同步到从库，实现读写分离和高可用。</p><h3>复制流程</h3><ol><li>主库将数据变更记录到 <strong>binlog</strong>（二进制日志）</li><li>从库的 I/O 线程读取主库 binlog，写入 <strong>relay log</strong></li><li>从库的 SQL 线程重放 relay log，应用到从库数据</li></ol><h3>配置主从</h3><pre><code>-- 主库配置 my.cnf
server-id = 1
log-bin = mysql-bin
binlog-format = ROW

-- 从库配置 my.cnf
server-id = 2
relay-log = mysql-relay-bin

-- 从库执行
CHANGE MASTER TO
    MASTER_HOST=''master_host'',
    MASTER_USER=''repl_user'',
    MASTER_PASSWORD=''password'',
    MASTER_LOG_FILE=''mysql-bin.000001'',
    MASTER_LOG_POS=154;
START SLAVE;</code></pre>'),
(72, 6, 69, '3.3 分库分表策略', 2, 50, 3, 0, '<h2>为什么要分库分表</h2><p>当单表数据量过大（超过千万级）或 QPS 过高时，单机数据库会成为性能瓶颈，需要通过分库分表来水平扩展。</p><h3>分表策略</h3><ul><li><strong>垂直分表</strong>：按字段拆分，将不常用字段拆到扩展表</li><li><strong>水平分表</strong>：按行拆分，如按用户 ID 取模分 8 张表</li></ul><h3>分库策略</h3><ul><li><strong>垂直分库</strong>：按业务拆分，如用户库、订单库、商品库</li><li><strong>水平分库</strong>：同一业务的数据拆到多个库</li></ul><h3>Sharding 中间件</h3><p>常用中间件：ShardingSphere、MyCat、Vitess。它们对应用透明，自动处理 SQL 路由和结果聚合。</p><h3>分片键选择</h3><p>选择分片键的原则：</p><ul><li>高频查询条件字段</li><li>数据分布均匀，避免热点</li><li>避免跨分片查询</li></ul>');


-- -----------------------------------------------------------
-- 8. 更新课程1的一级章节 content 为 NULL（目录不需要内容）
-- -----------------------------------------------------------

UPDATE `t_chapter` SET `content` = NULL WHERE `id` IN (1, 5, 9);


-- -----------------------------------------------------------
-- 9. 为部分章节添加视频内容（使用示例视频）
-- -----------------------------------------------------------

-- 课程1 的部分二级章节添加视频
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 3;
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 7;
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 11;

-- 课程2 的部分二级章节添加视频
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 14;
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 18;
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 22;

-- 课程3 的部分二级章节添加视频
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 26;
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 30;
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 34;

-- 课程4 的部分二级章节添加视频
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 38;
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 42;
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 46;

-- 课程5 的部分二级章节添加视频
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 50;
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 54;
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 58;

-- 课程6 的部分二级章节添加视频
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 62;
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 66;
UPDATE `t_chapter` SET `chapter_type` = 1, `content` = '<video src="https://www.w3schools.com/html/mov_bbb.mp4" controls style="max-width:100%"></video>' WHERE `id` = 70;
