# 仿淘宝商城

## How to Run

```bash
# 克隆项目后，在项目根目录执行：
docker-compose up --build -d

# 等待所有服务启动完成后，访问：
# 用户端：http://localhost:8081
# 后端API：http://localhost:8080
```

停止服务：

```bash
docker-compose down
```

清除数据重新初始化：

```bash
docker-compose down -v
docker-compose up --build -d
```

## Services

| 服务 | 说明 | 端口 |
|------|------|------|
| frontend-user | 用户端（Vue3 + Nginx） | 8081 |
| backend | 后端 API（Spring Boot） | 8080 |
| mysql | 数据库（MySQL 8.0） | 3307 |

## 测试账号

| 用户名 | 密码 | 说明 |
|--------|------|------|
| admin | 123456 | 管理员 |
| test | 123456 | 测试用户 |

## 题目内容

技术栈基于springboot+vue3完成仿淘宝商城设计，包括不限于登录、首页、分类、商品详情页、购物车管理、评论管理等功能，追求简洁，不需要过于复杂，能简单实现上述功能。

---

## 项目介绍

基于 Spring Boot 3 + Vue 3 的仿淘宝电商平台，采用前后端分离架构，Docker 一键部署。

### 技术栈

- 后端：Spring Boot 3.2 + MyBatis + MySQL 8.0
- 前端：Vue 3 + Vue Router + Axios + Vite
- 部署：Docker + Docker Compose + Nginx

### 功能模块

- 用户登录 / 注册
- 首页商品推荐 + 分类快捷入口
- 商品分类浏览（左侧分类导航）
- 商品详情页（图片、价格、描述、库存）
- 购物车管理（增删改查、数量调整、清空）
- 商品评价（星级评分、发表评论、评论列表）
- 商品搜索

## 项目组织架构

```
taobao-mall/
├── docker-compose.yml
├── .gitignore
├── README.md
├── backend/                    # Spring Boot 3 后端
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/mall/
│       │   ├── common/         # 统一响应封装
│       │   ├── config/         # 跨域、拦截器、安全等配置
│       │   ├── controller/     # 接口层（用户/商品/购物车/分类/评论）
│       │   ├── dto/            # 请求参数校验
│       │   ├── entity/         # 数据实体
│       │   └── mapper/         # MyBatis Mapper 接口
│       └── resources/
│           ├── mapper/         # MyBatis XML 映射
│           ├── application.yml
│           └── schema.sql      # 建表及初始数据
└── frontend-user/              # Vue 3 + Vite 用户端
    ├── Dockerfile
    ├── nginx.conf
    └── src/
        ├── api/                # Axios 接口封装
        ├── components/         # 公共组件
        ├── router/             # 路由配置
        ├── utils/              # 工具函数
        └── views/              # 页面（首页/登录/分类/详情/购物车/搜索）
```
