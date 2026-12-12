@echo off
setlocal
cd /d "%~dp0"
where node >nul 2>nul || (echo Please install Node.js 22.12+ or 24.& pause & exit /b 1)
where java >nul 2>nul || (echo Please install JDK 21.& pause & exit /b 1)
where mvn >nul 2>nul || (echo Please install Maven 3.9+ and add it to PATH.& pause & exit /b 1)
cd frontend
if not exist node_modules\qrcode\package.json (
  call npm ci
  if errorlevel 1 (pause & exit /b 1)
)
cd ..
start "AEROVA Demo Backend" /D "%~dp0backend" cmd /k "mvn spring-boot:run -Dspring-boot.run.profiles=demo"
start "AEROVA Frontend" /D "%~dp0frontend" cmd /k "npm run dev"
echo After both servers start, open http://localhost:5173
endlocal
