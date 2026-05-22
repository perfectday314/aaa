# 校园自行车租赁系统

## 🚲 项目概述
校园自行车租赁系统是一个基于Spring Boot的Web应用，旨在为校园师生提供便捷的自行车租赁服务。系统实现了车辆位置地图展示、扫码/输入车号租车、计费与支付模拟、骑行记录与费用查询等核心功能。

## 🏗️ 技术架构
### 后端技术栈
- **框架**: Spring Boot 2.x
- **模板引擎**: Thymeleaf
- **数据持久层**: Spring Data JPA
- **数据库**: MySQL 8.0
- **构建工具**: Maven
- **服务器**: 内嵌Tomcat

### 前端技术栈
- **地图引擎**: Leaflet.js + OpenStreetMap
- **UI框架**: Bootstrap 5
- **图标库**: Bootstrap Icons
- **交互**: JavaScript (ES6+)

### 开发工具
- **IDE**: IntelliJ IDEA
- **数据库工具**: MySQL Workbench
- **版本控制**: Git
- **API测试**: Postman

## 📋 功能特性

### 1. 🗺️ 车辆位置地图展示
- 基于OpenStreetMap的交互式地图
- 实时显示校园内所有自行车位置
- 车辆状态可视化（可用/已租/维修）
- 多维度定位功能（校园中心/用户位置/车辆定位）

### 2. 🚴 车辆租赁管理
- 多种租赁方式：地图点击租车、列表选择租车
- 车辆状态实时更新
- 租赁历史记录保存

### 3. 💰 计费与支付系统
- 双模式计费：按时计费 + 按天计费
- 信用评分机制
- 支付状态管理
- 余额系统（模拟）

### 4. 📊 用户管理
- 用户注册与登录
- 个人信息管理
- 租赁记录查询
- 信用评分系统

### 5. 📁 项目结构
src/main/java/com/campus/bike/
├── controller/          # 控制器层
│   ├── BicycleController.java     # 自行车页面控制器
│   ├── BicycleApiController.java  # 自行车API控制器
│   ├── RentalController.java      # 租赁控制器
│   └── UserController.java        # 用户控制器
├── service/            # 服务层
│   ├── BicycleService.java
│   ├── RentalService.java
│   └── UserService.java
├── dao/               # 数据访问层
│   ├── BicycleRepository.java
│   ├── RentalRecordRepository.java
│   └── UserRepository.java
├── entity/            # 实体类
│   ├── Bicycle.java
│   ├── RentalRecord.java
│   └── User.java
├── dto/               # 数据传输对象
│   └── BicycleDTO.java
├── util/              # 工具类
│   ├── MapUtil.java
│   └── QRCodeUtil.java
└── config/            # 配置类

src/main/resources/
├── templates/         # 页面模板
│   ├── bicycle/       # 自行车相关页面
│   ├── rental/        # 租赁相关页面
│   ├── user/          # 用户相关页面
│   └── fragments/     # 页面片段
├── static/            # 静态资源
│   ├── css/
│   ├── js/
│   └── images/
└── application.properties  # 配置文件

环境要求
JDK 11+

MySQL 8.0+

Maven 3.6+

访问应用
打开浏览器访问：http://localhost:8080

测试账户
用户ID: 20230001
密码: 123456