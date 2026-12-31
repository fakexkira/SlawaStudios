@echo off
setlocal EnableDelayedExpansion
title AXON wallpaper
set "STEAM="
for /f "tokens=2,*" %%a in ('reg query "HKCU\Software\Valve\Steam" /v SteamPath 2^>nul ^| find "SteamPath"') do set "STEAM=%%b"
if not defined STEAM set "STEAM=%ProgramFiles(x86)%\Steam"
set "STEAM=%STEAM:/=\%"
set "VDF=%STEAM%\steamapps\libraryfolders.vdf"
set "WE="
if exist "!STEAM!\steamapps\common\wallpaper_engine\" set "WE=!STEAM!\steamapps\common\wallpaper_engine"
if not defined WE if exist "%VDF%" for /f "usebackq tokens=1,*" %%a in ("%VDF%") do if /i "%%~a"=="path" (
  set "L=%%~b"
  set "L=!L:\\=\!"
  if exist "!L!\steamapps\common\wallpaper_engine\" set "WE=!L!\steamapps\common\wallpaper_engine"
)
if not defined WE (
  echo Wallpaper Engine was not found. Install it in Steam first, or open Wallpaper Engine,
  echo choose "Open Wallpaper" - "Open from File" and pick index.html in this folder.
  pause
  exit /b 1
)
set "TO=!WE!\projects\myprojects\axon-eyes"
if not exist "!TO!\" mkdir "!TO!"
if exist "!TO!\*.js" del /q "!TO!\*.js"
for %%f in (index.html shaders.js mind.js wall.js project.json preview.gif) do copy /y "%~dp0%%f" "!TO!\%%f" >nul
for %%f in (index.html shaders.js mind.js wall.js project.json preview.gif) do if not exist "!TO!\%%f" goto bad
echo Done. Open Wallpaper Engine: "AXON is watching" is under Installed.
pause
exit /b 0
:bad
echo Copying failed. Close Wallpaper Engine and try again.
pause
exit /b 1
