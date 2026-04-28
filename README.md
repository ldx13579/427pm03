# 电影评价系统

一个功能完整的电影评价系统，采用前后端分离架构，前端使用 Vue 3，后端使用 Java Spring Boot。

## 功能特性

### 用户模块
- 用户注册与登录（支持 JWT 身份认证）
- 角色区分（普通用户 / 管理员）
- 用户个人中心
- 修改个人信息

### 电影模块
- 管理员可上传、编辑、下架电影
- 电影信息包括海报、简介、上映日期、导演、演员等
- 电影列表与筛选（按类型、地区筛选）
- 电影排序（按评分、热度、上映时间）

### 评分与评论模块
- 用户对电影进行 1-10 分评分
- 发布文字短评
- 支持修改删除自己的评论

### 收藏模块
- 用户可收藏电影
- 个人收藏列表

### 统计看板
- 电影平均分展示
- 评分分布可视化图表
- 热门电影排行榜
- 管理员数据统计看板

## 技术栈

### 后端
- Java 8
- Spring Boot 2.7.x
- Spring Security + JWT
- Spring Data JPA
- MySQL 8.x
- Maven

### 前端
- Vue 3
- Vite
- Vue Router 4
- Element Plus
- Axios
- ECharts（数据可视化）

## 项目结构

```
.
├── backend/                 # 后端项目
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/movie/
│   │   │   │   ├── config/          # 配置类
│   │   │   │   ├── controller/      # 控制器
│   │   │   │   ├── dto/             # 数据传输对象
│   │   │   │   ├── entity/          # 实体类
│   │   │   │   ├── repository/      # 数据访问层
│   │   │   │   ├── security/        # 安全认证
│   │   │   │   └── service/         # 业务逻辑层
│   │   │   └── resources/
│   │   │       ├── application.properties  # 配置文件
│   │   │       └── data.sql         # 初始化数据
│   └── pom.xml
│
└── frontend/                # 前端项目
    ├── src/
    │   ├── api/             # API 接口
    │   ├── router/          # 路由配置
    │   ├── views/           # 页面组件
    │   │   ├── admin/       # 管理后台页面
    │   │   ├── Home.vue
    │   │   ├── Login.vue
    │   │   ├── Register.vue
    │   │   ├── MovieList.vue
    │   │   ├── MovieDetail.vue
    │   │   ├── Profile.vue
    │   │   ├── Favorites.vue
    │   │   └── MyReviews.vue
    │   ├── App.vue
    │   └── main.js
    ├── index.html
    ├── package.json
    └── vite.config.js
```

## 环境要求

- JDK 1.8+
- Node.js 16+
- MySQL 8.x
- Maven 3.x

## 快速开始

### 1. 数据库准备

创建 MySQL 数据库：

```sql
CREATE DATABASE movie_review DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

修改 `backend/src/main/resources/application.properties` 中的数据库配置：

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/movie_review?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai
spring.datasource.username=root
spring.datasource.password=你的密码
```

### 2. 启动后端

```bash
cd backend
mvn clean install
mvn spring-boot:run
```

后端服务将在 `http://localhost:8080` 启动

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端服务将在 `http://localhost:3000` 启动

### 4. 测试账号

系统会自动创建测试数据，包括：

- **管理员账号**: admin / admin123
- **测试电影**: 10 部经典电影

## API 接口

### 认证接口
- `POST /api/auth/register` - 用户注册
- `POST /api/auth/login` - 用户登录

### 电影接口
- `GET /api/movies` - 获取电影列表（支持分页、筛选、排序）
- `GET /api/movies/{id}` - 获取电影详情
- `POST /api/movies` - 添加电影（管理员）
- `PUT /api/movies/{id}` - 更新电影（管理员）
- `DELETE /api/movies/{id}` - 删除电影（管理员）
- `PUT /api/movies/{id}/toggle-status` - 上下架电影（管理员）
- `GET /api/movies/top-rated` - 获取评分最高电影
- `GET /api/movies/most-viewed` - 获取浏览最多电影

### 评论接口
- `GET /api/reviews/movie/{movieId}` - 获取电影评论
- `GET /api/reviews/user/{userId}` - 获取用户评论
- `POST /api/reviews/movie/{movieId}` - 发表评论
- `PUT /api/reviews/{id}` - 更新评论
- `DELETE /api/reviews/{id}` - 删除评论

### 收藏接口
- `GET /api/favorites` - 获取我的收藏
- `POST /api/favorites/movie/{movieId}` - 添加收藏
- `DELETE /api/favorites/movie/{movieId}` - 取消收藏
- `GET /api/favorites/check/{movieId}` - 检查是否收藏

### 用户接口
- `GET /api/users/me` - 获取当前用户信息
- `PUT /api/users/me` - 更新用户信息

### 统计接口
- `GET /api/stats/movie/{movieId}` - 获取电影统计
- `GET /api/stats/overall` - 获取整体统计

## 页面说明

### 普通用户页面
- `/` - 首页（轮播图、热门电影）
- `/movies` - 电影列表（筛选、排序）
- `/movies/:id` - 电影详情（评分、评论、收藏）
- `/login` - 登录页
- `/register` - 注册页
- `/profile` - 个人中心
- `/favorites` - 我的收藏
- `/my-reviews` - 我的评论

### 管理员页面
- `/admin` - 管理后台首页
- `/admin/movies` - 电影管理（增删改查、上下架）
- `/admin/stats` - 数据统计看板

## 特性说明

### JWT 身份认证
- 登录成功后返回 JWT Token
- Token 有效期 24 小时
- 前端将 Token 存储在 localStorage
- 每个请求自动携带 Authorization 头部

### 角色权限控制
- **普通用户 (USER)**: 浏览电影、评分、评论、收藏
- **管理员 (ADMIN)**: 拥有所有普通用户权限 + 电影管理 + 数据统计

### 数据可视化
- 使用 ECharts 实现数据可视化
- 热门电影排行柱状图
- 评分分布柱状图
- 实时数据统计

## 开发说明

### 后端开发
- 遵循 RESTful API 设计规范
- 使用 JPA 进行数据持久化
- 统一异常处理
- 参数校验使用 JSR-303

### 前端开发
- Vue 3 Composition API
- Element Plus 组件库
- Axios 拦截器统一处理请求
- 路由守卫权限控制

## 数据库设计

### 主要数据表
- `users` - 用户表
- `movies` - 电影表
- `reviews` - 评论表
- `favorites` - 收藏表

### 关系说明
- 一个用户可以对多个电影进行评论
- 一个用户可以收藏多个电影
- 一个电影可以被多个用户评论
- 一个电影可以被多个用户收藏

## License

MIT License
