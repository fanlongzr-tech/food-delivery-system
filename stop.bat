@echo off
setlocal EnableExtensions

echo Stopping processes listening on 8080 and 5173...
for %%P in (8080 5173) do (
  for /f "tokens=5" %%A in ('netstat -ano ^| findstr ":%%P" ^| findstr "LISTENING"') do (
    echo   port %%P : PID %%A
    taskkill /PID %%A /F >nul 2>&1
  )
)
echo Done.
