/**
 * Artillery 认证处理器
 * 用于处理测试过程中的认证和数据生成
 */

const crypto = require('crypto');

/**
 * 生成随机字符串
 * @param {number} length - 字符串长度
 * @returns {string} 随机字符串
 */
function generateRandomString(length = 8) {
    return crypto.randomBytes(length).toString('hex').substring(0, length);
}

/**
 * 生成随机整数
 * @param {number} min - 最小值
 * @param {number} max - 最大值
 * @returns {number} 随机整数
 */
function generateRandomInt(min, max) {
    return Math.floor(Math.random() * (max - min + 1)) + min;
}

/**
 * 生成测试用户信息
 * @param {Object} context - Artillery 上下文
 * @param {Object} events - 事件对象
 * @param {Function} done - 回调函数
 */
function generateTestUser(context, events, done) {
    const userId = `test-user-${generateRandomString(6)}`;
    const userName = `测试用户${generateRandomInt(1000, 9999)}`;
    const userEmail = `${userId}@test.com`;
    
    // 设置用户变量
    context.vars.userId = userId;
    context.vars.userName = userName;
    context.vars.userEmail = userEmail;
    context.vars.userRole = Math.random() > 0.8 ? 'moderator' : 'participant';
    
    return done();
}

/**
 * 生成会议房间信息
 * @param {Object} context - Artillery 上下文
 * @param {Object} events - 事件对象
 * @param {Function} done - 回调函数
 */
function generateMeetingRoom(context, events, done) {
    const roomName = `stress-test-${Date.now()}-${generateRandomString(4)}`;
    const description = `压力测试会议房间 - ${new Date().toISOString()}`;
    
    context.vars.roomName = roomName;
    context.vars.roomDescription = description;
    context.vars.maxParticipants = generateRandomInt(10, 100);
    context.vars.recordingEnabled = Math.random() > 0.5;
    
    return done();
}

/**
 * 生成聊天消息内容
 * @param {Object} context - Artillery 上下文
 * @param {Object} events - 事件对象
 * @param {Function} done - 回调函数
 */
function generateChatMessage(context, events, done) {
    const messages = [
        '大家好，这是压力测试消息',
        '会议进行得怎么样？',
        '我可以听到大家的声音吗？',
        '请问有人在线吗？',
        '测试消息 - 请忽略',
        '这是一条长消息，用于测试系统处理较长文本内容的能力，包含一些特殊字符：@#$%^&*()',
        '🎉 测试表情符号支持',
        'English test message for internationalization',
        '数字测试：12345 67890',
        'URL 测试：https://example.com/test'
    ];
    
    const randomMessage = messages[Math.floor(Math.random() * messages.length)];
    const timestamp = new Date().toISOString();
    
    context.vars.chatMessage = `${randomMessage} [${timestamp}]`;
    context.vars.messageType = Math.random() > 0.9 ? 'SYSTEM' : 'TEXT';
    
    return done();
}

/**
 * 生成文件信息
 * @param {Object} context - Artillery 上下文
 * @param {Object} events - 事件对象
 * @param {Function} done - 回调函数
 */
function generateFileInfo(context, events, done) {
    const fileTypes = [
        { ext: 'txt', type: 'text/plain', size: generateRandomInt(1024, 10240) },
        { ext: 'pdf', type: 'application/pdf', size: generateRandomInt(51200, 1048576) },
        { ext: 'jpg', type: 'image/jpeg', size: generateRandomInt(102400, 2097152) },
        { ext: 'png', type: 'image/png', size: generateRandomInt(51200, 1048576) },
        { ext: 'docx', type: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', size: generateRandomInt(20480, 512000) }
    ];
    
    const fileInfo = fileTypes[Math.floor(Math.random() * fileTypes.length)];
    const fileName = `test-file-${generateRandomString(8)}.${fileInfo.ext}`;
    
    context.vars.fileName = fileName;
    context.vars.fileType = fileInfo.type;
    context.vars.fileSize = fileInfo.size;
    
    return done();
}

/**
 * 记录响应时间
 * @param {Object} requestParams - 请求参数
 * @param {Object} response - 响应对象
 * @param {Object} context - Artillery 上下文
 * @param {Object} events - 事件对象
 * @param {Function} done - 回调函数
 */
function logResponseTime(requestParams, response, context, events, done) {
    const responseTime = response.timings ? response.timings.response : 0;
    const statusCode = response.statusCode;
    const url = requestParams.url;
    
    // 记录慢响应（超过 2 秒）
    if (responseTime > 2000) {
        console.log(`慢响应警告: ${url} - ${responseTime}ms - 状态码: ${statusCode}`);
    }
    
    // 记录错误响应
    if (statusCode >= 400) {
        console.log(`错误响应: ${url} - 状态码: ${statusCode} - 响应时间: ${responseTime}ms`);
    }
    
    return done();
}

/**
 * 验证响应数据
 * @param {Object} requestParams - 请求参数
 * @param {Object} response - 响应对象
 * @param {Object} context - Artillery 上下文
 * @param {Object} events - 事件对象
 * @param {Function} done - 回调函数
 */
function validateResponse(requestParams, response, context, events, done) {
    try {
        if (response.body) {
            const body = JSON.parse(response.body);
            
            // 验证响应格式
            if (!body.hasOwnProperty('success') && !body.hasOwnProperty('data') && !body.hasOwnProperty('error')) {
                console.log(`响应格式异常: ${requestParams.url}`);
            }
            
            // 验证错误响应
            if (body.error) {
                console.log(`API 错误: ${requestParams.url} - ${body.error}`);
            }
        }
    } catch (error) {
        console.log(`响应解析失败: ${requestParams.url} - ${error.message}`);
    }
    
    return done();
}

// 导出所有处理器函数
module.exports = {
    generateTestUser,
    generateMeetingRoom,
    generateChatMessage,
    generateFileInfo,
    logResponseTime,
    validateResponse
};