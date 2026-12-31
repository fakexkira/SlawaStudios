@echo off
rem Double-click: puts the AXON eye into Claude Code on this computer, for every session that runs here. Run it again to update.
cd /d "%~dp0"
if not exist hooks\register.tsx (echo Unpack the whole ZIP first, then start this file from the unpacked folder. & pause & exit /b 1)
set "TO=%USERPROFILE%\.claude\skills\axon-eye"
if exist "%TO%\hooks\register.tsx" rd /s /q "%TO%"
for %%d in (.claude-plugin hooks types) do xcopy "%%d" "%TO%\%%d" /e /i /y /q /h >nul
if not exist "%TO%\hooks\register.tsx" (echo Could not copy to %TO% & pause & exit /b 1)
echo.
echo The eye is installed in %TO%
echo.
echo 1. Close Claude completely and open it again.
echo 2. In the Code tab, start a NEW session with "Local" chosen, not Cloud.
echo 3. Type /eye
echo.
echo To remove it, delete that folder.
pause
