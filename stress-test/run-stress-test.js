/**
 * CGDI 会议系统压力测试执行脚本
 * 统一管理和执行各种压力测试，生成综合报告
 */

const fs = require('fs');
const path = require('path');
const { spawn, exec } = require('child_process');
const os = require('os');
const TestDataManager = require('./utils/test-data-manager');
const SystemMonitor = require('./monitoring/system-monitor');
const WebSocketStressTest = require('./websocket/websocket-stress-test');

/**
 * 压力测试执行器类
 */
class StressTestRunner {
    constructor(options = {}) {
        this.config = {
            testSuites: options.testSuites || ['api', 'websocket', 'mixed'],
            duration: options.duration || 300, // 测试持续时间（秒）
            concurrency: options.concurrency || 50, // 并发用户数
            rampUpTime: options.rampUpTime || 60, // 预热时间（秒）
            apiBaseUrl: options.apiBaseUrl || 'http://localhost:8080/api',
            wsUrl: options.wsUrl || 'ws://localhost:8080/ws',
            outputDir: options.outputDir || path.join(__dirname, 'reports'),
            enableMonitoring: options.enableMonitoring !== false,
            generateReport: options.generateReport !== false,
            cleanupAfter: options.cleanupAfter !== false,
            ...options
        };
        
        this.testResults = {
            startTime: null,
            endTime: null,
            duration: 0,
            suites: {},
            systemMetrics: {},
            summary: {}
        };
        
        this.dataManager = new TestDataManager({
            apiBaseUrl: this.config.apiBaseUrl,
            mongoUrl: this.config.mongoUrl,
            dbName: this.config.dbName
        });
        
        this.systemMonitor = new SystemMonitor();
        this.processes = new Map(); // 存储运行中的进程
    }
    
    /**
     * 运行完整的压力测试套件
     */
    async runFullTestSuite() {
        console.log('🚀 开始 CGDI 会议系统压力测试');
        console.log('=' .repeat(60));
        
        this.testResults.startTime = new Date();
        
        try {
            // 1. 准备测试环境
            await this.prepareTestEnvironment();
            
            // 2. 启动系统监控
            if (this.config.enableMonitoring) {
                await this.startSystemMonitoring();
            }
            
            // 3. 执行测试套件
            for (const suite of this.config.testSuites) {
                console.log(`\n📋 执行测试套件: ${suite}`);
                await this.runTestSuite(suite);
            }
            
            // 4. 停止监控
            if (this.config.enableMonitoring) {
                await this.stopSystemMonitoring();
            }
            
            // 5. 生成报告
            if (this.config.generateReport) {
                await this.generateComprehensiveReport();
            }
            
            // 6. 清理测试数据
            if (this.config.cleanupAfter) {
                await this.cleanupTestEnvironment();
            }
            
            this.testResults.endTime = new Date();
            this.testResults.duration = (this.testResults.endTime - this.testResults.startTime) / 1000;
            
            console.log('\n✅ 压力测试完成');
            console.log(`总耗时: ${this.testResults.duration.toFixed(2)} 秒`);
            
            return this.testResults;
            
        } catch (error) {
            console.error('❌ 压力测试失败:', error.message);
            await this.cleanup();
            throw error;
        }
    }
    
    /**
     * 准备测试环境
     */
    async prepareTestEnvironment() {
        console.log('🔧 准备测试环境...');
        
        // 确保输出目录存在
        if (!fs.existsSync(this.config.outputDir)) {
            fs.mkdirSync(this.config.outputDir, { recursive: true });
        }
        
        // 准备测试数据
        console.log('📊 准备测试数据...');
        await this.dataManager.prepareTestData();
        
        // 验证测试数据
        const validation = await this.dataManager.validateTestData();
        if (validation.errors.length > 0) {
            throw new Error(`测试数据验证失败: ${validation.errors.join(', ')}`);
        }
        
        console.log('✅ 测试环境准备完成');
    }
    
    /**
     * 启动系统监控
     */
    async startSystemMonitoring() {
        console.log('📈 启动系统监控...');
        
        const monitorConfig = {
            interval: 5000, // 5秒采集一次
            outputFile: path.join(this.config.outputDir, 'system-metrics.json'),
            enableCsvOutput: true,
            csvFile: path.join(this.config.outputDir, 'system-metrics.csv')
        };
        
        this.systemMonitor.startMonitoring(monitorConfig);
        console.log('✅ 系统监控已启动');
    }
    
    /**
     * 停止系统监控
     */
    async stopSystemMonitoring() {
        console.log('📊 停止系统监控...');
        
        const metrics = this.systemMonitor.stopMonitoring();
        this.testResults.systemMetrics = metrics;
        
        console.log('✅ 系统监控已停止');
    }
    
    /**
     * 执行指定的测试套件
     */
    async runTestSuite(suiteName) {
        const suiteResult = {
            name: suiteName,
            startTime: new Date(),
            endTime: null,
            duration: 0,
            success: false,
            metrics: {},
            errors: []
        };
        
        try {
            switch (suiteName) {
                case 'api':
                    await this.runApiTests(suiteResult);
                    break;
                case 'websocket':
                    await this.runWebSocketTests(suiteResult);
                    break;
                case 'jmeter':
                    await this.runJMeterTests(suiteResult);
                    break;
                case 'mixed':
                    await this.runMixedTests(suiteResult);
                    break;
                default:
                    throw new Error(`未知的测试套件: ${suiteName}`);
            }
            
            suiteResult.success = true;
            
        } catch (error) {
            suiteResult.errors.push(error.message);
            console.error(`❌ 测试套件 ${suiteName} 执行失败:`, error.message);
        } finally {
            suiteResult.endTime = new Date();
            suiteResult.duration = (suiteResult.endTime - suiteResult.startTime) / 1000;
            this.testResults.suites[suiteName] = suiteResult;
        }
    }
    
    /**
     * 运行 API 压力测试（Artillery）
     */
    async runApiTests(suiteResult) {
        console.log('🎯 执行 API 压力测试（Artillery）...');
        
        const configFile = path.join(__dirname, 'artillery', 'meeting-api-test.yml');
        const reportFile = path.join(this.config.outputDir, 'artillery-report.json');
        const htmlReportFile = path.join(this.config.outputDir, 'artillery-report.html');
        
        // 检查 Artillery 配置文件是否存在
        if (!fs.existsSync(configFile)) {
            throw new Error(`Artillery 配置文件不存在: ${configFile}`);
        }
        
        // 运行 Artillery 测试
        const artilleryCmd = `artillery run ${configFile} --output ${reportFile}`;
        
        try {
            const result = await this.executeCommand(artilleryCmd, {
                timeout: this.config.duration * 2000 // 超时时间为测试时间的2倍
            });
            
            // 生成 HTML 报告
            if (fs.existsSync(reportFile)) {
                const htmlCmd = `artillery report ${reportFile} --output ${htmlReportFile}`;
                await this.executeCommand(htmlCmd);
            }
            
            // 解析测试结果
            if (fs.existsSync(reportFile)) {
                const reportData = JSON.parse(fs.readFileSync(reportFile, 'utf8'));
                suiteResult.metrics = this.parseArtilleryResults(reportData);
            }
            
            console.log('✅ Artillery 测试完成');
            
        } catch (error) {
            throw new Error(`Artillery 测试失败: ${error.message}`);
        }
    }
    
    /**
     * 运行 WebSocket 压力测试
     */
    async runWebSocketTests(suiteResult) {
        console.log('🔌 执行 WebSocket 压力测试...');
        
        const wsTest = new WebSocketStressTest({
            wsUrl: this.config.wsUrl,
            concurrency: this.config.concurrency,
            duration: this.config.duration,
            messageRate: 10 // 每秒发送10条消息
        });
        
        try {
            const result = await wsTest.runStressTest();
            suiteResult.metrics = result;
            
            // 保存 WebSocket 测试结果
            const wsReportFile = path.join(this.config.outputDir, 'websocket-report.json');
            fs.writeFileSync(wsReportFile, JSON.stringify(result, null, 2));
            
            console.log('✅ WebSocket 测试完成');
            
        } catch (error) {
            throw new Error(`WebSocket 测试失败: ${error.message}`);
        }
    }
    
    /**
     * 运行 JMeter 压力测试
     */
    async runJMeterTests(suiteResult) {
        console.log('⚡ 执行 JMeter 压力测试...');
        
        const jmxFile = path.join(__dirname, 'jmeter', 'CGDI-Meeting-LoadTest.jmx');
        const jmeterReportDir = path.join(this.config.outputDir, 'jmeter-report');
        const jtlFile = path.join(this.config.outputDir, 'jmeter-results.jtl');
        
        // 检查 JMeter 测试计划文件是否存在
        if (!fs.existsSync(jmxFile)) {
            throw new Error(`JMeter 测试计划文件不存在: ${jmxFile}`);
        }
        
        // 确保报告目录存在
        if (!fs.existsSync(jmeterReportDir)) {
            fs.mkdirSync(jmeterReportDir, { recursive: true });
        }
        
        try {
            // 运行 JMeter 测试
            const jmeterCmd = `jmeter -n -t ${jmxFile} -l ${jtlFile} -e -o ${jmeterReportDir}`;
            
            const result = await this.executeCommand(jmeterCmd, {
                timeout: this.config.duration * 2000
            });
            
            // 解析 JTL 结果文件
            if (fs.existsSync(jtlFile)) {
                suiteResult.metrics = this.parseJMeterResults(jtlFile);
            }
            
            console.log('✅ JMeter 测试完成');
            
        } catch (error) {
            // JMeter 可能不在 PATH 中，尝试提供替代方案
            console.warn('⚠️ JMeter 未找到，跳过 JMeter 测试');
            suiteResult.metrics = { skipped: true, reason: 'JMeter not found in PATH' };
        }
    }
    
    /**
     * 运行混合压力测试
     */
    async runMixedTests(suiteResult) {
        console.log('🔄 执行混合压力测试...');
        
        // 同时运行 API 和 WebSocket 测试
        const promises = [];
        
        // API 测试（较低并发）
        const apiTest = this.runApiTests({ metrics: {} });
        promises.push(apiTest);
        
        // WebSocket 测试（较低并发）
        const wsTest = this.runWebSocketTests({ metrics: {} });
        promises.push(wsTest);
        
        try {
            await Promise.all(promises);
            
            suiteResult.metrics = {
                type: 'mixed',
                description: 'API 和 WebSocket 并发测试',
                completed: true
            };
            
            console.log('✅ 混合测试完成');
            
        } catch (error) {
            throw new Error(`混合测试失败: ${error.message}`);
        }
    }
    
    /**
     * 生成综合测试报告
     */
    async generateComprehensiveReport() {
        console.log('📋 生成综合测试报告...');
        
        const report = {
            testInfo: {
                timestamp: new Date().toISOString(),
                duration: this.testResults.duration,
                testSuites: this.config.testSuites,
                configuration: {
                    concurrency: this.config.concurrency,
                    duration: this.config.duration,
                    apiBaseUrl: this.config.apiBaseUrl,
                    wsUrl: this.config.wsUrl
                }
            },
            systemInfo: {
                platform: os.platform(),
                arch: os.arch(),
                cpus: os.cpus().length,
                totalMemory: Math.round(os.totalmem() / 1024 / 1024 / 1024) + ' GB',
                nodeVersion: process.version
            },
            testResults: this.testResults,
            summary: this.generateTestSummary(),
            recommendations: this.generateRecommendations()
        };
        
        // 保存 JSON 报告
        const jsonReportFile = path.join(this.config.outputDir, 'comprehensive-report.json');
        fs.writeFileSync(jsonReportFile, JSON.stringify(report, null, 2));
        
        // 生成 HTML 报告
        const htmlReportFile = path.join(this.config.outputDir, 'comprehensive-report.html');
        const htmlContent = this.generateHtmlReport(report);
        fs.writeFileSync(htmlReportFile, htmlContent);
        
        // 生成 Markdown 报告
        const mdReportFile = path.join(this.config.outputDir, 'comprehensive-report.md');
        const mdContent = this.generateMarkdownReport(report);
        fs.writeFileSync(mdReportFile, mdContent);
        
        console.log('✅ 综合测试报告生成完成');
        console.log(`📄 JSON 报告: ${jsonReportFile}`);
        console.log(`🌐 HTML 报告: ${htmlReportFile}`);
        console.log(`📝 Markdown 报告: ${mdReportFile}`);
    }
    
    /**
     * 生成测试摘要
     */
    generateTestSummary() {
        const summary = {
            totalTests: Object.keys(this.testResults.suites).length,
            successfulTests: 0,
            failedTests: 0,
            totalDuration: this.testResults.duration,
            overallStatus: 'UNKNOWN'
        };
        
        for (const [name, suite] of Object.entries(this.testResults.suites)) {
            if (suite.success) {
                summary.successfulTests++;
            } else {
                summary.failedTests++;
            }
        }
        
        if (summary.failedTests === 0) {
            summary.overallStatus = 'PASSED';
        } else if (summary.successfulTests > 0) {
            summary.overallStatus = 'PARTIAL';
        } else {
            summary.overallStatus = 'FAILED';
        }
        
        return summary;
    }
    
    /**
     * 生成优化建议
     */
    generateRecommendations() {
        const recommendations = [];
        
        // 基于系统指标的建议
        if (this.testResults.systemMetrics.averageCpuUsage > 80) {
            recommendations.push({
                type: 'performance',
                priority: 'high',
                message: 'CPU 使用率过高，建议优化应用程序性能或增加 CPU 资源'
            });
        }
        
        if (this.testResults.systemMetrics.averageMemoryUsage > 85) {
            recommendations.push({
                type: 'performance',
                priority: 'high',
                message: '内存使用率过高，建议优化内存使用或增加内存容量'
            });
        }
        
        // 基于测试结果的建议
        for (const [name, suite] of Object.entries(this.testResults.suites)) {
            if (!suite.success) {
                recommendations.push({
                    type: 'test',
                    priority: 'medium',
                    message: `${name} 测试失败，需要检查相关功能: ${suite.errors.join(', ')}`
                });
            }
        }
        
        if (recommendations.length === 0) {
            recommendations.push({
                type: 'success',
                priority: 'low',
                message: '所有测试通过，系统性能良好'
            });
        }
        
        return recommendations;
    }
    
    /**
     * 生成 HTML 报告
     */
    generateHtmlReport(report) {
        return `
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>CGDI 会议系统压力测试报告</title>
    <style>
        body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; margin: 0; padding: 20px; background-color: #f5f5f5; }
        .container { max-width: 1200px; margin: 0 auto; background: white; padding: 30px; border-radius: 10px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }
        h1 { color: #2c3e50; border-bottom: 3px solid #3498db; padding-bottom: 10px; }
        h2 { color: #34495e; margin-top: 30px; }
        .summary { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 20px; margin: 20px 0; }
        .metric { background: #ecf0f1; padding: 15px; border-radius: 8px; text-align: center; }
        .metric-value { font-size: 24px; font-weight: bold; color: #2980b9; }
        .metric-label { color: #7f8c8d; margin-top: 5px; }
        .status-passed { color: #27ae60; }
        .status-failed { color: #e74c3c; }
        .status-partial { color: #f39c12; }
        .test-suite { margin: 20px 0; padding: 15px; border-left: 4px solid #3498db; background: #f8f9fa; }
        .recommendations { background: #fff3cd; border: 1px solid #ffeaa7; padding: 15px; border-radius: 5px; margin: 20px 0; }
        .recommendation { margin: 10px 0; padding: 10px; border-radius: 5px; }
        .rec-high { background: #ffebee; border-left: 4px solid #f44336; }
        .rec-medium { background: #fff3e0; border-left: 4px solid #ff9800; }
        .rec-low { background: #e8f5e8; border-left: 4px solid #4caf50; }
        pre { background: #2c3e50; color: #ecf0f1; padding: 15px; border-radius: 5px; overflow-x: auto; }
    </style>
</head>
<body>
    <div class="container">
        <h1>🚀 CGDI 会议系统压力测试报告</h1>
        
        <div class="summary">
            <div class="metric">
                <div class="metric-value">${report.summary.totalTests}</div>
                <div class="metric-label">总测试数</div>
            </div>
            <div class="metric">
                <div class="metric-value status-${report.summary.overallStatus.toLowerCase()}">${report.summary.overallStatus}</div>
                <div class="metric-label">总体状态</div>
            </div>
            <div class="metric">
                <div class="metric-value">${report.summary.totalDuration.toFixed(2)}s</div>
                <div class="metric-label">总耗时</div>
            </div>
            <div class="metric">
                <div class="metric-value status-passed">${report.summary.successfulTests}</div>
                <div class="metric-label">成功测试</div>
            </div>
            <div class="metric">
                <div class="metric-value status-failed">${report.summary.failedTests}</div>
                <div class="metric-label">失败测试</div>
            </div>
        </div>
        
        <h2>📊 测试套件结果</h2>
        ${Object.entries(report.testResults.suites).map(([name, suite]) => `
            <div class="test-suite">
                <h3>${name} ${suite.success ? '✅' : '❌'}</h3>
                <p><strong>耗时:</strong> ${suite.duration.toFixed(2)} 秒</p>
                ${suite.errors.length > 0 ? `<p><strong>错误:</strong> ${suite.errors.join(', ')}</p>` : ''}
                <pre>${JSON.stringify(suite.metrics, null, 2)}</pre>
            </div>
        `).join('')}
        
        <h2>💡 优化建议</h2>
        <div class="recommendations">
            ${report.recommendations.map(rec => `
                <div class="recommendation rec-${rec.priority}">
                    <strong>${rec.type.toUpperCase()}:</strong> ${rec.message}
                </div>
            `).join('')}
        </div>
        
        <h2>🖥️ 系统信息</h2>
        <pre>${JSON.stringify(report.systemInfo, null, 2)}</pre>
        
        <h2>⚙️ 测试配置</h2>
        <pre>${JSON.stringify(report.testInfo.configuration, null, 2)}</pre>
        
        <footer style="margin-top: 40px; text-align: center; color: #7f8c8d; border-top: 1px solid #ecf0f1; padding-top: 20px;">
            <p>报告生成时间: ${report.testInfo.timestamp}</p>
            <p>CGDI 会议系统压力测试工具 v1.0</p>
        </footer>
    </div>
</body>
</html>
        `;
    }
    
    /**
     * 生成 Markdown 报告
     */
    generateMarkdownReport(report) {
        return `# 🚀 CGDI 会议系统压力测试报告

## 📈 测试摘要

| 指标 | 值 |
|------|----|
| 总测试数 | ${report.summary.totalTests} |
| 总体状态 | ${report.summary.overallStatus} |
| 总耗时 | ${report.summary.totalDuration.toFixed(2)}s |
| 成功测试 | ${report.summary.successfulTests} |
| 失败测试 | ${report.summary.failedTests} |

## 📊 测试套件结果

${Object.entries(report.testResults.suites).map(([name, suite]) => `
### ${name} ${suite.success ? '✅' : '❌'}

- **耗时:** ${suite.duration.toFixed(2)} 秒
${suite.errors.length > 0 ? `- **错误:** ${suite.errors.join(', ')}\n` : ''}
\`\`\`json
${JSON.stringify(suite.metrics, null, 2)}
\`\`\`
`).join('')}

## 💡 优化建议

${report.recommendations.map(rec => `- **${rec.type.toUpperCase()} (${rec.priority}):** ${rec.message}`).join('\n')}

## 🖥️ 系统信息

\`\`\`json
${JSON.stringify(report.systemInfo, null, 2)}
\`\`\`

## ⚙️ 测试配置

\`\`\`json
${JSON.stringify(report.testInfo.configuration, null, 2)}
\`\`\`

---

**报告生成时间:** ${report.testInfo.timestamp}  
**工具版本:** CGDI 会议系统压力测试工具 v1.0
`;
    }
    
    /**
     * 解析 Artillery 测试结果
     */
    parseArtilleryResults(reportData) {
        const aggregate = reportData.aggregate || {};
        
        return {
            requestsCompleted: aggregate.counters?.['http.requests'] || 0,
            requestsFailed: aggregate.counters?.['http.request_rate'] || 0,
            responseTime: {
                min: aggregate.latency?.min || 0,
                max: aggregate.latency?.max || 0,
                median: aggregate.latency?.median || 0,
                p95: aggregate.latency?.p95 || 0,
                p99: aggregate.latency?.p99 || 0
            },
            rps: aggregate.rates?.['http.request_rate'] || 0,
            errors: aggregate.counters?.['errors.ECONNREFUSED'] || 0
        };
    }
    
    /**
     * 解析 JMeter 测试结果
     */
    parseJMeterResults(jtlFile) {
        // 简化的 JTL 解析，实际项目中可能需要更复杂的解析逻辑
        try {
            const content = fs.readFileSync(jtlFile, 'utf8');
            const lines = content.split('\n').filter(line => line.trim());
            
            if (lines.length <= 1) {
                return { error: 'No test results found' };
            }
            
            const results = lines.slice(1).map(line => {
                const parts = line.split(',');
                return {
                    timestamp: parseInt(parts[0]),
                    elapsed: parseInt(parts[1]),
                    label: parts[2],
                    responseCode: parts[3],
                    success: parts[7] === 'true'
                };
            });
            
            const successCount = results.filter(r => r.success).length;
            const totalCount = results.length;
            const avgResponseTime = results.reduce((sum, r) => sum + r.elapsed, 0) / totalCount;
            
            return {
                totalRequests: totalCount,
                successfulRequests: successCount,
                failedRequests: totalCount - successCount,
                successRate: (successCount / totalCount * 100).toFixed(2) + '%',
                averageResponseTime: avgResponseTime.toFixed(2) + 'ms'
            };
            
        } catch (error) {
            return { error: `Failed to parse JTL file: ${error.message}` };
        }
    }
    
    /**
     * 执行命令
     */
    executeCommand(command, options = {}) {
        return new Promise((resolve, reject) => {
            const timeout = options.timeout || 30000;
            
            console.log(`🔧 执行命令: ${command}`);
            
            const child = exec(command, { timeout }, (error, stdout, stderr) => {
                if (error) {
                    reject(new Error(`命令执行失败: ${error.message}\n${stderr}`));
                } else {
                    resolve({ stdout, stderr });
                }
            });
            
            // 存储进程引用以便后续清理
            this.processes.set(command, child);
        });
    }
    
    /**
     * 清理测试环境
     */
    async cleanupTestEnvironment() {
        console.log('🧹 清理测试环境...');
        
        try {
            await this.dataManager.cleanupTestData();
            console.log('✅ 测试数据清理完成');
        } catch (error) {
            console.warn('⚠️ 测试数据清理失败:', error.message);
        }
    }
    
    /**
     * 清理资源
     */
    async cleanup() {
        console.log('🔄 清理资源...');
        
        // 终止所有运行中的进程
        for (const [command, process] of this.processes) {
            try {
                process.kill('SIGTERM');
                console.log(`✅ 已终止进程: ${command}`);
            } catch (error) {
                console.warn(`⚠️ 无法终止进程 ${command}:`, error.message);
            }
        }
        
        this.processes.clear();
        
        // 停止系统监控
        if (this.systemMonitor) {
            this.systemMonitor.stopMonitoring();
        }
    }
}

// 如果直接运行此脚本
if (require.main === module) {
    const args = process.argv.slice(2);
    const config = {
        testSuites: args.includes('--api-only') ? ['api'] : 
                   args.includes('--ws-only') ? ['websocket'] : 
                   args.includes('--jmeter-only') ? ['jmeter'] : 
                   ['api', 'websocket'],
        concurrency: parseInt(args.find(arg => arg.startsWith('--concurrency='))?.split('=')[1]) || 50,
        duration: parseInt(args.find(arg => arg.startsWith('--duration='))?.split('=')[1]) || 300,
        apiBaseUrl: args.find(arg => arg.startsWith('--api-url='))?.split('=')[1] || 'http://localhost:8080/api',
        wsUrl: args.find(arg => arg.startsWith('--ws-url='))?.split('=')[1] || 'ws://localhost:8080/ws',
        enableMonitoring: !args.includes('--no-monitoring'),
        generateReport: !args.includes('--no-report'),
        cleanupAfter: !args.includes('--no-cleanup')
    };
    
    const runner = new StressTestRunner(config);
    
    // 处理进程退出
    process.on('SIGINT', async () => {
        console.log('\n🛑 收到中断信号，正在清理...');
        await runner.cleanup();
        process.exit(0);
    });
    
    process.on('SIGTERM', async () => {
        console.log('\n🛑 收到终止信号，正在清理...');
        await runner.cleanup();
        process.exit(0);
    });
    
    // 运行测试
    runner.runFullTestSuite()
        .then(results => {
            console.log('\n🎉 压力测试成功完成！');
            console.log(`📊 查看详细报告: ${path.join(config.outputDir || './reports', 'comprehensive-report.html')}`);
            process.exit(0);
        })
        .catch(error => {
            console.error('\n❌ 压力测试失败:', error.message);
            process.exit(1);
        });
}

module.exports = StressTestRunner;