@echo off
setlocal EnableExtensions
cd /d "%~dp0"

set "RESET=0"
set "PROD=0"

:PARSE_ARGS
if "%~1"=="" goto ARGS_DONE
if /I "%~1"=="--reset" set "RESET=1"
if /I "%~1"=="--prod" set "PROD=1"
shift
goto PARSE_ARGS
:ARGS_DONE

echo ============================================
echo  Food Delivery System - one-click start
echo ============================================

rem ---------- Java ----------
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" goto JAVA_OK
where java >nul 2>&1
if not errorlevel 1 goto JAVA_OK
echo [ERROR] JDK 21 not found. Install it, reopen the terminal, then try again:
echo         winget install EclipseAdoptium.Temurin.21.JDK
pause
exit /b 1
:JAVA_OK

rem ---------- Node ----------
where npm.cmd >nul 2>&1
if errorlevel 1 (
  echo [ERROR] Node.js 22+ / npm.cmd not found. Install Node.js and reopen the terminal.
  pause
  exit /b 1
)

rem ---------- .env ----------
if not exist ".env" (
  copy /Y ".env.example" ".env" >nul
  echo [ERROR] .env was created from .env.example.
  echo         Set DB_PASSWORD and JWT_SECRET ^(at least 32 characters^) in .env,
  echo         then run start.bat again.
  pause
  exit /b 1
)

set "APP_PORT=8080"
for /f "usebackq tokens=1,* delims==" %%A in (".env") do (
  if /I "%%A"=="SERVER_PORT" set "APP_PORT=%%B"
  if /I "%%A"=="MYSQL_HOME" set "MYSQL_HOME=%%B"
)
set "APP_PORT=%APP_PORT: =%"

rem ---------- MySQL ----------
call :check_mysql
if errorlevel 1 exit /b 1

rem ---------- frontend dependencies ----------
if not exist "frontend\node_modules" (
  echo [1/5] Installing frontend dependencies... this can take a minute.
  pushd frontend
  call npm.cmd install --no-audit --no-fund
  if errorlevel 1 (
    popd
    echo [ERROR] npm install failed.
    pause
    exit /b 1
  )
  popd
)

rem ---------- database init ----------
if "%RESET%"=="1" goto DB_RESET
if exist ".db-initialized" goto DB_READY

echo [2/5] Initializing the database (first run, 01 -^> 03 -^> 02)...
pushd backend
call mvnw.cmd -q spring-boot:run -Dspring-boot.run.profiles=dbinit
set "DB_EXIT=%ERRORLEVEL%"
popd
if not "%DB_EXIT%"=="0" (
  echo [ERROR] Database initialization failed or the database is not empty.
  echo         If the existing data can be discarded, run: start.bat --reset
  pause
  exit /b 1
)
> ".db-initialized" echo initialized
goto DB_READY

:DB_RESET
echo WARNING: --reset will DROP every table in food_delivery_db and re-run 01 -^> 03 -^> 02.
set /p "CONFIRM=Type Y to continue: "
if /I not "%CONFIRM%"=="Y" (
  echo Reset cancelled.
  exit /b 0
)
echo [2/5] Resetting the database...
pushd backend
call mvnw.cmd -q spring-boot:run -Dspring-boot.run.profiles=dbinit -Dspring-boot.run.arguments=--app.dbinit.force=true
set "DB_EXIT=%ERRORLEVEL%"
popd
if not "%DB_EXIT%"=="0" (
  echo [ERROR] Database reset failed. See the messages above.
  pause
  exit /b 1
)
> ".db-initialized" echo initialized

:DB_READY

if "%PROD%"=="1" goto PROD_START

rem ---------- dev mode ----------
echo [3/5] Starting backend (dev profile, port %APP_PORT%)...
start "food-delivery backend" /D "%~dp0backend" cmd /k mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev

echo [4/5] Starting frontend (Vite, port 5173)...
start "food-delivery frontend" /D "%~dp0frontend" cmd /k npm.cmd run dev

call :wait_http "http://127.0.0.1:%APP_PORT%/actuator/health" 60 "backend"
if errorlevel 1 exit /b 1
call :wait_http "http://127.0.0.1:5173/" 60 "frontend"
if errorlevel 1 exit /b 1

echo [5/5] Opening http://localhost:5173
start "" "http://localhost:5173"
echo.
echo Dev mode is running. Close the two console windows or run stop.bat to stop.
exit /b 0

rem ---------- prod mode ----------
:PROD_START
echo [3/5] Building the frontend...
pushd frontend
call npm.cmd run build
if errorlevel 1 (
  popd
  echo [ERROR] Frontend build failed.
  pause
  exit /b 1
)
popd

echo [3/5] Copying the build into the backend static folder...
if not exist "backend\src\main\resources\static" mkdir "backend\src\main\resources\static"
robocopy "frontend\dist" "backend\src\main\resources\static" /MIR /NFL /NDL /NJH /NJS /NC /NS >nul
if errorlevel 8 (
  echo [ERROR] Could not copy the frontend build.
  pause
  exit /b 1
)

echo [4/5] Packaging the backend...
pushd backend
call mvnw.cmd -q -DskipTests package
if errorlevel 1 (
  popd
  echo [ERROR] Backend package failed.
  pause
  exit /b 1
)
popd

echo [4/5] Starting the single jar on port %APP_PORT%...
start "food-delivery backend" /D "%~dp0backend" cmd /k java -jar target\food-delivery-backend.jar
call :wait_http "http://127.0.0.1:%APP_PORT%/actuator/health" 90 "backend"
if errorlevel 1 exit /b 1

echo [5/5] Opening http://localhost:%APP_PORT%
start "" "http://localhost:%APP_PORT%"
echo.
echo Prod mode is running. Run stop.bat to stop it.
exit /b 0

rem ---------- helpers ----------
:check_mysql
netstat -ano | findstr ":3306" | findstr "LISTENING" >nul
if not errorlevel 1 (
  echo [ok] MySQL is listening on 3306
  exit /b 0
)
echo [1/5] MySQL is not running. Trying to start it...
if not defined MYSQL_HOME goto TRY_USER_MYSQL
if not exist "%MYSQL_HOME%\start-mysql.bat" goto TRY_USER_MYSQL
call "%MYSQL_HOME%\start-mysql.bat"
goto WAIT_MYSQL
:TRY_USER_MYSQL
if not exist "%USERPROFILE%\mysql\start-mysql.bat" goto MYSQL_MISSING
call "%USERPROFILE%\mysql\start-mysql.bat"
goto WAIT_MYSQL
:MYSQL_MISSING
echo [ERROR] MySQL is not listening on 3306 and no start script was found.
echo         Set MYSQL_HOME in .env to the folder that contains start-mysql.bat.
pause
exit /b 1
:WAIT_MYSQL
set /a MYSQL_TRIES=0
:WAIT_MYSQL_LOOP
netstat -ano | findstr ":3306" | findstr "LISTENING" >nul
if not errorlevel 1 (
  echo [ok] MySQL started
  exit /b 0
)
set /a MYSQL_TRIES+=1
if %MYSQL_TRIES% GEQ 20 (
  echo [ERROR] MySQL did not start within 20 seconds. Check the MySQL error log.
  pause
  exit /b 1
)
timeout /t 1 /nobreak >nul
goto WAIT_MYSQL_LOOP

:wait_http
set "URL=%~1"
set "TRIES_TOTAL=%~2"
set "NAME=%~3"
set /a HTTP_TRIES=0
:WAIT_HTTP_LOOP
curl.exe -s -o nul "%URL%"
if not errorlevel 1 (
  echo [ok] %NAME% is up
  exit /b 0
)
set /a HTTP_TRIES+=1
if %HTTP_TRIES% GEQ %TRIES_TOTAL% (
  echo [ERROR] %NAME% did not become ready. Check its console window.
  pause
  exit /b 1
)
timeout /t 2 /nobreak >nul
goto WAIT_HTTP_LOOP
