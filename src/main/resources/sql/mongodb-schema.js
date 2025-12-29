// CGDI会议系统 MongoDB 集合结构
// 数据库: cgdi_meeting_chat

// 使用数据库
use('cgdi_meeting_chat');

// 1. 聊天消息集合 (chat_messages)
// 对应实体类: ChatMessage
db.createCollection('chat_messages', {
  validator: {
    $jsonSchema: {
      bsonType: 'object',
      required: ['roomName', 'userId', 'userName', 'content', 'messageType', 'timestamp'],
      properties: {
        _id: {
          bsonType: 'objectId',
          description: '消息唯一标识'
        },
        roomName: {
          bsonType: 'string',
          description: '会议房间名称'
        },
        userId: {
          bsonType: 'string',
          description: '发送者用户ID'
        },
        userName: {
          bsonType: 'string',
          description: '发送者用户名'
        },
        content: {
          bsonType: 'string',
          description: '消息内容'
        },
        messageType: {
          bsonType: 'string',
          enum: ['TEXT', 'SYSTEM', 'USER_JOINED', 'USER_LEFT'],
          description: '消息类型'
        },
        timestamp: {
          bsonType: 'date',
          description: '发送时间'
        },
        clientMessageId: {
          bsonType: 'string',
          description: '客户端消息ID，用于去重'
        }
      }
    }
  }
});

// 创建索引
db.chat_messages.createIndex({ 'roomName': 1 }, { name: 'idx_room_name' });
db.chat_messages.createIndex({ 'userId': 1 }, { name: 'idx_user_id' });
db.chat_messages.createIndex({ 'timestamp': -1 }, { name: 'idx_timestamp_desc' });
db.chat_messages.createIndex({ 'roomName': 1, 'timestamp': -1 }, { name: 'idx_room_timestamp' });
db.chat_messages.createIndex({ 'clientMessageId': 1 }, { name: 'idx_client_message_id', sparse: true });

// 创建复合索引用于分页查询
db.chat_messages.createIndex(
  { 'roomName': 1, 'timestamp': -1, '_id': 1 },
  { name: 'idx_room_timestamp_id' }
);

// 创建TTL索引，自动删除90天前的消息(可选)
// db.chat_messages.createIndex(
//   { 'timestamp': 1 },
//   { expireAfterSeconds: 7776000, name: 'idx_ttl_90days' }
// );

// 2. 会议事件日志集合 (meeting_events) - 可选
db.createCollection('meeting_events', {
  validator: {
    $jsonSchema: {
      bsonType: 'object',
      required: ['roomName', 'eventType', 'timestamp'],
      properties: {
        _id: {
          bsonType: 'objectId'
        },
        roomName: {
          bsonType: 'string',
          description: '房间名称'
        },
        eventType: {
          bsonType: 'string',
          enum: ['ROOM_CREATED', 'USER_JOINED', 'USER_LEFT', 'RECORDING_STARTED', 'RECORDING_STOPPED', 'ROOM_ENDED'],
          description: '事件类型'
        },
        userId: {
          bsonType: 'string',
          description: '相关用户ID'
        },
        userName: {
          bsonType: 'string',
          description: '相关用户名'
        },
        eventData: {
          bsonType: 'object',
          description: '事件详细数据'
        },
        timestamp: {
          bsonType: 'date',
          description: '事件时间'
        }
      }
    }
  }
});

// 为事件日志创建索引
db.meeting_events.createIndex({ 'roomName': 1 }, { name: 'idx_event_room_name' });
db.meeting_events.createIndex({ 'eventType': 1 }, { name: 'idx_event_type' });
db.meeting_events.createIndex({ 'timestamp': -1 }, { name: 'idx_event_timestamp' });
db.meeting_events.createIndex({ 'roomName': 1, 'timestamp': -1 }, { name: 'idx_event_room_timestamp' });

// 3. 用户在线状态集合 (user_presence) - 可选
db.createCollection('user_presence', {
  validator: {
    $jsonSchema: {
      bsonType: 'object',
      required: ['userId', 'roomName', 'status', 'lastSeen'],
      properties: {
        _id: {
          bsonType: 'objectId'
        },
        userId: {
          bsonType: 'string',
          description: '用户ID'
        },
        userName: {
          bsonType: 'string',
          description: '用户名'
        },
        roomName: {
          bsonType: 'string',
          description: '房间名称'
        },
        status: {
          bsonType: 'string',
          enum: ['ONLINE', 'OFFLINE', 'AWAY'],
          description: '在线状态'
        },
        lastSeen: {
          bsonType: 'date',
          description: '最后活跃时间'
        },
        connectionId: {
          bsonType: 'string',
          description: '连接ID'
        }
      }
    }
  }
});

// 为用户在线状态创建索引
db.user_presence.createIndex({ 'userId': 1, 'roomName': 1 }, { name: 'idx_user_room', unique: true });
db.user_presence.createIndex({ 'roomName': 1 }, { name: 'idx_presence_room' });
db.user_presence.createIndex({ 'status': 1 }, { name: 'idx_presence_status' });
db.user_presence.createIndex({ 'lastSeen': 1 }, { name: 'idx_last_seen' });

// 创建TTL索引，自动清理离线用户记录
db.user_presence.createIndex(
  { 'lastSeen': 1 },
  { expireAfterSeconds: 3600, name: 'idx_ttl_presence', partialFilterExpression: { status: 'OFFLINE' } }
);

// 示例数据插入
// 插入示例聊天消息
db.chat_messages.insertMany([
  {
    roomName: 'test-room-001',
    userId: 'user001',
    userName: '张三',
    content: '大家好，会议开始了',
    messageType: 'TEXT',
    timestamp: new Date(),
    clientMessageId: 'msg_' + new Date().getTime()
  },
  {
    roomName: 'test-room-001',
    userId: 'system',
    userName: '系统',
    content: '用户 张三 加入了会议',
    messageType: 'USER_JOINED',
    timestamp: new Date()
  }
]);

// 插入示例事件日志
db.meeting_events.insertMany([
  {
    roomName: 'test-room-001',
    eventType: 'ROOM_CREATED',
    userId: 'user001',
    userName: '张三',
    eventData: {
      maxParticipants: 50,
      recordingEnabled: true
    },
    timestamp: new Date()
  },
  {
    roomName: 'test-room-001',
    eventType: 'USER_JOINED',
    userId: 'user001',
    userName: '张三',
    eventData: {
      role: 'HOST',
      joinTime: new Date()
    },
    timestamp: new Date()
  }
]);

// 常用查询示例

// 1. 查询房间最近的聊天消息（分页）
// db.chat_messages.find({ roomName: 'test-room-001' })
//   .sort({ timestamp: -1 })
//   .limit(20);

// 2. 查询用户在特定时间段的消息
// db.chat_messages.find({
//   roomName: 'test-room-001',
//   userId: 'user001',
//   timestamp: {
//     $gte: new Date('2024-01-01'),
//     $lte: new Date('2024-01-31')
//   }
// });

// 3. 统计房间消息数量
// db.chat_messages.countDocuments({ roomName: 'test-room-001' });

// 4. 查询房间在线用户
// db.user_presence.find({ roomName: 'test-room-001', status: 'ONLINE' });

// 5. 聚合查询：统计每个房间的消息数量
// db.chat_messages.aggregate([
//   { $group: { _id: '$roomName', messageCount: { $sum: 1 } } },
//   { $sort: { messageCount: -1 } }
// ]);

print('MongoDB 集合和索引创建完成！');
print('数据库: cgdi_meeting_chat');
print('集合: chat_messages, meeting_events, user_presence');
print('索引已创建，可以开始使用。');