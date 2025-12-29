@echo off
chcp 65001 >nul
echo ========================================
echo    CGDI 会议系统压力测试工具
echo ========================================
echo.

:: 检查 Node.js 是否安装
node --version >nul 2>&1
if %errorlevel% neq 0 (
    echo ❌ 错误: 未找到 Node.js，请先安装 Node.js
    echo 下载地址: https://nodejs.org/
    pause
    exit /b 1
)

:: 检查是否在正确目录
if not exist "package.json" (
    echo ❌ 错误: 请在 stress-test 目录中运行此脚本
    pause
    exit /b 1
)

:: 检查依赖是否安装
if not exist "node_modules" (
    echo 📦 正在安装依赖...
    npm install
    if %errorlevel% neq 0 (
        echo ❌ 依赖安装失败
        pause
        exit /b 1
    )
)

echo 🚀 启动压力测试...
echo.
echo 可用选项:
echo   1. 完整测试套件 (API + WebSocket)
echo   2. 仅 API 测试
echo   3. 仅 WebSocket 测试
echo   4. 快速测试 (低并发)
echo   5. 重负载测试 (高并发)
echo   6. 准备测试数据
echo   7. 清理测试数据
echo   8. 系统监控
echo   0. 退出
echo.

set /p choice=请选择测试类型 (1-8, 0退出): 

if "%choice%"=="1" (
    echo 🔄 运行完整测试套件...
    node run-stress-test.js
) else if "%choice%"=="2" (
    echo 🎯 运行 API 测试...
    node run-stress-test.js --api-only
) else if "%choice%"=="3" (
    echo 🔌 运行 WebSocket 测试...
    node run-stress-test.js --ws-only
) else if "%choice%"=="4" (
    echo ⚡ 运行快速测试...
    node run-stress-test.js --duration=60 --concurrency=20
) else if "%choice%"=="5" (
    echo 💪 运行重负载测试...
    node run-stress-test.js --duration=600 --concurrency=100
) else if "%choice%"=="6" (
    echo 📊 准备测试数据...
    node utils/test-data-manager.js prepare
) else if "%choice%"=="7" (
    echo 🧹 清理测试数据...
    node utils/test-data-manager.js cleanup
) else if "%choice%"=="8" (
    echo 📈 启动系统监控...
    node utils/system-monitor.js
) else if "%choice%"=="0" (
    echo 👋 再见!
    exit /b 0
) else (
    echo ❌ 无效选择，请重新运行脚本
    pause
    exit /b 1
)

echo.
echo ✅ 操作完成!
echo 📋 查看报告: reports\comprehensive-report.html
echo.
pause