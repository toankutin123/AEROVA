@echo off
setlocal
cd /d "%~dp0"
docker info >nul 2>&1
if errorlevel 1 (
  echo Hay mo Docker Desktop va doi Docker khoi dong xong.
  pause
  exit /b 1
)
if not exist .env copy .env.example .env >nul
docker compose up -d --build --pull always
if errorlevel 1 (
  echo Khoi dong that bai. Xem: docker compose logs db-seed backend postgres
  pause
  exit /b 1
)
echo Da khoi dong. Mac dinh: http://localhost:5173 - Adminer: http://localhost:8081
echo Neu doi port trong .env, hay dung port da cau hinh.
docker compose ps -a
pause
