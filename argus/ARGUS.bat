@echo off
rem Double-click to wake ARGUS. The first start downloads what it needs.
cd /d "%~dp0"
where node >nul 2>nul || (echo ARGUS needs Node.js 22 or newer: https://nodejs.org & pause & exit /b 1)
if not exist node_modules\electron (call npm install || (pause & exit /b 1))
if not exist node_modules\electron\dist\electron.exe (node node_modules\electron\install.js || (pause & exit /b 1))
start "" "node_modules\electron\dist\electron.exe" .
