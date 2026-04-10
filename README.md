# lcs-ai-code

基于 **Spring Boot 3** 与 **LangChain4j** 的 AI 代码生成后端：支持对话式生成前端代码、流式输出、多生成模式（HTML / 多文件 / Vue 工程），并提供代码下载、静态预览与部署相关能力。

---

## 功能概览

| 能力 | 说明 |
|------|------|
| **对话生成代码** | 通过 SSE（`text/event-stream`）流式返回生成过程，便于前端实时展示 |
| **多种生成模式** | 原生 HTML、原生多文件、Vue 工程（含项目构建与工具调用等链路） |
| **用户与会话** | 注册 / 登录、基于 Spring Session + Redis 的会话、角色权限（如管理员） |
| **应用管理** | 应用的增删改查、封面与部署相关逻辑；聊天记录持久化 |
| **产物与预览** | 生成代码落盘至工作目录下 `tmp/code_output`；通过 `/api/static/{deployKey}/**` 访问静态预览 |
| **下载与截图** | 打包下载生成项目；网页截图（Selenium + WebDriverManager）等辅助能力 |
| **对象存储** | 集成腾讯云 COS（封面等资源上传，需配置 `cos.client`） |

---

## 技术栈

- **运行时**：Java 21  
- **框架**：Spring Boot 3.5.x、Spring Web、Spring AOP、Spring Session（Redis）  
- **数据访问**：MyBatis-Flex、MySQL（HikariCP）  
- **AI**：LangChain4j（OpenAI 兼容 API、流式与 Reactor）、Redis 相关社区 Starter（项目中对部分自动配置做了排除，可按需调整）  
- **缓存**：Caffeine  
- **API 文档**：Knife4j（OpenAPI 3）  
- **工具**：Hutool、Lombok  
- **其他**：Selenium（截图）、腾讯云 COS SDK  

---

## 环境要求

- JDK **21**  
- Maven **3.6+**  
- **MySQL** 5.7+ / 8.x（需先建库，表结构需与实体 `User`、`App`、`ChatHistory` 等一致，或自行维护迁移脚本）  
- **Redis**（Session 与 LangChain 相关能力依赖）  

---

## 快速开始

### 1. 克隆仓库

```bash
git clone https://github.com/lichunshenzuishuai/lcs-ai-code.git
cd lcs-ai-code
```

### 2. 配置数据库与 Redis

编辑 `src/main/resources/application.yml`（或通过环境变量 / `application-local.yml` 覆盖，勿将密钥提交到公开仓库）：

- `spring.datasource.url` / `username` / `password`：指向你的 MySQL 库（默认示例库名：`lcs_ai_code`）  
- `spring.data.redis.host` / `port` 等：指向本地或远程 Redis  

当前默认 **`spring.profiles.active: local`**，可按需增加 `application-local.yml` 仅本地使用。

### 3. 配置 AI 模型（OpenAI 兼容接口）

项目通过 `@ConfigurationProperties(prefix = "langchain4j.open-ai.chat-model")` 读取配置，需在配置文件中补充，例如：

```yaml
langchain4j:
  open-ai:
    chat-model:
      base-url: https://api.deepseek.com   # 或你的兼容网关地址
      api-key: ${YOUR_API_KEY}             # 建议使用环境变量注入
```

具体模型名等在 `ReasoningStreamingChatModelConfig` 等配置类中定义（如 DeepSeek 等），可按环境调整。

### 4. （可选）腾讯云 COS

若使用封面上传等功能，需配置：

```yaml
cos:
  client:
    host: https://your-bucket.cos.ap-xxx.myqcloud.com
    secret-id: ${COS_SECRET_ID}
    secret-key: ${COS_SECRET_KEY}
    region: ap-xxx
    bucket: your-bucket
```

### 5. 编译与运行

```bash
mvn clean package -DskipTests
java -jar target/lcs-ai-code-0.0.1-SNAPSHOT.jar
```

开发时可直接：

```bash
mvn spring-boot:run
```

默认服务：**端口 `8123`**，上下文路径 **`/api`**，即根地址为 `http://localhost:8123/api`。

---

## API 文档（Knife4j）

服务启动后，在浏览器打开（路径以你本地为准）：

```text
http://localhost:8123/api/doc.html
```

Controller 扫描包：`com.lcs.lcsaicode.controller`。

---

## 生成产物目录说明

| 配置项 / 常量 | 说明 |
|----------------|------|
| `AppConstant.CODE_OUTPUT_ROOT_DIR` | 默认：`{user.dir}/tmp/code_output`，生成代码写入此处，静态预览从此目录读取 |
| `AppConstant.CODE_DEPLOY_ROOT_DIR` | 默认：`{user.dir}/tmp/code_deploy`，与部署流程相关 |

部署访问域名等见 `AppConstant` 中的 `CODE_DEPLOY_HOST`（默认 `http://localhost`），生产环境请改为实际域名。

---

## 项目结构（简要）

```text
src/main/java/com/lcs/lcsaicode/
├── ai/              # LangChain4j 服务、工具（如文件写入）、消息模型
├── config/          # CORS、COS、流式模型、Redis 等
├── controller/      # REST：用户、应用、聊天记录、静态资源
├── core/            # 代码解析、保存、生成门面、Vue 工程构建等
├── service/         # 业务实现
├── mapper/          # MyBatis-Flex Mapper
└── model/           # 实体、DTO、VO、枚举

src/main/resources/
├── application.yml
├── mapper/          # XML（若使用）
└── prompt/          # 各模式系统提示词模板
```

---

## 参与贡献

欢迎 Issue / Pull Request。提交前请确保本地可编译，并避免将数据库口令、API Key、COS 密钥等敏感信息写入仓库。

---

## 许可证

若尚未选定许可证，可在仓库中补充 `LICENSE` 文件（例如 MIT、Apache-2.0）后再更新本段说明。
