# LiveKit Egress 录制功能配置指南

## 问题诊断

如果遇到录制超时错误，可能是以下三个原因之一：

1. LiveKit 服务器没有启用 Egress 功能
2. 房间不存在或没有参与者
3. MinIO 连接问题

---

## 1. 检查并启用 LiveKit Egress 功能

### 1.1 检查 LiveKit 是否启用了 Egress

```bash
# 检查 LiveKit 日志
docker logs livekit-server 2>&1 | grep -i egress

# 或者查看 LiveKit 配置
docker exec livekit-server cat /etc/livekit.yaml | grep -A 10 egress
```

### 1.2 LiveKit 配置文件示例

创建或修改 `livekit.yaml` 配置文件：

```yaml
# livekit.yaml
port: 7880
rtc:
  port_range_start: 50000
  port_range_end: 60000
  use_external_ip: true

# 启用 Egress 功能
egress:
  enabled: true
  # Egress 服务地址（如果单独部署）
  # url: http://egress-service:9090
```

### 1.3 使用 Docker Compose 启动 LiveKit + Egress

创建 `docker-compose-livekit.yml`：

```yaml
version: '3.8'

services:
  livekit:
    image: livekit/livekit-server:latest
    command: --config /etc/livekit.yaml
    ports:
      - "7880:7880"
      - "7881:7881"
      - "50000-60000:50000-60000/udp"
    volumes:
      - ./livekit.yaml:/etc/livekit.yaml
    environment:
      - LIVEKIT_API_KEY=APIGuwnsyPFX466
      - LIVEKIT_API_SECRET=HfNiEcn4mCYSEjYXqXb4fsMcp6qxZCu5tZZF2ff07F4D

  egress:
    image: livekit/egress:latest
    environment:
      - EGRESS_API_KEY=APIGuwnsyPFX466
      - EGRESS_API_SECRET=HfNiEcn4mCYSEjYXqXb4fsMcp6qxZCu5tZZF2ff07F4D
      - EGRESS_WS_URL=ws://livekit:7880
    depends_on:
      - livekit
```

启动服务：

```bash
docker-compose -f docker-compose-livekit.yml up -d
```

---

## 2. 确保房间存在且有参与者

### 2.1 录制前的必要条件

LiveKit Egress 录制需要：
- ✅ 房间已创建
- ✅ 至少有一个参与者在房间中
- ✅ 参与者正在发布音视频流

### 2.2 测试流程

#### 步骤 1: 创建房间并加入

```bash
# 1. 创建房间
curl -X POST http://localhost:8080/api/meetings/rooms \
  -H "Content-Type: application/json" \
  -d '{
    "roomName": "test-room",
    "createdBy": "user-123",
    "maxParticipants": 10
  }'

# 2. 加入房间（获取 token）
curl -X POST http://localhost:8080/api/meetings/join \
  -H "Content-Type: application/json" \
  -d '{
    "roomName": "test-room",
    "userId": "user-123",
    "userName": "Test User"
  }'
```

#### 步骤 2: 使用前端加入房间

在浏览器中打开前端应用，使用返回的 token 加入房间并开启摄像头/麦克风。

#### 步骤 3: 开始录制

```bash
curl -X POST http://localhost:8080/api/recordings/start \
  -H "Content-Type: application/json" \
  -d '{
    "roomName": "test-room",
    "userId": "user-123",
    "recordingName": "test-recording",
    "format": "mp4",
    "quality": "high"
  }'
```

### 2.3 常见错误

**错误**: `room not found`
- **原因**: 房间不存在或已关闭
- **解决**: 先创建房间并确保有用户加入

**错误**: `no participants in room`
- **原因**: 房间中没有参与者
- **解决**: 至少需要一个用户在房间中

---

## 3. 配置 MinIO 存储

### 3.1 检查 MinIO 服务状态

```bash
# 检查 MinIO 是否运行
curl http://localhost:9000/minio/health/live

# 应该返回 200 OK
```

### 3.2 创建 MinIO Bucket

```bash
# 使用 mc 命令行工具
mc alias set local http://localhost:9000 admin admin123
mc mb local/recordings
mc policy set download local/recordings
```

### 3.3 验证 MinIO 配置

检查 `application.yml` 中的配置：

```yaml
minio:
  endpoint: http://localhost:9000
  username: admin
  password: admin123
  bucket-name: recordings
  path-prefix: meetings/recordings/
```

### 3.4 测试 MinIO 连接

```bash
# 测试上传文件
echo "test" > test.txt
mc cp test.txt local/recordings/test.txt

# 测试下载
mc cp local/recordings/test.txt downloaded.txt

# 清理测试文件
mc rm local/recordings/test.txt
rm test.txt downloaded.txt
```

---

## 4. 完整测试流程

### 4.1 启动所有服务

```bash
# 1. 启动基础服务
docker-compose up -d  # MySQL, MongoDB, Redis, RabbitMQ, MinIO

# 2. 启动 LiveKit + Egress
docker-compose -f docker-compose-livekit.yml up -d

# 3. 启动应用
mvn spring-boot:run
```

### 4.2 验证服务状态

```bash
# 检查 MySQL
mysql -u root -p -e "SELECT 1"

# 检查 MongoDB
mongosh --eval "db.runCommand({ ping: 1 })"

# 检查 Redis
redis-cli ping

# 检查 RabbitMQ
curl -u admin:Admin!123 http://localhost:15672/api/overview

# 检查 MinIO
curl http://localhost:9000/minio/health/live

# 检查 LiveKit
curl http://10.0.81.216:7880
```

### 4.3 测试录制功能

```bash
# 1. 创建房间
ROOM_RESPONSE=$(curl -s -X POST http://localhost:8080/api/meetings/rooms \
  -H "Content-Type: application/json" \
  -d '{
    "roomName": "test-room-'$(date +%s)'",
    "createdBy": "user-123",
    "maxParticipants": 10
  }')

echo "Room created: $ROOM_RESPONSE"

# 2. 加入房间
JOIN_RESPONSE=$(curl -s -X POST http://localhost:8080/api/meetings/join \
  -H "Content-Type: application/json" \
  -d '{
    "roomName": "test-room-'$(date +%s)'",
    "userId": "user-123",
    "userName": "Test User"
  }')

echo "Joined room: $JOIN_RESPONSE"

# 3. 等待用户在前端加入房间并开启音视频

# 4. 开始录制
RECORDING_RESPONSE=$(curl -s -X POST http://localhost:8080/api/recordings/start \
  -H "Content-Type: application/json" \
  -d '{
    "roomName": "test-room-'$(date +%s)'",
    "userId": "user-123",
    "recordingName": "test-recording",
    "format": "mp4",
    "quality": "high"
  }')

echo "Recording started: $RECORDING_RESPONSE"
```

---

## 5. 查看日志排查问题

### 5.1 应用日志

```bash
# 查看实时日志
tail -f logs/cgdi-meeting.log

# 过滤录制相关日志
tail -f logs/cgdi-meeting.log | grep -i "recording\|egress\|livekit"
```

### 5.2 LiveKit 日志

```bash
# 查看 LiveKit 日志
docker logs -f livekit-server

# 查看 Egress 日志
docker logs -f egress
```

### 5.3 RabbitMQ 管理界面

访问 http://localhost:15672
- 用户名: admin
- 密码: Admin!123

检查队列 `recording.events` 是否有消息。

---

## 6. 常见问题解决

### 问题 1: 连接超时

**症状**: `SocketTimeoutException: timeout`

**解决方案**:
1. 检查 LiveKit 服务器是否运行
2. 检查网络连接
3. 增加超时时间（已在代码中配置）

### 问题 2: 认证失败

**症状**: `permissions denied` 或 `unauthenticated`

**解决方案**:
1. 检查 `application.yml` 中的 API Key 和 Secret
2. 确保与 LiveKit 服务器配置一致

### 问题 3: 录制文件未保存

**症状**: `recording_file` 表为空

**解决方案**:
1. 检查 LiveKit Webhook 配置
2. 检查 RabbitMQ 消息队列
3. 查看应用日志中的 webhook 回调

### 问题 4: MinIO 上传失败

**症状**: 录制完成但文件不在 MinIO 中

**解决方案**:
1. 检查 MinIO 服务状态
2. 验证 bucket 是否存在
3. 检查 MinIO 访问凭证

---

## 7. 配置 LiveKit Webhook

LiveKit 需要配置 webhook 来通知录制完成事件。

### 7.1 修改 LiveKit 配置

在 `livekit.yaml` 中添加：

```yaml
webhook:
  api_key: APIGuwnsyPFX466
  urls:
    - http://your-backend-server:8080/api/webhook/livekit/recording
```

### 7.2 如果使用 Docker

```yaml
services:
  livekit:
    image: livekit/livekit-server:latest
    environment:
      - LIVEKIT_WEBHOOK_URLS=http://host.docker.internal:8080/api/webhook/livekit/recording
      - LIVEKIT_WEBHOOK_API_KEY=APIGuwnsyPFX466
```

### 7.3 测试 Webhook

```bash
# 手动发送测试 webhook
curl -X POST http://localhost:8080/api/webhook/test \
  -H "Content-Type: application/json" \
  -d '{}'

# 检查日志
tail -f logs/cgdi-meeting.log | grep webhook
```

---

## 8. 验证录制文件

### 8.1 查询数据库

```sql
-- 查看录制信息
SELECT * FROM recording_info ORDER BY start_time DESC LIMIT 10;

-- 查看录制文件
SELECT * FROM recording_file ORDER BY created_at DESC LIMIT 10;
```

### 8.2 查看 MinIO 文件

```bash
# 列出所有录制文件
mc ls local/recordings/meetings/recordings/

# 下载录制文件
mc cp local/recordings/meetings/recordings/test-room/recording.mp4 ./
```

### 8.3 通过 API 查询

```bash
# 查询房间的录制文件
curl http://localhost:8080/api/recordings/room/test-room

# 获取下载链接
curl -X POST http://localhost:8080/api/recordings/1/download
```

---

## 9. 性能优化建议

### 9.1 录制质量配置

根据需求选择合适的质量：

- **high**: 1920x1080, 4000kbps (适合高质量录制)
- **medium**: 1280x720, 2500kbps (推荐，平衡质量和大小)
- **low**: 854x480, 1000kbps (适合节省存储空间)

### 9.2 存储空间规划

估算存储需求：
- 1小时 high 质量录制 ≈ 1.8 GB
- 1小时 medium 质量录制 ≈ 1.1 GB
- 1小时 low 质量录制 ≈ 450 MB

### 9.3 清理策略

定期清理旧的录制文件：

```sql
-- 删除 30 天前的录制文件
DELETE FROM recording_file
WHERE created_at < DATE_SUB(NOW(), INTERVAL 30 DAY);
```

---

## 10. 联系支持

如果以上步骤都无法解决问题，请收集以下信息：

1. 应用日志: `logs/cgdi-meeting.log`
2. LiveKit 日志: `docker logs livekit-server`
3. Egress 日志: `docker logs egress`
4. 错误截图
5. 配置文件: `application.yml`, `livekit.yaml`

然后提交 Issue 到项目仓库。
