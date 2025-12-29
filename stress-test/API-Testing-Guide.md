# CGDI 会议系统 API 测试指南

## 基础信息

**服务器地址**: `http://localhost:8080`  
**API 版本**: v1  
**内容类型**: `application/json`

## 认证说明

大部分 API 需要在请求头中包含认证信息：
```
Authorization: Bearer <token>
Content-Type: application/json
```

## API 接口列表

### 1. 用户认证相关

#### 1.1 用户登录
- **URL**: `POST /api/auth/login`
- **描述**: 用户登录获取访问令牌
- **请求体**:
```json
{
  "username": "testuser",
  "password": "password123"
}
```
- **响应示例**:
```json
{
  "success": true,
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "user": {
      "id": "user123",
      "username": "testuser",
      "email": "test@example.com"
    }
  }
}
```

#### 1.2 用户注册
- **URL**: `POST /api/auth/register`
- **描述**: 新用户注册
- **请求体**:
```json
{
  "username": "newuser",
  "email": "newuser@example.com",
  "password": "password123",
  "confirmPassword": "password123"
}
```

#### 1.3 刷新令牌
- **URL**: `POST /api/auth/refresh`
- **描述**: 刷新访问令牌
- **请求头**: `Authorization: Bearer <refresh_token>`

### 2. 会议房间管理

#### 2.1 创建会议房间
- **URL**: `POST /api/meetings/rooms`
- **描述**: 创建新的会议房间
- **请求头**: 需要认证
- **请求体**:
```json
{
  "name": "项目讨论会议",
  "description": "讨论项目进展和下一步计划",
  "maxParticipants": 50,
  "isPrivate": false,
  "password": "",
  "scheduledTime": "2024-01-20T10:00:00Z",
  "duration": 120
}
```
- **响应示例**:
```json
{
  "success": true,
  "data": {
    "roomId": "room_abc123",
    "name": "项目讨论会议",
    "joinUrl": "http://localhost:8080/join/room_abc123",
    "createdAt": "2024-01-20T09:00:00Z"
  }
}
```

#### 2.2 获取会议房间信息
- **URL**: `GET /api/meetings/rooms/{roomId}`
- **描述**: 获取指定会议房间的详细信息
- **路径参数**: `roomId` - 会议房间ID
- **请求头**: 需要认证

#### 2.3 获取会议房间列表
- **URL**: `GET /api/meetings/rooms`
- **描述**: 获取用户可访问的会议房间列表
- **请求头**: 需要认证
- **查询参数**:
  - `page`: 页码（默认1）
  - `size`: 每页数量（默认10）
  - `status`: 房间状态（active, scheduled, ended）

#### 2.4 更新会议房间
- **URL**: `PUT /api/meetings/rooms/{roomId}`
- **描述**: 更新会议房间信息
- **路径参数**: `roomId` - 会议房间ID
- **请求头**: 需要认证
- **请求体**: 与创建房间相同

#### 2.5 删除会议房间
- **URL**: `DELETE /api/meetings/rooms/{roomId}`
- **描述**: 删除会议房间
- **路径参数**: `roomId` - 会议房间ID
- **请求头**: 需要认证

#### 2.6 生成加入令牌
- **URL**: `POST /api/meetings/rooms/{roomId}/join-token`
- **描述**: 为指定用户生成会议加入令牌
- **路径参数**: `roomId` - 会议房间ID
- **请求头**: 需要认证
- **请求体**:
```json
{
  "userId": "user123",
  "role": "participant",
  "expiresIn": 3600
}
```

### 3. 会议参与者管理

#### 3.1 加入会议
- **URL**: `POST /api/meetings/rooms/{roomId}/join`
- **描述**: 用户加入会议房间
- **路径参数**: `roomId` - 会议房间ID
- **请求头**: 需要认证
- **请求体**:
```json
{
  "token": "join_token_here",
  "deviceInfo": {
    "type": "web",
    "browser": "Chrome",
    "version": "120.0"
  }
}
```

#### 3.2 离开会议
- **URL**: `POST /api/meetings/rooms/{roomId}/leave`
- **描述**: 用户离开会议房间
- **路径参数**: `roomId` - 会议房间ID
- **请求头**: 需要认证

#### 3.3 获取参与者列表
- **URL**: `GET /api/meetings/rooms/{roomId}/participants`
- **描述**: 获取会议房间的参与者列表
- **路径参数**: `roomId` - 会议房间ID
- **请求头**: 需要认证

### 4. 聊天消息管理

#### 4.1 发送聊天消息
- **URL**: `POST /api/meetings/rooms/{roomId}/messages`
- **描述**: 在会议房间中发送聊天消息
- **路径参数**: `roomId` - 会议房间ID
- **请求头**: 需要认证
- **请求体**:
```json
{
  "content": "大家好，会议开始了！",
  "type": "text",
  "replyTo": null
}
```

#### 4.2 获取聊天历史
- **URL**: `GET /api/meetings/rooms/{roomId}/messages`
- **描述**: 获取会议房间的聊天历史记录
- **路径参数**: `roomId` - 会议房间ID
- **请求头**: 需要认证
- **查询参数**:
  - `page`: 页码（默认1）
  - `size`: 每页数量（默认20）
  - `before`: 获取指定时间之前的消息

#### 4.3 删除聊天消息
- **URL**: `DELETE /api/meetings/rooms/{roomId}/messages/{messageId}`
- **描述**: 删除指定的聊天消息
- **路径参数**: 
  - `roomId` - 会议房间ID
  - `messageId` - 消息ID
- **请求头**: 需要认证

### 5. 文件存储管理

#### 5.1 上传文件
- **URL**: `POST /api/files/upload`
- **描述**: 上传文件到服务器
- **请求头**: 
  - `Authorization: Bearer <token>`
  - `Content-Type: multipart/form-data`
- **请求体**: FormData
  - `file`: 文件对象
  - `roomId`: 会议房间ID（可选）
  - `description`: 文件描述（可选）

#### 5.2 下载文件
- **URL**: `GET /api/files/{fileId}/download`
- **描述**: 下载指定文件
- **路径参数**: `fileId` - 文件ID
- **请求头**: 需要认证

#### 5.3 获取文件信息
- **URL**: `GET /api/files/{fileId}`
- **描述**: 获取文件的详细信息
- **路径参数**: `fileId` - 文件ID
- **请求头**: 需要认证

#### 5.4 获取文件列表
- **URL**: `GET /api/files`
- **描述**: 获取用户的文件列表
- **请求头**: 需要认证
- **查询参数**:
  - `roomId`: 按会议房间过滤
  - `type`: 按文件类型过滤
  - `page`: 页码
  - `size`: 每页数量

#### 5.5 删除文件
- **URL**: `DELETE /api/files/{fileId}`
- **描述**: 删除指定文件
- **路径参数**: `fileId` - 文件ID
- **请求头**: 需要认证

### 6. 会议录制管理

#### 6.1 开始录制
- **URL**: `POST /api/meetings/rooms/{roomId}/recording/start`
- **描述**: 开始录制会议
- **路径参数**: `roomId` - 会议房间ID
- **请求头**: 需要认证
- **请求体**:
```json
{
  "quality": "HD",
  "includeAudio": true,
  "includeVideo": true,
  "includeScreen": true
}
```

#### 6.2 停止录制
- **URL**: `POST /api/meetings/rooms/{roomId}/recording/stop`
- **描述**: 停止录制会议
- **路径参数**: `roomId` - 会议房间ID
- **请求头**: 需要认证

#### 6.3 获取录制列表
- **URL**: `GET /api/meetings/rooms/{roomId}/recordings`
- **描述**: 获取会议的录制文件列表
- **路径参数**: `roomId` - 会议房间ID
- **请求头**: 需要认证

#### 6.4 下载录制文件
- **URL**: `GET /api/recordings/{recordingId}/download`
- **描述**: 下载录制文件
- **路径参数**: `recordingId` - 录制文件ID
- **请求头**: 需要认证

### 7. 会议邀请管理

#### 7.1 发送会议邀请
- **URL**: `POST /api/meetings/rooms/{roomName}/invitations`
- **描述**: 向指定用户发送会议邀请
- **路径参数**: `roomName` - 会议房间名称
- **请求头**: 需要认证
- **请求体**:
```json
{
  "inviteeId": "user_002",
  "message": "请参加项目讨论会议",
  "expiresInHours": 24,
  "allowForward": false
}
```
- **响应示例**:
```json
{
  "success": true,
  "invitationId": "inv_1737481273123",
  "message": "邀请已发送",
  "roomName": "project-meeting",
  "inviteeId": "user_002"
}
```

#### 7.2 获取收到的邀请列表
- **URL**: `GET /api/meetings/invitations/received`
- **描述**: 获取当前用户收到的会议邀请列表
- **请求头**: 需要认证
- **响应示例**:
```json
[
  {
    "invitationId": "inv_123456",
    "roomName": "项目讨论会议",
    "inviterName": "张三",
    "inviterId": "user_001",
    "status": "pending",
    "createdAt": 1737477673123,
    "message": "请参加项目讨论会议"
  }
]
```

#### 7.3 获取发送的邀请列表
- **URL**: `GET /api/meetings/invitations/sent`
- **描述**: 获取当前用户发送的会议邀请列表
- **请求头**: 需要认证
- **响应示例**:
```json
[
  {
    "invitationId": "inv_789012",
    "roomName": "团队会议",
    "inviteeName": "李四",
    "inviteeId": "user_002",
    "status": "accepted",
    "createdAt": 1737474073123,
    "respondedAt": 1737477673123
  }
]
```

#### 7.4 接受会议邀请
- **URL**: `POST /api/meetings/invitations/{invitationId}/accept`
- **描述**: 接受指定的会议邀请
- **路径参数**: `invitationId` - 邀请ID
- **请求头**: 需要认证
- **响应示例**:
```json
{
  "success": true,
  "message": "邀请已接受",
  "invitationId": "inv_123456",
  "status": "accepted"
}
```

#### 7.5 拒绝会议邀请
- **URL**: `POST /api/meetings/invitations/{invitationId}/reject`
- **描述**: 拒绝指定的会议邀请
- **路径参数**: `invitationId` - 邀请ID
- **请求头**: 需要认证
- **请求体**:
```json
{
  "reason": "时间冲突，无法参加"
}
```
- **响应示例**:
```json
{
  "success": true,
  "message": "邀请已拒绝",
  "invitationId": "inv_123456",
  "status": "rejected",
  "reason": "时间冲突，无法参加"
}
```

#### 7.6 撤销会议邀请
- **URL**: `DELETE /api/meetings/invitations/{invitationId}`
- **描述**: 撤销已发送的会议邀请
- **路径参数**: `invitationId` - 邀请ID
- **请求头**: 需要认证
- **响应示例**:
```json
{
  "success": true,
  "message": "邀请已撤销",
  "invitationId": "inv_123456",
  "status": "cancelled"
}
```

#### 7.7 获取会议房间邀请列表
- **URL**: `GET /api/meetings/rooms/{roomName}/invitations`
- **描述**: 获取指定会议房间的邀请列表（房间管理员可查看）
- **路径参数**: `roomName` - 会议房间名称
- **请求头**: 需要认证
- **查询参数**:
  - `status`: 邀请状态过滤（pending, accepted, rejected, cancelled, all）
- **响应示例**:
```json
[
  {
    "invitationId": "inv_111",
    "inviteeName": "王五",
    "inviteeId": "user_003",
    "status": "pending",
    "createdAt": 1737479473123
  },
  {
    "invitationId": "inv_222",
    "inviteeName": "赵六",
    "inviteeId": "user_004",
    "status": "accepted",
    "createdAt": 1737477673123,
    "respondedAt": 1737479473123
  }
]
```

### 8. 系统状态和健康检查

#### 8.1 健康检查
- **URL**: `GET /api/health`
- **描述**: 检查系统健康状态
- **请求头**: 无需认证
- **响应示例**:
```json
{
  "status": "UP",
  "timestamp": "2024-01-20T10:00:00Z",
  "services": {
    "database": "UP",
    "redis": "UP",
    "rabbitmq": "UP"
  }
}
```

#### 8.2 系统信息
- **URL**: `GET /api/system/info`
- **描述**: 获取系统基本信息
- **请求头**: 需要管理员认证

#### 8.3 系统统计
- **URL**: `GET /api/system/stats`
- **描述**: 获取系统使用统计
- **请求头**: 需要管理员认证

## WebSocket 连接

### 连接地址
- **URL**: `ws://localhost:8080/ws/meetings/{roomId}`
- **协议**: WebSocket
- **认证**: 通过查询参数传递token: `?token=<access_token>`

### 消息格式

#### 发送消息格式
```json
{
  "type": "chat_message",
  "data": {
    "content": "Hello everyone!",
    "timestamp": "2024-01-20T10:00:00Z"
  }
}
```

#### 接收消息格式
```json
{
  "type": "user_joined",
  "data": {
    "userId": "user123",
    "username": "张三",
    "timestamp": "2024-01-20T10:00:00Z"
  }
}
```

### 支持的消息类型
- `chat_message`: 聊天消息
- `user_joined`: 用户加入
- `user_left`: 用户离开
- `typing_start`: 开始输入
- `typing_stop`: 停止输入
- `ping`: 心跳检测
- `pong`: 心跳响应

## 错误响应格式

所有 API 的错误响应都遵循统一格式：

```json
{
  "success": false,
  "error": {
    "code": "ROOM_NOT_FOUND",
    "message": "会议房间不存在",
    "details": {
      "roomId": "room_abc123"
    }
  },
  "timestamp": "2024-01-20T10:00:00Z"
}
```

### 常见错误码
- `UNAUTHORIZED`: 未授权访问
- `FORBIDDEN`: 权限不足
- `NOT_FOUND`: 资源不存在
- `VALIDATION_ERROR`: 请求参数验证失败
- `ROOM_FULL`: 会议房间已满
- `ROOM_NOT_FOUND`: 会议房间不存在
- `INVALID_TOKEN`: 无效的访问令牌
- `TOKEN_EXPIRED`: 访问令牌已过期

## 测试数据示例

### 测试用户
```json
{
  "username": "testuser1",
  "password": "password123",
  "email": "test1@example.com"
}
```

### 测试会议房间
```json
{
  "name": "测试会议室",
  "description": "用于API测试的会议室",
  "maxParticipants": 10,
  "isPrivate": false
}
```

## 性能测试建议

### 并发测试场景
1. **用户登录**: 100个并发用户同时登录
2. **创建房间**: 50个用户同时创建会议房间
3. **加入会议**: 200个用户同时加入同一个会议
4. **发送消息**: 100个用户每秒发送1条消息
5. **文件上传**: 20个用户同时上传文件

### 压力测试参数
- **并发用户数**: 100-1000
- **测试持续时间**: 5-30分钟
- **请求间隔**: 1-5秒
- **超时设置**: 30秒

## 注意事项

1. **认证令牌**: 大部分API需要有效的JWT令牌
2. **速率限制**: 某些API可能有速率限制，注意控制请求频率
3. **文件大小**: 文件上传限制为100MB
4. **WebSocket连接**: 需要处理连接断开和重连逻辑
5. **错误处理**: 建议实现完整的错误处理机制

## 联系支持

如有问题，请联系开发团队：
- 邮箱: dev@cgdi.com
- 文档: http://localhost:8080/api-docs
- Swagger UI: http://localhost:8080/swagger-ui.html