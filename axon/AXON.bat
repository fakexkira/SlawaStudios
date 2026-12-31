@echo off
rem Double-click to wake AXON. The first start downloads what it needs.
cd /d "%~dp0"
if not exist axon.mjs (echo Unpack the whole ZIP first, then start AXON.bat from the unpacked folder. & pause & exit /b 1)
where node >nul 2>nul || (echo AXON needs Node.js 22 or newer: https://nodejs.org & pause & exit /b 1)
if not exist node_modules\koffi (call npm install --omit=dev || (pause & exit /b 1))
node axon.mjs || pause
