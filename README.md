# 在线考试系统

基于 Spring Boot + Vue 3 开发的在线考试系统，支持多种角色管理、题库管理、自动组卷、在线考试、自动阅卷等功能。

## 功能特性

### 用户模块
- 支持三种角色：管理员、教师、学生
- 支持用户名、手机号、学号三种登录方式
- 用户注册、登录、权限管理

### 题库管理
- 支持单选题、多选题、判断题、填空题、主观题
- 题目增删改查
- Excel模板导入导出
- 按题型、知识点、难度筛选

### 自动组卷
- 按题型、知识点、难度随机抽题
- 支持设置总分、考试时长
- 支持多规则组卷

### 在线考试
- 倒计时显示
- 自动保存答案
- 答题卡导航
- 题目标记功能
- 防切屏提醒
- 超时自动交卷

### 自动阅卷
- 客观题系统自动判分
- 填空题支持模糊匹配
- 主观题留待教师人工批阅

### 防作弊功能
- 随机打乱题目顺序
- 随机打乱选项顺序
- 记录切屏次数并预警

## 技术栈

### 后端
- Spring Boot 2.7.x
- Spring Security
- MyBatis-Plus
- MySQL 8.x
- JWT
- Hutool
- Apache POI

### 前端
- Vue 3
- Vue Router 4
- Pinia
- Element Plus
- Axios
- Vite

## 项目结构

```
├── backend/                          # 后端项目
│   ├── src/main/java/com/exam/
│   │   ├── common/                   # 通用类
│   │   │   └── Result.java           # 统一响应
│   │   ├── config/                   # 配置类
│   │   │   ├── MybatisPlusConfig.java
│   │   │   └── SecurityConfig.java
│   │   ├── controller/               # 控制器
│   │   │   ├── AuthController.java
│   │   │   ├── ExamPaperController.java
│   │   │   ├── ExamRecordController.java
│   │   │   └── QuestionController.java
│   │   ├── dto/                      # 数据传输对象
│   │   ├── entity/                   # 实体类
│   │   ├── filter/                   # 过滤器
│   │   │   └── JwtAuthenticationFilter.java
│   │   ├── mapper/                   # Mapper接口
│   │   ├── service/                  # 服务层
│   │   └── utils/                  # 工具类
│   └── src/main/resources/
│       ├── application.yml          # 配置文件
│       └── sql/init.sql           # 数据库初始化脚本
│
├── frontend/                         # 前端项目
│   ├── src/
│   │   ├── api/                   # API接口
│   │   ├── layout/                # 布局组件
│   │   ├── router/               # 路由配置
│   │   ├── utils/                # 工具函数
│   │   ├── views/               # 页面组件
│   │   │   ├── dashboard/      # 首页
│   │   │   ├── exam/           # 考试相关页面
│   │   │   ├── login/          # 登录
│   │   │   ├── paper/           # 试卷管理
│   │   │   ├── question/        # 题库管理
│   │   │   └── register/        # 注册
│   │   ├── App.vue
│   │   └── main.js
│   ├── index.html
│   ├── package.json
│   └── vite.config.js
│
└── README.md
```

## 快速开始

### 环境要求
- JDK 1.8+
- Node.js 16+
- MySQL 8.x
- Maven 3.6+

### 后端启动

1. 创建数据库并执行初始化脚本
```sql
-- 执行 backend/src/main/resources/sql/init.sql
```

2. 修改数据库配置（如需要）
```yaml
# backend/src/main/resources/application.yml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/exam_system
    username: root
    password: your_password
```

3. 启动后端服务
```bash
cd backend
mvn spring-boot:run
```
服务将在 http://localhost:8080 启动

### 前端启动

1. 安装依赖
```bash
cd frontend
npm install
```

2. 启动开发服务器
```bash
npm run dev
```
服务将在 http://localhost:3000 启动

### 默认账号

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 管理员 | admin | admin123 |

## API 接口

### 认证接口
- `POST /api/auth/login` - 登录
- `POST /api/auth/register` - 注册

### 题库接口
- `GET /api/question/page` - 题目分页列表
- `POST /api/question/add` - 新增题目
- `PUT /api/question/update` - 更新题目
- `DELETE /api/question/delete/{id}` - 删除题目
- `POST /api/question/import` - 导入题目
- `GET /api/question/export/template` - 下载导入模板

### 试卷接口
- `GET /api/paper/page` - 试卷分页列表
- `POST /api/paper/generate` - 自动组卷
- `GET /api/paper/detail/{id}` - 试卷详情
- `GET /api/paper/questions/shuffled/{id}` - 获取打乱顺序的题目

### 考试接口
- `POST /api/exam/start/{paperId}` - 开始考试
- `POST /api/exam/save-answer` - 保存答案
- `POST /api/exam/submit/{recordId}` - 提交考试
- `GET /api/exam/record/{recordId}` - 获取考试记录
- `POST /api/exam/screen-switch/{recordId}` - 记录切屏
- `GET /api/exam/my-records` - 获取我的考试记录

## 防作弊说明

系统包含以下防作弊措施：

1. **题目随机化**
   - 每次考试题目顺序随机
   - 单选题选项顺序随机

2. **切屏检测**
   - 检测页面可见性变化
   - 记录切屏次数
   - 首次切屏弹出警告

3. **考试监控**
   - 实时保存答案
   - 超时自动交卷
   - 记录考试时间

## 许可证

MIT License
