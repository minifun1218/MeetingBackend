# 录制问题排查指南

## 当前问题

录制启动成功但文件大小为0，数据库中没有文件记录。

## 问题分析

### 1. 核心问题：录制立即 ABORTED

从日志可以看到：
- 录制启动成功：`status=EGRESS_STARTING`
- 几秒后变成：`status=EGRESS_ABORTED`
- 没有收到 LiveKit webhook 回调
- 没有生成录制文件

### 2. 可能的原因

#### A. MinIO 连接问题（最可能）

**问题：** LiveKit 服务器（`10.0.81.216`）无法访问 `localhost:9000` 的 MinIO

**当前配置：**
```yaml
minio:
  endpoint: http://localhost:9000  # ❌ LiveKit 服务器无法访问
  bucket-name: livekit-recordings
```

**解决方案：**
```yaml
minio:
  endpoint: http://10.0.81.216:9000  # ✅ 使用 LiveKit 可访问的 IP
  # 或者使用宿主机 IP
  endpoint: http://192.168.x.x:9000
```

#### B. LiveKit Webhook 路径问题（已修复）

**问题：** LiveKit 默认调用 `/api/livekit/webhook`，但应用之前只有 `/api/webhook/livekit/recording`

**解决方案：** 已创建 `LiveKitWebhookController.java` 来处理默认路径

**LiveKit 服务器配置（可选）：**
```yaml
# livekit.yaml
webhook:
  api_key: your-webhook-key
  urls:
    - http://10.0.81.216:8080/api/livekit/webhook  # 默认路径（推荐）
    # 或者
    - http://10.0.81.216:8080/api/webhook/livekit/recording  # 自定义路径
```

**注意：** 如果不配置 webhook，LiveKit 会尝试默认路径，现在已经支持。

#### C. 房间或流问题

**问题：** 录制启动时房间中没有活跃的音视频流

**检查：**
- 确保房间中至少有一个参与者
- 确保参与者已发布音频或视频轨道
- 录制应该在有流之后启动

## 修复步骤

### 步骤 1: 修复 MinIO Endpoint

编辑 `application.yml`：

```yaml
minio:
  # 方案1: 使用 LiveKit 服务器 IP（如果 MinIO 在同一台机器）
  endpoint: http://10.0.81.216:9000

  # 方案2: 使用宿主机 IP（如果 MinIO 在开发机）
  # endpoint: http://192.168.1.100:9000

  # 方案3: 使用 Docker 网络（如果都在 Docker 中）
  # endpoint: http://minio:9000
```

### 步骤 2: 配置 LiveKit Webhook

在 LiveKit 服务器上配置 webhook：

```bash
# 编辑 LiveKit 配置文件
vim /etc/livekit.yaml

# 添加 webhook 配置
webhook:
  api_key: your-webhook-key
  urls:
    - http://10.0.81.216:8080/api/webhook/livekit/recording
```

重启 LiveKit 服务：
```bash
systemctl restart livekit
```

### 步骤 3: 测试 MinIO 连接

从 LiveKit 服务器测试 MinIO 连接：

```bash
# SSH 到 LiveKit 服务器
ssh user@10.0.81.216

# 测试 MinIO 连接
curl -v http://localhost:9000/minio/health/live
curl -v http://10.0.81.216:9000/minio/health/live
```

### 步骤 4: 验证录制流程

1. 启动应用
2. 创建房间并加入
3. 确保发布了音视频流
4. 启动录制
5. 查看日志中的详细信息：
   - MinIO 配置详情
   - S3Upload 配置
   - LiveKit 返回的 error 信息

## 诊断日志

已添加详细日志，重启后会输出：

```
MinIO 配置详情: endpoint=http://localhost:9000, bucket=livekit-recordings, ...
S3Upload 配置: endpoint=http://localhost:9000, bucket=livekit-recordings, ...
LiveKit 录制启动成功: egressId=xxx, status=EGRESS_STARTING, error=...
```

如果有错误，会在 `error` 字段中显示。

## 常见错误信息

### 1. "failed to connect to s3"
- MinIO endpoint 不可达
- 检查网络连接和防火墙

### 2. "access denied"
- MinIO 凭证错误
- 检查 username/password

### 3. "bucket not found"
- Bucket 不存在
- 确保 `auto-create-bucket: true` 或手动创建

### 4. "no tracks to record"
- 房间中没有音视频流
- 确保参与者已发布轨道

## 验证清单

- [ ] MinIO 服务正常运行
- [ ] LiveKit 可以访问 MinIO endpoint
- [ ] LiveKit webhook 已配置
- [ ] Bucket 已创建
- [ ] 房间中有活跃的音视频流
- [ ] 应用可以接收 webhook 回调

## 下一步

1. 修改 `application.yml` 中的 MinIO endpoint
2. 重启应用
3. 测试录制功能
4. 查看新的详细日志
5. 根据日志中的 error 信息进一步排查
