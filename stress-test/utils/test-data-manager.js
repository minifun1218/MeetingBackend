/**
 * 测试数据管理脚本
 * 用于准备和清理 CGDI 会议系统的压力测试数据
 */

const fs = require('fs');
const path = require('path');
const { MongoClient } = require('mongodb');
const axios = require('axios');

/**
 * 测试数据管理类
 */
class TestDataManager {
    constructor(options = {}) {
        this.config = {
            mongoUrl: options.mongoUrl || 'mongodb://localhost:27017',
            dbName: options.dbName || 'cgdi_meeting',
            apiBaseUrl: options.apiBaseUrl || 'http://localhost:8080/api',
            testDataDir: options.testDataDir || path.join(__dirname, '..', 'test-data'),
            ...options
        };
        
        this.mongoClient = null;
        this.db = null;
    }
    
    /**
     * 连接到 MongoDB
     */
    async connectMongo() {
        try {
            this.mongoClient = new MongoClient(this.config.mongoUrl);
            await this.mongoClient.connect();
            this.db = this.mongoClient.db(this.config.dbName);
            console.log('✅ MongoDB 连接成功');
        } catch (error) {
            console.error('❌ MongoDB 连接失败:', error.message);
            throw error;
        }
    }
    
    /**
     * 断开 MongoDB 连接
     */
    async disconnectMongo() {
        if (this.mongoClient) {
            await this.mongoClient.close();
            console.log('🔌 MongoDB 连接已关闭');
        }
    }
    
    /**
     * 准备测试数据
     */
    async prepareTestData() {
        console.log('🔧 开始准备测试数据...');
        
        // 确保测试数据目录存在
        if (!fs.existsSync(this.config.testDataDir)) {
            fs.mkdirSync(this.config.testDataDir, { recursive: true });
        }
        
        await this.connectMongo();
        
        try {
            // 创建测试用户
            await this.createTestUsers();
            
            // 创建测试会议房间
            await this.createTestRooms();
            
            // 创建测试聊天消息
            await this.createTestChatMessages();
            
            // 创建测试文件记录
            await this.createTestFiles();
            
            // 生成测试配置文件
            await this.generateTestConfigs();
            
            console.log('✅ 测试数据准备完成');
            
        } finally {
            await this.disconnectMongo();
        }
    }
    
    /**
     * 创建测试用户
     */
    async createTestUsers() {
        console.log('👥 创建测试用户...');
        
        const users = [];
        for (let i = 1; i <= 100; i++) {
            users.push({
                userId: `test-user-${i.toString().padStart(3, '0')}`,
                userName: `测试用户${i}`,
                email: `test-user-${i}@cgdi-test.com`,
                role: i <= 10 ? 'moderator' : 'participant',
                avatar: `https://api.dicebear.com/7.x/avataaars/svg?seed=test-user-${i}`,
                createdAt: new Date(),
                isActive: true,
                lastLoginAt: new Date(Date.now() - Math.random() * 7 * 24 * 60 * 60 * 1000) // 最近7天内随机登录
            });
        }
        
        // 保存到文件
        const usersFile = path.join(this.config.testDataDir, 'test-users.json');
        fs.writeFileSync(usersFile, JSON.stringify(users, null, 2));
        
        // 如果有数据库连接，也保存到数据库
        if (this.db) {
            try {
                const collection = this.db.collection('users');
                await collection.deleteMany({ userId: { $regex: '^test-user-' } }); // 清理旧的测试用户
                await collection.insertMany(users);
                console.log(`✅ 已创建 ${users.length} 个测试用户`);
            } catch (error) {
                console.warn('⚠️ 无法保存用户到数据库:', error.message);
            }
        }
    }
    
    /**
     * 创建测试会议房间
     */
    async createTestRooms() {
        console.log('🏠 创建测试会议房间...');
        
        const rooms = [];
        const roomTypes = ['会议室', '培训室', '讨论室', '演示室'];
        const departments = ['技术部', '产品部', '市场部', '人事部', '财务部'];
        
        for (let i = 1; i <= 50; i++) {
            const roomType = roomTypes[Math.floor(Math.random() * roomTypes.length)];
            const department = departments[Math.floor(Math.random() * departments.length)];
            
            rooms.push({
                roomName: `test-room-${i.toString().padStart(2, '0')}`,
                displayName: `${department}${roomType}${i}`,
                description: `压力测试专用${roomType} - ${department}`,
                maxParticipants: Math.floor(Math.random() * 90) + 10, // 10-100人
                recordingEnabled: Math.random() > 0.3, // 70% 启用录制
                isPublic: Math.random() > 0.5,
                createdBy: `test-user-${Math.floor(Math.random() * 10) + 1}`,
                createdAt: new Date(Date.now() - Math.random() * 30 * 24 * 60 * 60 * 1000), // 最近30天内创建
                isActive: Math.random() > 0.2, // 80% 活跃
                tags: this.generateRandomTags(),
                settings: {
                    allowChat: true,
                    allowScreenShare: Math.random() > 0.3,
                    allowFileUpload: Math.random() > 0.4,
                    requirePassword: Math.random() > 0.7,
                    password: Math.random() > 0.7 ? `test${i}` : null
                }
            });
        }
        
        // 保存到文件
        const roomsFile = path.join(this.config.testDataDir, 'test-rooms.json');
        fs.writeFileSync(roomsFile, JSON.stringify(rooms, null, 2));
        
        // 保存到数据库
        if (this.db) {
            try {
                const collection = this.db.collection('meeting_rooms');
                await collection.deleteMany({ roomName: { $regex: '^test-room-' } });
                await collection.insertMany(rooms);
                console.log(`✅ 已创建 ${rooms.length} 个测试会议房间`);
            } catch (error) {
                console.warn('⚠️ 无法保存房间到数据库:', error.message);
            }
        }
    }
    
    /**
     * 创建测试聊天消息
     */
    async createTestChatMessages() {
        console.log('💬 创建测试聊天消息...');
        
        const messages = [];
        const messageTemplates = [
            '大家好！',
            '会议开始了吗？',
            '我可以听到大家的声音',
            '请问有人在线吗？',
            '这个功能很不错',
            '我们开始讨论吧',
            '有什么问题可以随时提出',
            '感谢大家的参与',
            '会议记录已经分享',
            '下次会议时间确定了吗？',
            '👍 赞同这个提议',
            '📊 数据分析结果如下',
            '🎉 项目进展顺利',
            '⚠️ 需要注意这个问题',
            '✅ 任务已完成'
        ];
        
        // 为每个房间生成消息
        for (let roomId = 1; roomId <= 50; roomId++) {
            const roomName = `test-room-${roomId.toString().padStart(2, '0')}`;
            const messageCount = Math.floor(Math.random() * 200) + 50; // 每个房间50-250条消息
            
            for (let i = 0; i < messageCount; i++) {
                const userId = `test-user-${Math.floor(Math.random() * 100) + 1}`;
                const template = messageTemplates[Math.floor(Math.random() * messageTemplates.length)];
                
                messages.push({
                    messageId: `msg-${roomName}-${i.toString().padStart(3, '0')}`,
                    roomName: roomName,
                    userId: userId,
                    userName: `测试用户${userId.split('-')[2]}`,
                    content: `${template} [${new Date().toLocaleString()}]`,
                    messageType: Math.random() > 0.9 ? 'SYSTEM' : 'TEXT',
                    timestamp: new Date(Date.now() - Math.random() * 7 * 24 * 60 * 60 * 1000),
                    isEdited: Math.random() > 0.95,
                    editedAt: Math.random() > 0.95 ? new Date() : null,
                    reactions: this.generateRandomReactions()
                });
            }
        }
        
        // 保存到文件
        const messagesFile = path.join(this.config.testDataDir, 'test-chat-messages.json');
        fs.writeFileSync(messagesFile, JSON.stringify(messages, null, 2));
        
        // 保存到数据库
        if (this.db) {
            try {
                const collection = this.db.collection('chat_messages');
                await collection.deleteMany({ roomName: { $regex: '^test-room-' } });
                
                // 分批插入，避免单次插入过多数据
                const batchSize = 1000;
                for (let i = 0; i < messages.length; i += batchSize) {
                    const batch = messages.slice(i, i + batchSize);
                    await collection.insertMany(batch);
                }
                
                console.log(`✅ 已创建 ${messages.length} 条测试聊天消息`);
            } catch (error) {
                console.warn('⚠️ 无法保存消息到数据库:', error.message);
            }
        }
    }
    
    /**
     * 创建测试文件记录
     */
    async createTestFiles() {
        console.log('📁 创建测试文件记录...');
        
        const files = [];
        const fileTypes = [
            { ext: 'pdf', type: 'application/pdf', category: 'document' },
            { ext: 'docx', type: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', category: 'document' },
            { ext: 'xlsx', type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', category: 'spreadsheet' },
            { ext: 'pptx', type: 'application/vnd.openxmlformats-officedocument.presentationml.presentation', category: 'presentation' },
            { ext: 'jpg', type: 'image/jpeg', category: 'image' },
            { ext: 'png', type: 'image/png', category: 'image' },
            { ext: 'mp4', type: 'video/mp4', category: 'video' },
            { ext: 'txt', type: 'text/plain', category: 'text' }
        ];
        
        for (let i = 1; i <= 200; i++) {
            const fileType = fileTypes[Math.floor(Math.random() * fileTypes.length)];
            const roomName = `test-room-${Math.floor(Math.random() * 50) + 1}`;
            const userId = `test-user-${Math.floor(Math.random() * 100) + 1}`;
            
            files.push({
                fileId: `file-${i.toString().padStart(3, '0')}`,
                fileName: `测试文件${i}.${fileType.ext}`,
                originalName: `test-file-${i}.${fileType.ext}`,
                fileType: fileType.type,
                category: fileType.category,
                fileSize: Math.floor(Math.random() * 10485760) + 1024, // 1KB - 10MB
                roomName: roomName,
                uploadedBy: userId,
                uploadedAt: new Date(Date.now() - Math.random() * 30 * 24 * 60 * 60 * 1000),
                downloadCount: Math.floor(Math.random() * 50),
                isPublic: Math.random() > 0.3,
                tags: this.generateRandomTags(),
                checksum: this.generateChecksum(),
                storageUrl: `https://storage.cgdi.com/files/${roomName}/file-${i}.${fileType.ext}`,
                thumbnailUrl: fileType.category === 'image' ? `https://storage.cgdi.com/thumbnails/file-${i}-thumb.jpg` : null
            });
        }
        
        // 保存到文件
        const filesFile = path.join(this.config.testDataDir, 'test-files.json');
        fs.writeFileSync(filesFile, JSON.stringify(files, null, 2));
        
        // 保存到数据库
        if (this.db) {
            try {
                const collection = this.db.collection('files');
                await collection.deleteMany({ fileId: { $regex: '^file-' } });
                await collection.insertMany(files);
                console.log(`✅ 已创建 ${files.length} 个测试文件记录`);
            } catch (error) {
                console.warn('⚠️ 无法保存文件记录到数据库:', error.message);
            }
        }
    }
    
    /**
     * 生成测试配置文件
     */
    async generateTestConfigs() {
        console.log('⚙️ 生成测试配置文件...');
        
        // Artillery 配置
        const artilleryConfig = {
            config: {
                target: this.config.apiBaseUrl.replace('/api', ''),
                phases: [
                    { duration: 60, arrivalRate: 10, name: '预热阶段' },
                    { duration: 300, arrivalRate: 50, name: '正常负载' },
                    { duration: 120, arrivalRate: 100, name: '高负载' }
                ]
            },
            scenarios: [
                {
                    name: '会议房间测试',
                    weight: 40,
                    flow: [
                        {
                            post: {
                                url: '/api/meetings/create',
                                json: {
                                    roomName: 'artillery-test-{{ $randomString() }}',
                                    description: 'Artillery 压力测试房间',
                                    maxParticipants: 50
                                }
                            }
                        }
                    ]
                }
            ]
        };
        
        const artilleryConfigFile = path.join(this.config.testDataDir, 'artillery-config.yml');
        fs.writeFileSync(artilleryConfigFile, JSON.stringify(artilleryConfig, null, 2));
        
        // 测试环境配置
        const envConfig = {
            development: {
                apiBaseUrl: 'http://localhost:8080/api',
                wsUrl: 'ws://localhost:8080/ws',
                mongoUrl: 'mongodb://localhost:27017',
                dbName: 'cgdi_meeting_test'
            },
            staging: {
                apiBaseUrl: 'http://staging.cgdi.com/api',
                wsUrl: 'ws://staging.cgdi.com/ws',
                mongoUrl: 'mongodb://staging-mongo:27017',
                dbName: 'cgdi_meeting_staging'
            },
            production: {
                apiBaseUrl: 'https://api.cgdi.com/api',
                wsUrl: 'wss://api.cgdi.com/ws',
                mongoUrl: 'mongodb://prod-mongo:27017',
                dbName: 'cgdi_meeting'
            }
        };
        
        const envConfigFile = path.join(this.config.testDataDir, 'test-environments.json');
        fs.writeFileSync(envConfigFile, JSON.stringify(envConfig, null, 2));
        
        console.log('✅ 测试配置文件生成完成');
    }
    
    /**
     * 清理测试数据
     */
    async cleanupTestData() {
        console.log('🧹 开始清理测试数据...');
        
        await this.connectMongo();
        
        try {
            // 清理数据库中的测试数据
            if (this.db) {
                const collections = [
                    { name: 'users', filter: { userId: { $regex: '^test-user-' } } },
                    { name: 'meeting_rooms', filter: { roomName: { $regex: '^test-room-' } } },
                    { name: 'chat_messages', filter: { roomName: { $regex: '^test-room-' } } },
                    { name: 'files', filter: { fileId: { $regex: '^file-' } } },
                    { name: 'recordings', filter: { roomName: { $regex: '^test-room-' } } }
                ];
                
                for (const { name, filter } of collections) {
                    try {
                        const collection = this.db.collection(name);
                        const result = await collection.deleteMany(filter);
                        console.log(`✅ 已清理 ${name} 集合中的 ${result.deletedCount} 条测试数据`);
                    } catch (error) {
                        console.warn(`⚠️ 清理 ${name} 集合失败:`, error.message);
                    }
                }
            }
            
            // 清理测试数据文件
            if (fs.existsSync(this.config.testDataDir)) {
                const files = fs.readdirSync(this.config.testDataDir);
                for (const file of files) {
                    const filePath = path.join(this.config.testDataDir, file);
                    fs.unlinkSync(filePath);
                }
                console.log(`✅ 已清理测试数据目录: ${this.config.testDataDir}`);
            }
            
            console.log('✅ 测试数据清理完成');
            
        } finally {
            await this.disconnectMongo();
        }
    }
    
    /**
     * 验证测试数据
     */
    async validateTestData() {
        console.log('🔍 验证测试数据...');
        
        await this.connectMongo();
        
        try {
            const validation = {
                users: 0,
                rooms: 0,
                messages: 0,
                files: 0,
                errors: []
            };
            
            if (this.db) {
                // 验证用户数据
                try {
                    validation.users = await this.db.collection('users').countDocuments({ userId: { $regex: '^test-user-' } });
                } catch (error) {
                    validation.errors.push(`用户数据验证失败: ${error.message}`);
                }
                
                // 验证房间数据
                try {
                    validation.rooms = await this.db.collection('meeting_rooms').countDocuments({ roomName: { $regex: '^test-room-' } });
                } catch (error) {
                    validation.errors.push(`房间数据验证失败: ${error.message}`);
                }
                
                // 验证消息数据
                try {
                    validation.messages = await this.db.collection('chat_messages').countDocuments({ roomName: { $regex: '^test-room-' } });
                } catch (error) {
                    validation.errors.push(`消息数据验证失败: ${error.message}`);
                }
                
                // 验证文件数据
                try {
                    validation.files = await this.db.collection('files').countDocuments({ fileId: { $regex: '^file-' } });
                } catch (error) {
                    validation.errors.push(`文件数据验证失败: ${error.message}`);
                }
            }
            
            console.log('📊 测试数据验证结果:');
            console.log(`用户: ${validation.users}`);
            console.log(`房间: ${validation.rooms}`);
            console.log(`消息: ${validation.messages}`);
            console.log(`文件: ${validation.files}`);
            
            if (validation.errors.length > 0) {
                console.log('❌ 验证错误:');
                validation.errors.forEach(error => console.log(`  - ${error}`));
            } else {
                console.log('✅ 所有测试数据验证通过');
            }
            
            return validation;
            
        } finally {
            await this.disconnectMongo();
        }
    }
    
    /**
     * 生成随机标签
     */
    generateRandomTags() {
        const allTags = ['重要', '紧急', '会议', '培训', '讨论', '演示', '项目', '技术', '产品', '市场'];
        const tagCount = Math.floor(Math.random() * 3) + 1;
        const selectedTags = [];
        
        for (let i = 0; i < tagCount; i++) {
            const tag = allTags[Math.floor(Math.random() * allTags.length)];
            if (!selectedTags.includes(tag)) {
                selectedTags.push(tag);
            }
        }
        
        return selectedTags;
    }
    
    /**
     * 生成随机反应
     */
    generateRandomReactions() {
        const reactions = ['👍', '👎', '❤️', '😂', '😮', '😢', '😡'];
        const result = {};
        
        // 随机选择0-3个反应
        const reactionCount = Math.floor(Math.random() * 4);
        for (let i = 0; i < reactionCount; i++) {
            const reaction = reactions[Math.floor(Math.random() * reactions.length)];
            result[reaction] = Math.floor(Math.random() * 10) + 1;
        }
        
        return result;
    }
    
    /**
     * 生成文件校验和
     */
    generateChecksum() {
        return Math.random().toString(36).substring(2, 15) + Math.random().toString(36).substring(2, 15);
    }
}

// 如果直接运行此脚本
if (require.main === module) {
    const command = process.argv[2];
    const config = {
        mongoUrl: process.env.MONGO_URL || 'mongodb://localhost:27017',
        dbName: process.env.DB_NAME || 'cgdi_meeting',
        apiBaseUrl: process.env.API_BASE_URL || 'http://localhost:8080/api'
    };
    
    const manager = new TestDataManager(config);
    
    async function runCommand() {
        try {
            switch (command) {
                case 'prepare':
                    await manager.prepareTestData();
                    break;
                case 'cleanup':
                    await manager.cleanupTestData();
                    break;
                case 'validate':
                    await manager.validateTestData();
                    break;
                default:
                    console.log('使用方法:');
                    console.log('  node test-data-manager.js prepare  - 准备测试数据');
                    console.log('  node test-data-manager.js cleanup  - 清理测试数据');
                    console.log('  node test-data-manager.js validate - 验证测试数据');
                    process.exit(1);
            }
        } catch (error) {
            console.error('❌ 操作失败:', error.message);
            process.exit(1);
        }
    }
    
    runCommand();
}

module.exports = TestDataManager;