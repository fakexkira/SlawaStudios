@echo off
rem Double-click to wake AXON. The first start downloads what it needs.
cd /d "%~dp0"
where node >nul 2>nul || (echo AXON needs Node.js 22 or newer: https://nodejs.org & pause & exit /b 1)
if not exist node_modules\koffi (call npm install --omit=dev || (pause & exit /b 1))
node axon.mjs
