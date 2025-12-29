/**
 * WebSocket 压力测试脚本
 * 用于测试 CGDI 会议系统的实时通信功能
 */

const WebSocket = require('ws');
const EventEmitter = require('events');
const fs = require('fs');
const path = require('path');

/**
 * WebSocket 压力测试类
 */
class WebSocketStressTest extends EventEmitter {
    constructor(options = {}) {
        super();
        
        // 测试配置
        this.config = {
            wsUrl: options.wsUrl || 'ws://localhost:8080/ws',
            concurrentConnections: options.concurrentConnections || 100,
            testDuration: options.testDuration || 300000, // 5分钟
            messageInterval: options.messageInterval || 1000, // 1秒
            reconnectInterval: options.reconnectInterval || 5000, // 5秒
            maxReconnectAttempts: options.maxReconnectAttempts || 3,
            ...options
        };
        
        // 测试状态
        this.connections = new Map();
        this.stats = {
            totalConnections: 0,
            activeConnections: 0,
            messagesSent: 0,
            messagesReceived: 0,
            errors: 0,
            reconnects: 0,
            startTime: null,
            endTime: null,
            responseTimeSum: 0,
            responseTimeCount: 0,
            minResponseTime: Infinity,
            maxResponseTime: 0
        };
        
        this.isRunning = false;
        this.testTimer = null;
    }
    
    /**
     * 开始压力测试
     */
    async start() {
        console.log('🚀 开始 WebSocket 压力测试...');
        console.log(`配置: ${this.config.concurrentConnections} 个并发连接, 持续 ${this.config.testDuration/1000} 秒`);
        
        this.isRunning = true;
        this.stats.startTime = Date.now();
        
        // 创建并发连接
        for (let i = 0; i < this.config.concurrentConnections; i++) {
            setTimeout(() => {
                if (this.isRunning) {
                    this.createConnection(i);
                }
            }, i * 50); // 每50ms创建一个连接，避免瞬间大量连接
        }
        
        // 设置测试结束定时器
        this.testTimer = setTimeout(() => {
            this.stop();
        }, this.config.testDuration);
        
        // 定期输出统计信息
        this.statsInterval = setInterval(() => {
            this.printStats();
        }, 10000); // 每10秒输出一次
    }
    
    /**
     * 创建 WebSocket 连接
     * @param {number} connectionId - 连接ID
     */
    createConnection(connectionId) {
        const connectionInfo = {
            id: connectionId,
            ws: null,
            userId: `stress-test-user-${connectionId}`,
            roomName: `stress-test-room-${connectionId % 10}`, // 10个房间轮换
            messageCount: 0,
            reconnectAttempts: 0,
            lastPingTime: null,
            isConnected: false
        };
        
        try {
            const ws = new WebSocket(this.config.wsUrl);
            connectionInfo.ws = ws;
            
            // 连接成功
            ws.on('open', () => {
                this.handleConnectionOpen(connectionInfo);
            });
            
            // 接收消息
            ws.on('message', (data) => {
                this.handleMessage(connectionInfo, data);
            });
            
            // 连接错误
            ws.on('error', (error) => {
                this.handleError(connectionInfo, error);
            });
            
            // 连接关闭
            ws.on('close', (code, reason) => {
                this.handleConnectionClose(connectionInfo, code, reason);
            });
            
            this.connections.set(connectionId, connectionInfo);
            this.stats.totalConnections++;
            
        } catch (error) {
            console.error(`创建连接 ${connectionId} 失败:`, error.message);
            this.stats.errors++;
        }
    }
    
    /**
     * 处理连接打开事件
     * @param {Object} connectionInfo - 连接信息
     */
    handleConnectionOpen(connectionInfo) {
        connectionInfo.isConnected = true;
        this.stats.activeConnections++;
        
        console.log(`✅ 连接 ${connectionInfo.id} 已建立`);
        
        // 发送加入房间消息
        this.sendMessage(connectionInfo, {
            type: 'JOIN_ROOM',
            data: {
                roomName: connectionInfo.roomName,
                userId: connectionInfo.userId,
                userName: `压力测试用户${connectionInfo.id}`
            }
        });
        
        // 开始定期发送消息
        this.startMessageLoop(connectionInfo);
    }
    
    /**
     * 处理接收到的消息
     * @param {Object} connectionInfo - 连接信息
     * @param {Buffer} data - 消息数据
     */
    handleMessage(connectionInfo, data) {
        try {
            const message = JSON.parse(data.toString());
            this.stats.messagesReceived++;
            
            // 计算响应时间（如果是 pong 消息）
            if (message.type === 'PONG' && connectionInfo.lastPingTime) {
                const responseTime = Date.now() - connectionInfo.lastPingTime;
                this.updateResponseTimeStats(responseTime);
                connectionInfo.lastPingTime = null;
            }
            
            // 处理不同类型的消息
            switch (message.type) {
                case 'ROOM_JOINED':
                    console.log(`🏠 用户 ${connectionInfo.userId} 已加入房间 ${connectionInfo.roomName}`);
                    break;
                case 'CHAT_MESSAGE':
                    // 收到聊天消息，可以进行相应处理
                    break;
                case 'USER_JOINED':
                case 'USER_LEFT':
                    // 用户进出房间事件
                    break;
                case 'ERROR':
                    console.error(`❌ 连接 ${connectionInfo.id} 收到错误:`, message.data);
                    this.stats.errors++;
                    break;
            }
            
        } catch (error) {
            console.error(`解析消息失败 (连接 ${connectionInfo.id}):`, error.message);
            this.stats.errors++;
        }
    }
    
    /**
     * 处理连接错误
     * @param {Object} connectionInfo - 连接信息
     * @param {Error} error - 错误对象
     */
    handleError(connectionInfo, error) {
        console.error(`❌ 连接 ${connectionInfo.id} 发生错误:`, error.message);
        this.stats.errors++;
        connectionInfo.isConnected = false;
    }
    
    /**
     * 处理连接关闭事件
     * @param {Object} connectionInfo - 连接信息
     * @param {number} code - 关闭代码
     * @param {string} reason - 关闭原因
     */
    handleConnectionClose(connectionInfo, code, reason) {
        console.log(`🔌 连接 ${connectionInfo.id} 已关闭 (代码: ${code}, 原因: ${reason})`);
        
        if (connectionInfo.isConnected) {
            this.stats.activeConnections--;
            connectionInfo.isConnected = false;
        }
        
        // 清理消息循环定时器
        if (connectionInfo.messageTimer) {
            clearInterval(connectionInfo.messageTimer);
        }
        
        // 尝试重连（如果测试仍在进行且未超过重连次数）
        if (this.isRunning && connectionInfo.reconnectAttempts < this.config.maxReconnectAttempts) {
            setTimeout(() => {
                this.reconnect(connectionInfo);
            }, this.config.reconnectInterval);
        }
    }
    
    /**
     * 重新连接
     * @param {Object} connectionInfo - 连接信息
     */
    reconnect(connectionInfo) {
        if (!this.isRunning) return;
        
        connectionInfo.reconnectAttempts++;
        this.stats.reconnects++;
        
        console.log(`🔄 尝试重连 ${connectionInfo.id} (第 ${connectionInfo.reconnectAttempts} 次)`);
        
        try {
            const ws = new WebSocket(this.config.wsUrl);
            connectionInfo.ws = ws;
            
            ws.on('open', () => this.handleConnectionOpen(connectionInfo));
            ws.on('message', (data) => this.handleMessage(connectionInfo, data));
            ws.on('error', (error) => this.handleError(connectionInfo, error));
            ws.on('close', (code, reason) => this.handleConnectionClose(connectionInfo, code, reason));
            
        } catch (error) {
            console.error(`重连 ${connectionInfo.id} 失败:`, error.message);
            this.stats.errors++;
        }
    }
    
    /**
     * 开始消息循环
     * @param {Object} connectionInfo - 连接信息
     */
    startMessageLoop(connectionInfo) {
        connectionInfo.messageTimer = setInterval(() => {
            if (connectionInfo.isConnected && this.isRunning) {
                // 随机发送不同类型的消息
                const messageType = Math.random();
                
                if (messageType < 0.7) {
                    // 70% 概率发送聊天消息
                    this.sendChatMessage(connectionInfo);
                } else if (messageType < 0.9) {
                    // 20% 概率发送 ping 消息
                    this.sendPing(connectionInfo);
                } else {
                    // 10% 概率发送其他消息
                    this.sendRandomMessage(connectionInfo);
                }
            }
        }, this.config.messageInterval + Math.random() * 1000); // 添加随机延迟
    }
    
    /**
     * 发送聊天消息
     * @param {Object} connectionInfo - 连接信息
     */
    sendChatMessage(connectionInfo) {
        const messages = [
            '这是一条压力测试消息',
            '大家好！',
            '会议进行得怎么样？',
            '我可以听到大家的声音',
            '测试消息 - 请忽略',
            '🎉 WebSocket 压力测试中...',
            '系统运行正常',
            '连接状态良好'
        ];
        
        const randomMessage = messages[Math.floor(Math.random() * messages.length)];
        
        this.sendMessage(connectionInfo, {
            type: 'CHAT_MESSAGE',
            data: {
                roomName: connectionInfo.roomName,
                userId: connectionInfo.userId,
                userName: `压力测试用户${connectionInfo.id}`,
                content: `${randomMessage} [${new Date().toISOString()}]`,
                messageType: 'TEXT'
            }
        });
    }
    
    /**
     * 发送 ping 消息
     * @param {Object} connectionInfo - 连接信息
     */
    sendPing(connectionInfo) {
        connectionInfo.lastPingTime = Date.now();
        
        this.sendMessage(connectionInfo, {
            type: 'PING',
            data: {
                timestamp: connectionInfo.lastPingTime
            }
        });
    }
    
    /**
     * 发送随机消息
     * @param {Object} connectionInfo - 连接信息
     */
    sendRandomMessage(connectionInfo) {
        const messageTypes = [
            {
                type: 'USER_STATUS',
                data: {
                    userId: connectionInfo.userId,
                    status: Math.random() > 0.5 ? 'ACTIVE' : 'AWAY'
                }
            },
            {
                type: 'TYPING_INDICATOR',
                data: {
                    roomName: connectionInfo.roomName,
                    userId: connectionInfo.userId,
                    isTyping: Math.random() > 0.5
                }
            }
        ];
        
        const randomMessage = messageTypes[Math.floor(Math.random() * messageTypes.length)];
        this.sendMessage(connectionInfo, randomMessage);
    }
    
    /**
     * 发送消息
     * @param {Object} connectionInfo - 连接信息
     * @param {Object} message - 消息对象
     */
    sendMessage(connectionInfo, message) {
        if (!connectionInfo.isConnected || !connectionInfo.ws || connectionInfo.ws.readyState !== WebSocket.OPEN) {
            return;
        }
        
        try {
            connectionInfo.ws.send(JSON.stringify(message));
            connectionInfo.messageCount++;
            this.stats.messagesSent++;
        } catch (error) {
            console.error(`发送消息失败 (连接 ${connectionInfo.id}):`, error.message);
            this.stats.errors++;
        }
    }
    
    /**
     * 更新响应时间统计
     * @param {number} responseTime - 响应时间（毫秒）
     */
    updateResponseTimeStats(responseTime) {
        this.stats.responseTimeSum += responseTime;
        this.stats.responseTimeCount++;
        this.stats.minResponseTime = Math.min(this.stats.minResponseTime, responseTime);
        this.stats.maxResponseTime = Math.max(this.stats.maxResponseTime, responseTime);
    }
    
    /**
     * 打印统计信息
     */
    printStats() {
        const runtime = Date.now() - this.stats.startTime;
        const avgResponseTime = this.stats.responseTimeCount > 0 
            ? (this.stats.responseTimeSum / this.stats.responseTimeCount).toFixed(2)
            : 0;
        
        console.log('\n📊 WebSocket 压力测试统计:');
        console.log(`运行时间: ${Math.floor(runtime / 1000)} 秒`);
        console.log(`总连接数: ${this.stats.totalConnections}`);
        console.log(`活跃连接: ${this.stats.activeConnections}`);
        console.log(`发送消息: ${this.stats.messagesSent}`);
        console.log(`接收消息: ${this.stats.messagesReceived}`);
        console.log(`错误次数: ${this.stats.errors}`);
        console.log(`重连次数: ${this.stats.reconnects}`);
        console.log(`平均响应时间: ${avgResponseTime} ms`);
        console.log(`最小响应时间: ${this.stats.minResponseTime === Infinity ? 0 : this.stats.minResponseTime} ms`);
        console.log(`最大响应时间: ${this.stats.maxResponseTime} ms`);
        console.log(`消息发送速率: ${(this.stats.messagesSent / (runtime / 1000)).toFixed(2)} msg/s`);
        console.log('---');
    }
    
    /**
     * 停止压力测试
     */
    stop() {
        console.log('\n🛑 停止 WebSocket 压力测试...');
        
        this.isRunning = false;
        this.stats.endTime = Date.now();
        
        // 清理定时器
        if (this.testTimer) {
            clearTimeout(this.testTimer);
        }
        if (this.statsInterval) {
            clearInterval(this.statsInterval);
        }
        
        // 关闭所有连接
        for (const [id, connectionInfo] of this.connections) {
            if (connectionInfo.messageTimer) {
                clearInterval(connectionInfo.messageTimer);
            }
            if (connectionInfo.ws && connectionInfo.ws.readyState === WebSocket.OPEN) {
                connectionInfo.ws.close();
            }
        }
        
        // 等待连接关闭后生成报告
        setTimeout(() => {
            this.generateReport();
        }, 2000);
    }
    
    /**
     * 生成测试报告
     */
    generateReport() {
        const totalTime = this.stats.endTime - this.stats.startTime;
        const avgResponseTime = this.stats.responseTimeCount > 0 
            ? (this.stats.responseTimeSum / this.stats.responseTimeCount).toFixed(2)
            : 0;
        
        const report = {
            testConfig: this.config,
            testResults: {
                totalDuration: totalTime,
                totalConnections: this.stats.totalConnections,
                maxActiveConnections: this.stats.activeConnections,
                messagesSent: this.stats.messagesSent,
                messagesReceived: this.stats.messagesReceived,
                errors: this.stats.errors,
                reconnects: this.stats.reconnects,
                avgResponseTime: parseFloat(avgResponseTime),
                minResponseTime: this.stats.minResponseTime === Infinity ? 0 : this.stats.minResponseTime,
                maxResponseTime: this.stats.maxResponseTime,
                messageSendRate: (this.stats.messagesSent / (totalTime / 1000)).toFixed(2),
                messageReceiveRate: (this.stats.messagesReceived / (totalTime / 1000)).toFixed(2),
                errorRate: ((this.stats.errors / this.stats.messagesSent) * 100).toFixed(2)
            },
            timestamp: new Date().toISOString()
        };
        
        // 保存报告到文件
        const reportPath = path.join(__dirname, '..', 'results', `websocket-test-report-${Date.now()}.json`);
        
        // 确保目录存在
        const reportDir = path.dirname(reportPath);
        if (!fs.existsSync(reportDir)) {
            fs.mkdirSync(reportDir, { recursive: true });
        }
        
        fs.writeFileSync(reportPath, JSON.stringify(report, null, 2));
        
        console.log('\n📋 WebSocket 压力测试完成!');
        console.log('='.repeat(50));
        console.log(`测试时长: ${Math.floor(totalTime / 1000)} 秒`);
        console.log(`总连接数: ${report.testResults.totalConnections}`);
        console.log(`发送消息: ${report.testResults.messagesSent}`);
        console.log(`接收消息: ${report.testResults.messagesReceived}`);
        console.log(`错误次数: ${report.testResults.errors}`);
        console.log(`错误率: ${report.testResults.errorRate}%`);
        console.log(`平均响应时间: ${report.testResults.avgResponseTime} ms`);
        console.log(`消息发送速率: ${report.testResults.messageSendRate} msg/s`);
        console.log(`报告已保存到: ${reportPath}`);
        console.log('='.repeat(50));
        
        this.emit('testComplete', report);
    }
}

// 如果直接运行此脚本
if (require.main === module) {
    const config = {
        wsUrl: process.env.WS_URL || 'ws://localhost:8080/ws',
        concurrentConnections: parseInt(process.env.CONCURRENT_CONNECTIONS) || 50,
        testDuration: parseInt(process.env.TEST_DURATION) || 180000, // 3分钟
        messageInterval: parseInt(process.env.MESSAGE_INTERVAL) || 2000 // 2秒
    };
    
    const test = new WebSocketStressTest(config);
    
    // 处理进程退出
    process.on('SIGINT', () => {
        console.log('\n收到退出信号，正在停止测试...');
        test.stop();
    });
    
    process.on('SIGTERM', () => {
        console.log('\n收到终止信号，正在停止测试...');
        test.stop();
    });
    
    // 开始测试
    test.start().catch(error => {
        console.error('测试启动失败:', error);
        process.exit(1);
    });
}

module.exports = WebSocketStressTest;