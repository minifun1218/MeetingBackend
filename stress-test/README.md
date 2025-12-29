# 🚀 CGDI 会议系统压力测试工具套件

这是一个专为 CGDI 会议系统设计的综合压力测试工具套件，支持 API、WebSocket、混合场景等多种测试模式。

## 📋 功能特性

- **🎯 API 压力测试**: 使用 Artillery 测试 REST API 接口
- **🔌 WebSocket 压力测试**: 测试实时通信功能
- **⚡ JMeter 集成**: 支持 JMeter 测试计划
- **🔄 混合场景测试**: 同时测试多种功能
- **📊 系统监控**: 实时收集系统性能指标
- **📋 综合报告**: 生成 HTML、JSON、Markdown 格式报告
- **🧹 数据管理**: 自动准备和清理测试数据

## 🛠️ 安装和设置

### 1. 环境要求

- Node.js >= 16.0.0
- MongoDB (用于测试数据存储)
- CGDI 会议系统运行中
- 可选: JMeter (用于 JMeter 测试)
- 可选: Artillery (已包含在依赖中)

### 2. 安装依赖

```bash
# 进入压力测试目录
cd stress-test

# 安装 Node.js 依赖
npm install

# 或使用快速设置命令
npm run setup
```

### 3. 配置环境变量

创建 `.env` 文件（可选）：

```bash
# API 配置
API_BASE_URL=http://localhost:8080/api
WS_URL=ws://localhost:8080/ws

# 数据库配置
MONGO_URL=mongodb://localhost:27017
DB_NAME=cgdi_meeting

# 测试配置
DEFAULT_CONCURRENCY=50
DEFAULT_DURATION=300
```

## 🚀 快速开始

### 基本使用

```bash
# 运行完整的压力测试套件
npm test

# 或直接使用 node
node run-stress-test.js
```

### 专项测试

```bash
# 仅测试 API 接口
npm run test:api

# 仅测试 WebSocket
npm run test:websocket

# 仅运行 JMeter 测试
npm run test:jmeter

# 快速测试（低并发，短时间）
npm run test:quick

# 重负载测试（高并发，长时间）
npm run test:heavy
```

### 自定义参数

```bash
# 自定义并发数和持续时间
node run-stress-test.js --concurrency=100 --duration=600

# 指定测试目标
node run-stress-test.js --api-url=http://192.168.1.100:8080/api

# 禁用系统监控
node run-stress-test.js --no-monitoring

# 禁用报告生成
node run-stress-test.js --no-report

# 禁用测试后清理
node run-stress-test.js --no-cleanup
```

## 📊 测试数据管理

### 准备测试数据

```bash
# 生成测试数据
npm run prepare-data

# 或直接使用
node utils/test-data-manager.js prepare
```

### 验证测试数据

```bash
# 验证数据完整性
npm run validate-data
```

### 清理测试数据

```bash
# 清理所有测试数据
npm run cleanup-data
```

## 📈 系统监控

### 独立运行监控

```bash
# 启动系统监控
npm run monitor

# 或
node utils/system-monitor.js
```

### 监控配置

```javascript
const monitor = new SystemMonitor({
    interval: 5000,           // 采集间隔（毫秒）
    outputFile: 'metrics.json', // 输出文件
    enableCsvOutput: true,    // 启用 CSV 输出
    collectProcessInfo: true  // 收集进程信息
});
```

## 🔌 WebSocket 压力测试

### 独立运行 WebSocket 测试

```bash
npm run websocket-test
```

### WebSocket 测试配置

```javascript
const wsTest = new WebSocketStressTest({
    wsUrl: 'ws://localhost:8080/ws',
    concurrency: 100,         // 并发连接数
    duration: 300,           // 测试持续时间（秒）
    messageRate: 10,         // 每秒发送消息数
    messageTypes: ['chat', 'ping', 'typing'] // 消息类型
});
```

## 📋 测试报告

测试完成后，报告将保存在 `reports/` 目录中：

- `comprehensive-report.html` - 可视化 HTML 报告
- `comprehensive-report.json` - 详细 JSON 数据
- `comprehensive-report.md` - Markdown 格式报告
- `artillery-report.html` - Artillery 测试报告
- `jmeter-report/` - JMeter 测试报告目录
- `system-metrics.json` - 系统性能指标
- `websocket-report.json` - WebSocket 测试结果

### 报告内容

- **测试摘要**: 总体测试结果和状态
- **性能指标**: 响应时间、吞吐量、错误率等
- **系统资源**: CPU、内存、网络使用情况
- **优化建议**: 基于测试结果的性能优化建议
- **详细数据**: 各测试套件的详细结果

## ⚙️ 配置文件

### Artillery 配置 (`meeting-api-test.yml`)

```yaml
config:
  target: 'http://localhost:8080'
  phases:
    - duration: 60
      arrivalRate: 10
      name: '预热阶段'
    - duration: 300
      arrivalRate: 50
      name: '正常负载'
scenarios:
  - name: '会议房间测试'
    flow:
      - post:
          url: '/api/meetings/create'
          json:
            roomName: 'test-room-{{ $randomString() }}'
```

### JMeter 测试计划 (`CGDI-Meeting-LoadTest.jmx`)

包含以下测试场景：
- 会议房间管理（创建、查询、加入）
- 聊天消息发送和接收
- 文件上传和下载
- 用户认证和授权

## 🔧 故障排除

### 常见问题

1. **MongoDB 连接失败**
   ```bash
   # 检查 MongoDB 是否运行
   mongosh --eval "db.adminCommand('ismaster')"
   
   # 或检查服务状态
   net start | findstr MongoDB
   ```

2. **CGDI 会议系统未响应**
   ```bash
   # 检查应用是否运行
   netstat -ano | findstr :8080
   
   # 测试 API 连通性
   curl http://localhost:8080/api/health
   ```

3. **JMeter 未找到**
   ```bash
   # 安装 JMeter 并添加到 PATH
   # 或跳过 JMeter 测试
   node run-stress-test.js --api-only
   ```

4. **内存不足**
   ```bash
   # 降低并发数
   node run-stress-test.js --concurrency=20
   
   # 缩短测试时间
   node run-stress-test.js --duration=60
   ```

### 性能调优建议

1. **系统资源**
   - 确保有足够的内存（建议 8GB+）
   - 监控 CPU 使用率，避免超过 80%
   - 检查网络带宽是否充足

2. **测试参数**
   - 从低并发开始，逐步增加
   - 合理设置预热时间
   - 根据系统能力调整测试持续时间

3. **应用优化**
   - 启用数据库连接池
   - 配置适当的 JVM 参数
   - 使用缓存减少数据库查询

## 📚 API 参考

### StressTestRunner

主要的测试执行器类：

```javascript
const runner = new StressTestRunner({
    testSuites: ['api', 'websocket', 'mixed'],
    concurrency: 50,
    duration: 300,
    apiBaseUrl: 'http://localhost:8080/api',
    wsUrl: 'ws://localhost:8080/ws',
    enableMonitoring: true,
    generateReport: true
});

await runner.runFullTestSuite();
```

### TestDataManager

测试数据管理类：

```javascript
const manager = new TestDataManager({
    mongoUrl: 'mongodb://localhost:27017',
    dbName: 'cgdi_meeting',
    apiBaseUrl: 'http://localhost:8080/api'
});

await manager.prepareTestData();
await manager.validateTestData();
await manager.cleanupTestData();
```

### SystemMonitor

系统监控类：

```javascript
const monitor = new SystemMonitor();
monitor.startMonitoring({
    interval: 5000,
    outputFile: 'metrics.json'
});

const metrics = monitor.stopMonitoring();
```

## 🤝 贡献指南

1. Fork 项目
2. 创建功能分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 打开 Pull Request

## 📄 许可证

本项目采用 MIT 许可证 - 查看 [LICENSE](LICENSE) 文件了解详情。

## 📞 支持

如有问题或建议，请：

- 创建 [Issue](https://github.com/cgdi/meeting-stress-test/issues)
- 发送邮件至 support@cgdi.com
- 查看 [Wiki](https://github.com/cgdi/meeting-stress-test/wiki) 文档

---

**CGDI 会议系统压力测试工具套件 v1.0**  
*让性能测试变得简单高效* 🚀