# CGDI会议系统部署指南

## 系统架构

CGDI会议系统是一个基于Spring Boot的分布式在线会议系统，集成了以下技术栈：

- **后端框架**: Spring Boot 3.2.1 + Java 17
- **数据库**: MySQL 8.0 (结构化数据) + MongoDB (聊天消息)
- **缓存**: Redis
- **消息队列**: RabbitMQ
- **实时通信**: LiveKit Server
- **文件存储**: MinIO / 阿里云OSS

## 环境要求

### 基础环境
- Java 17+
- Maven 3.6+
- MySQL 8.0+
- MongoDB 4.4+
- Redis 6.0+
- RabbitMQ 3.8+

### 外部服务
- LiveKit Server
- MinIO Server (可选，也可使用阿里云OSS)

## 服务部署

### 1. MySQL 数据库

```bash
# 使用Docker部署
docker run -d \
  --name mysql-cgdi \
  -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=cgdi_meeting \
  -v mysql-data:/var/lib/mysql \
  mysql:8.0

# 导入数据库结构
mysql -h localhost -u root -p cgdi_meeting < src/main/resources/sql/schema.sql
```

### 2. MongoDB

```bash
# 使用Docker部署
docker run -d \
  --name mongodb-cgdi \
  -p 27017:27017 \
  -e MONGO_INITDB_DATABASE=cgdi_meeting_chat \
  -v mongodb-data:/data/db \
  mongo:4.4

# 初始化集合和索引
mongo cgdi_meeting_chat < src/main/resources/sql/mongodb-schema.js
```

### 3. Redis

```bash
# 使用Docker部署
docker run -d \
  --name redis-cgdi \
  -p 6379:6379 \
  -v redis-data:/data \
  redis:6.2-alpine redis-server --appendonly yes
```

### 4. RabbitMQ

```bash
# 使用Docker部署
docker run -d \
  --name rabbitmq-cgdi \
  -p 5672:5672 \
  -p 15672:15672 \
  -e RABBITMQ_DEFAULT_USER=admin \
  -e RABBITMQ_DEFAULT_PASS=admin123 \
  -v rabbitmq-data:/var/lib/rabbitmq \
  rabbitmq:3.8-management

# 访问管理界面: http://localhost:15672
# 用户名: admin, 密码: admin123
```

### 5. LiveKit Server

```bash
# 下载LiveKit Server
wget https://github.com/livekit/livekit/releases/download/v1.4.3/livekit_1.4.3_linux_amd64.tar.gz
tar -xzf livekit_1.4.3_linux_amd64.tar.gz

# 创建配置文件 livekit.yaml
cat > livekit.yaml << EOF
port: 7880
rtc:
  tcp_port: 7881
  port_range_start: 50000
  port_range_end: 60000
redis:
  address: localhost:6379
keys:
  devkey: secret
EOF

# 启动LiveKit Server
./livekit-server --config livekit.yaml
```

### 6. MinIO (可选)

```bash
# 使用Docker部署
docker run -d \
  --name minio-cgdi \
  -p 9000:9000 \
  -p 9001:9001 \
  -e MINIO_ROOT_USER=minioadmin \
  -e MINIO_ROOT_PASSWORD=minioadmin \
  -v minio-data:/data \
  minio/minio server /data --console-address ":9001"

# 访问管理界面: http://localhost:9001
# 用户名: minioadmin, 密码: minioadmin

# 创建存储桶
mc alias set local http://localhost:9000 minioadmin minioadmin
mc mb local/cgdi-meeting
```

## 应用配置

### application.yml 配置说明

```yaml
# 数据库配置
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/cgdi_meeting?useUnicode=true&characterEncoding=utf8&serverTimezone=GMT%2B8
    username: root
    password: root
    
  # MongoDB配置
  data:
    mongodb:
      host: localhost
      port: 27017
      database: cgdi_meeting_chat
      
  # Redis配置
  data:
    redis:
      host: localhost
      port: 6379
      
  # RabbitMQ配置
  rabbitmq:
    host: localhost
    port: 5672
    username: guest
    password: guest

# LiveKit配置
livekit:
  server-url: ws://localhost:7880
  api-key: devkey
  api-secret: secret
  
# MinIO配置
minio:
  endpoint: http://localhost:9000
  access-key: minioadmin
  secret-key: minioadmin
  bucket-name: cgdi-meeting
```

## 启动应用

### 1. 编译项目

```bash
mvn clean compile
```

### 2. 运行应用

```bash
# 开发环境
mvn spring-boot:run

# 或者打包后运行
mvn clean package
java -jar target/CGDIMeeting-0.0.1-SNAPSHOT.jar
```

### 3. 验证服务

- 应用访问地址: http://localhost:8080
- 健康检查: http://localhost:8080/actuator/health
- API文档: http://localhost:8080/swagger-ui.html (如果集成了Swagger)

## Docker Compose 一键部署

创建 `docker-compose.yml` 文件：

```yaml
version: '3.8'

services:
  mysql:
    image: mysql:8.0
    container_name: mysql-cgdi
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: cgdi_meeting
    ports:
      - "3306:3306"
    volumes:
      - mysql-data:/var/lib/mysql
      - ./src/main/resources/sql/schema.sql:/docker-entrypoint-initdb.d/schema.sql

  mongodb:
    image: mongo:4.4
    container_name: mongodb-cgdi
    environment:
      MONGO_INITDB_DATABASE: cgdi_meeting_chat
    ports:
      - "27017:27017"
    volumes:
      - mongodb-data:/data/db

  redis:
    image: redis:6.2-alpine
    container_name: redis-cgdi
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data
    command: redis-server --appendonly yes

  rabbitmq:
    image: rabbitmq:3.8-management
    container_name: rabbitmq-cgdi
    environment:
      RABBITMQ_DEFAULT_USER: admin
      RABBITMQ_DEFAULT_PASS: admin123
    ports:
      - "5672:5672"
      - "15672:15672"
    volumes:
      - rabbitmq-data:/var/lib/rabbitmq

  minio:
    image: minio/minio
    container_name: minio-cgdi
    environment:
      MINIO_ROOT_USER: minioadmin
      MINIO_ROOT_PASSWORD: minioadmin
    ports:
      - "9000:9000"
      - "9001:9001"
    volumes:
      - minio-data:/data
    command: server /data --console-address ":9001"

volumes:
  mysql-data:
  mongodb-data:
  redis-data:
  rabbitmq-data:
  minio-data:
```

启动所有服务：

```bash
docker-compose up -d
```

## 生产环境配置

### 1. 安全配置

- 修改默认密码
- 启用SSL/TLS
- 配置防火墙规则
- 设置访问控制

### 2. 性能优化

- 调整JVM参数
- 配置连接池大小
- 启用缓存
- 设置合适的超时时间

### 3. 监控和日志

- 集成Prometheus + Grafana
- 配置ELK日志收集
- 设置告警规则

## 常见问题

### 1. LiveKit连接失败
- 检查防火墙端口是否开放
- 确认WebRTC端口范围配置
- 验证API密钥配置

### 2. 文件上传失败
- 检查MinIO服务状态
- 验证存储桶权限
- 确认网络连接

### 3. 消息发送失败
- 检查RabbitMQ服务状态
- 验证队列配置
- 确认用户权限

## 技术支持

如有问题，请联系技术支持团队或查看项目文档。