/**
 * 系统监控脚本
 * 用于收集 CGDI 会议系统的性能指标
 */

const os = require('os');
const fs = require('fs');
const path = require('path');
const { exec } = require('child_process');
const util = require('util');
const execAsync = util.promisify(exec);

/**
 * 系统监控类
 */
class SystemMonitor {
    constructor(options = {}) {
        this.config = {
            interval: options.interval || 5000, // 5秒采集间隔
            duration: options.duration || 300000, // 5分钟监控时长
            outputDir: options.outputDir || path.join(__dirname, '..', 'results'),
            applicationPorts: options.applicationPorts || [8080, 3000], // 应用端口
            ...options
        };
        
        this.metrics = [];
        this.isMonitoring = false;
        this.monitorTimer = null;
        this.startTime = null;
    }
    
    /**
     * 开始监控
     */
    async start() {
        console.log('📊 开始系统性能监控...');
        console.log(`监控间隔: ${this.config.interval/1000}秒, 持续时间: ${this.config.duration/1000}秒`);
        
        this.isMonitoring = true;
        this.startTime = Date.now();
        
        // 确保输出目录存在
        if (!fs.existsSync(this.config.outputDir)) {
            fs.mkdirSync(this.config.outputDir, { recursive: true });
        }
        
        // 立即采集一次数据
        await this.collectMetrics();
        
        // 设置定期采集
        this.monitorTimer = setInterval(async () => {
            if (this.isMonitoring) {
                await this.collectMetrics();
            }
        }, this.config.interval);
        
        // 设置监控结束定时器
        setTimeout(() => {
            this.stop();
        }, this.config.duration);
    }
    
    /**
     * 收集系统指标
     */
    async collectMetrics() {
        const timestamp = Date.now();
        const metrics = {
            timestamp,
            datetime: new Date(timestamp).toISOString(),
            system: await this.getSystemMetrics(),
            memory: await this.getMemoryMetrics(),
            cpu: await this.getCpuMetrics(),
            disk: await this.getDiskMetrics(),
            network: await this.getNetworkMetrics(),
            processes: await this.getProcessMetrics(),
            application: await this.getApplicationMetrics()
        };
        
        this.metrics.push(metrics);
        
        // 实时输出关键指标
        this.printCurrentMetrics(metrics);
    }
    
    /**
     * 获取系统基本信息
     */
    async getSystemMetrics() {
        return {
            platform: os.platform(),
            arch: os.arch(),
            hostname: os.hostname(),
            uptime: os.uptime(),
            loadavg: os.loadavg(),
            cpuCount: os.cpus().length,
            totalMemory: os.totalmem(),
            freeMemory: os.freemem()
        };
    }
    
    /**
     * 获取内存使用情况
     */
    async getMemoryMetrics() {
        const totalMem = os.totalmem();
        const freeMem = os.freemem();
        const usedMem = totalMem - freeMem;
        
        return {
            total: totalMem,
            free: freeMem,
            used: usedMem,
            usagePercent: ((usedMem / totalMem) * 100).toFixed(2),
            available: freeMem
        };
    }
    
    /**
     * 获取 CPU 使用情况
     */
    async getCpuMetrics() {
        const cpus = os.cpus();
        let totalIdle = 0;
        let totalTick = 0;
        
        cpus.forEach(cpu => {
            for (let type in cpu.times) {
                totalTick += cpu.times[type];
            }
            totalIdle += cpu.times.idle;
        });
        
        const idle = totalIdle / cpus.length;
        const total = totalTick / cpus.length;
        const usage = 100 - ~~(100 * idle / total);
        
        return {
            usage: usage,
            cores: cpus.length,
            model: cpus[0].model,
            speed: cpus[0].speed
        };
    }
    
    /**
     * 获取磁盘使用情况 (Windows)
     */
    async getDiskMetrics() {
        try {
            // Windows 系统使用 wmic 命令获取磁盘信息
            const { stdout } = await execAsync('wmic logicaldisk get size,freespace,caption /format:csv');
            const lines = stdout.split('\n').filter(line => line.trim() && !line.includes('Caption'));
            
            const disks = [];
            for (const line of lines) {
                const parts = line.split(',');
                if (parts.length >= 4) {
                    const caption = parts[1];
                    const freeSpace = parseInt(parts[2]) || 0;
                    const size = parseInt(parts[3]) || 0;
                    const used = size - freeSpace;
                    
                    if (size > 0) {
                        disks.push({
                            drive: caption,
                            total: size,
                            free: freeSpace,
                            used: used,
                            usagePercent: ((used / size) * 100).toFixed(2)
                        });
                    }
                }
            }
            
            return disks;
        } catch (error) {
            console.error('获取磁盘信息失败:', error.message);
            return [];
        }
    }
    
    /**
     * 获取网络使用情况
     */
    async getNetworkMetrics() {
        try {
            // Windows 系统使用 netstat 获取网络连接信息
            const { stdout } = await execAsync('netstat -e');
            const lines = stdout.split('\n');
            
            let bytesReceived = 0;
            let bytesSent = 0;
            
            // 解析 netstat 输出
            for (let i = 0; i < lines.length; i++) {
                const line = lines[i].trim();
                if (line.includes('Bytes')) {
                    const nextLine = lines[i + 1];
                    if (nextLine) {
                        const values = nextLine.trim().split(/\s+/);
                        if (values.length >= 2) {
                            bytesReceived = parseInt(values[0]) || 0;
                            bytesSent = parseInt(values[1]) || 0;
                        }
                    }
                    break;
                }
            }
            
            return {
                bytesReceived,
                bytesSent,
                interfaces: os.networkInterfaces()
            };
        } catch (error) {
            console.error('获取网络信息失败:', error.message);
            return {
                bytesReceived: 0,
                bytesSent: 0,
                interfaces: os.networkInterfaces()
            };
        }
    }
    
    /**
     * 获取进程信息
     */
    async getProcessMetrics() {
        try {
            // 获取 Java 进程信息
            const { stdout } = await execAsync('tasklist /FI "IMAGENAME eq java.exe" /FO CSV');
            const lines = stdout.split('\n').filter(line => line.includes('java.exe'));
            
            const javaProcesses = [];
            for (const line of lines) {
                const parts = line.split(',').map(part => part.replace(/"/g, ''));
                if (parts.length >= 5) {
                    javaProcesses.push({
                        name: parts[0],
                        pid: parts[1],
                        sessionName: parts[2],
                        sessionNumber: parts[3],
                        memUsage: parts[4]
                    });
                }
            }
            
            return {
                javaProcesses,
                totalProcesses: javaProcesses.length
            };
        } catch (error) {
            console.error('获取进程信息失败:', error.message);
            return {
                javaProcesses: [],
                totalProcesses: 0
            };
        }
    }
    
    /**
     * 获取应用程序指标
     */
    async getApplicationMetrics() {
        const appMetrics = {
            ports: {},
            endpoints: {}
        };
        
        // 检查应用端口状态
        for (const port of this.config.applicationPorts) {
            try {
                const { stdout } = await execAsync(`netstat -an | findstr :${port}`);
                const connections = stdout.split('\n').filter(line => line.trim());
                
                appMetrics.ports[port] = {
                    isListening: connections.some(conn => conn.includes('LISTENING')),
                    connectionCount: connections.length,
                    connections: connections.slice(0, 10) // 只保留前10个连接
                };
            } catch (error) {
                appMetrics.ports[port] = {
                    isListening: false,
                    connectionCount: 0,
                    connections: []
                };
            }
        }
        
        // 检查应用健康状态
        try {
            const healthCheck = await this.checkApplicationHealth();
            appMetrics.health = healthCheck;
        } catch (error) {
            appMetrics.health = { status: 'unknown', error: error.message };
        }
        
        return appMetrics;
    }
    
    /**
     * 检查应用程序健康状态
     */
    async checkApplicationHealth() {
        // 这里可以添加具体的健康检查逻辑
        // 例如调用应用的健康检查端点
        return {
            status: 'running',
            timestamp: Date.now()
        };
    }
    
    /**
     * 打印当前指标
     */
    printCurrentMetrics(metrics) {
        const runtime = Date.now() - this.startTime;
        
        console.log(`\n⏱️  监控时间: ${Math.floor(runtime / 1000)}s`);
        console.log(`💾 内存使用: ${metrics.memory.usagePercent}% (${(metrics.memory.used / 1024 / 1024 / 1024).toFixed(2)}GB / ${(metrics.memory.total / 1024 / 1024 / 1024).toFixed(2)}GB)`);
        console.log(`🖥️  CPU 使用: ${metrics.cpu.usage}%`);
        console.log(`📊 系统负载: [${metrics.system.loadavg.map(load => load.toFixed(2)).join(', ')}]`);
        
        // 显示磁盘使用情况
        if (metrics.disk.length > 0) {
            const mainDisk = metrics.disk[0];
            console.log(`💿 磁盘使用: ${mainDisk.usagePercent}% (${mainDisk.drive})`);
        }
        
        // 显示应用端口状态
        for (const [port, info] of Object.entries(metrics.application.ports)) {
            const status = info.isListening ? '✅' : '❌';
            console.log(`🌐 端口 ${port}: ${status} (${info.connectionCount} 连接)`);
        }
        
        console.log('---');
    }
    
    /**
     * 停止监控
     */
    stop() {
        console.log('\n🛑 停止系统监控...');
        
        this.isMonitoring = false;
        
        if (this.monitorTimer) {
            clearInterval(this.monitorTimer);
        }
        
        // 生成监控报告
        this.generateReport();
    }
    
    /**
     * 生成监控报告
     */
    generateReport() {
        const endTime = Date.now();
        const totalDuration = endTime - this.startTime;
        
        // 计算统计信息
        const stats = this.calculateStats();
        
        const report = {
            monitoringConfig: this.config,
            testPeriod: {
                startTime: this.startTime,
                endTime: endTime,
                duration: totalDuration,
                sampleCount: this.metrics.length
            },
            statistics: stats,
            rawMetrics: this.metrics,
            timestamp: new Date().toISOString()
        };
        
        // 保存详细报告
        const reportPath = path.join(this.config.outputDir, `system-monitor-report-${Date.now()}.json`);
        fs.writeFileSync(reportPath, JSON.stringify(report, null, 2));
        
        // 保存 CSV 格式的简化数据
        const csvPath = path.join(this.config.outputDir, `system-metrics-${Date.now()}.csv`);
        this.generateCsvReport(csvPath);
        
        console.log('\n📋 系统监控完成!');
        console.log('='.repeat(50));
        console.log(`监控时长: ${Math.floor(totalDuration / 1000)} 秒`);
        console.log(`采样次数: ${this.metrics.length}`);
        console.log(`平均 CPU 使用率: ${stats.cpu.average.toFixed(2)}%`);
        console.log(`平均内存使用率: ${stats.memory.average.toFixed(2)}%`);
        console.log(`最大 CPU 使用率: ${stats.cpu.max.toFixed(2)}%`);
        console.log(`最大内存使用率: ${stats.memory.max.toFixed(2)}%`);
        console.log(`详细报告: ${reportPath}`);
        console.log(`CSV 数据: ${csvPath}`);
        console.log('='.repeat(50));
    }
    
    /**
     * 计算统计信息
     */
    calculateStats() {
        if (this.metrics.length === 0) {
            return {};
        }
        
        const cpuUsages = this.metrics.map(m => m.cpu.usage);
        const memoryUsages = this.metrics.map(m => parseFloat(m.memory.usagePercent));
        
        return {
            cpu: {
                average: cpuUsages.reduce((a, b) => a + b, 0) / cpuUsages.length,
                min: Math.min(...cpuUsages),
                max: Math.max(...cpuUsages),
                samples: cpuUsages.length
            },
            memory: {
                average: memoryUsages.reduce((a, b) => a + b, 0) / memoryUsages.length,
                min: Math.min(...memoryUsages),
                max: Math.max(...memoryUsages),
                samples: memoryUsages.length
            },
            disk: this.calculateDiskStats(),
            network: this.calculateNetworkStats()
        };
    }
    
    /**
     * 计算磁盘统计信息
     */
    calculateDiskStats() {
        const diskStats = {};
        
        this.metrics.forEach(metric => {
            metric.disk.forEach(disk => {
                if (!diskStats[disk.drive]) {
                    diskStats[disk.drive] = {
                        usages: [],
                        totalSpace: disk.total
                    };
                }
                diskStats[disk.drive].usages.push(parseFloat(disk.usagePercent));
            });
        });
        
        // 计算每个磁盘的统计信息
        for (const drive in diskStats) {
            const usages = diskStats[drive].usages;
            diskStats[drive].average = usages.reduce((a, b) => a + b, 0) / usages.length;
            diskStats[drive].min = Math.min(...usages);
            diskStats[drive].max = Math.max(...usages);
        }
        
        return diskStats;
    }
    
    /**
     * 计算网络统计信息
     */
    calculateNetworkStats() {
        if (this.metrics.length < 2) {
            return { bytesReceived: 0, bytesSent: 0 };
        }
        
        const firstMetric = this.metrics[0].network;
        const lastMetric = this.metrics[this.metrics.length - 1].network;
        
        return {
            totalBytesReceived: lastMetric.bytesReceived - firstMetric.bytesReceived,
            totalBytesSent: lastMetric.bytesSent - firstMetric.bytesSent,
            avgBytesReceivedPerSec: (lastMetric.bytesReceived - firstMetric.bytesReceived) / (this.metrics.length * this.config.interval / 1000),
            avgBytesSentPerSec: (lastMetric.bytesSent - firstMetric.bytesSent) / (this.metrics.length * this.config.interval / 1000)
        };
    }
    
    /**
     * 生成 CSV 报告
     */
    generateCsvReport(csvPath) {
        const headers = [
            'timestamp',
            'datetime',
            'cpu_usage',
            'memory_usage_percent',
            'memory_used_gb',
            'memory_total_gb',
            'load_avg_1m',
            'load_avg_5m',
            'load_avg_15m'
        ];
        
        const rows = this.metrics.map(metric => [
            metric.timestamp,
            metric.datetime,
            metric.cpu.usage,
            metric.memory.usagePercent,
            (metric.memory.used / 1024 / 1024 / 1024).toFixed(2),
            (metric.memory.total / 1024 / 1024 / 1024).toFixed(2),
            metric.system.loadavg[0].toFixed(2),
            metric.system.loadavg[1].toFixed(2),
            metric.system.loadavg[2].toFixed(2)
        ]);
        
        const csvContent = [headers.join(','), ...rows.map(row => row.join(','))].join('\n');
        fs.writeFileSync(csvPath, csvContent);
    }
}

// 如果直接运行此脚本
if (require.main === module) {
    const config = {
        interval: parseInt(process.env.MONITOR_INTERVAL) || 5000,
        duration: parseInt(process.env.MONITOR_DURATION) || 300000,
        applicationPorts: (process.env.APP_PORTS || '8080,3000').split(',').map(p => parseInt(p.trim()))
    };
    
    const monitor = new SystemMonitor(config);
    
    // 处理进程退出
    process.on('SIGINT', () => {
        console.log('\n收到退出信号，正在停止监控...');
        monitor.stop();
    });
    
    process.on('SIGTERM', () => {
        console.log('\n收到终止信号，正在停止监控...');
        monitor.stop();
    });
    
    // 开始监控
    monitor.start().catch(error => {
        console.error('监控启动失败:', error);
        process.exit(1);
    });
}

module.exports = SystemMonitor;