@echo off
setlocal
cd /d "%~dp0"
docker info >nul 2>&1
if errorlevel 1 (
  echo Hay mo Docker Desktop va doi khoi dong xong, sau do chay lai.
  pause
  exit /b 1
)
if not exist .env (
  copy .env.example .env >nul
  if errorlevel 1 goto failed
)
rem Chi bat du lieu lon cho lan chay nay; khong sua .env, API key hay xoa database.
set "LARGE_DEMO_DATA=true"
echo Dang build va nap bo mau lon. Lan dau co the mat vai phut.
docker compose up -d --build --pull always
if errorlevel 1 goto failed
rem Cho seed thoat thanh cong; khong in thong bao thanh cong khi seed con dang chay.
docker compose wait db-seed
if errorlevel 1 goto failed
rem Kiem tra ma thoat cua container, khong chi ma thoat cua lenh Compose.
set "SEED_OK="
for /f "delims=" %%C in ('docker compose ps -a -q db-seed') do (
  for /f "delims=" %%E in ('docker inspect --format "{{.State.ExitCode}}" %%C') do (
    if not "%%E"=="0" goto failed
    set "SEED_OK=1"
  )
)
if not defined SEED_OK goto failed
docker compose logs --tail 12 db-seed
echo.
echo Da nap xong hoac bo qua vi bo mau da ton tai. Database cu duoc giu nguyen.
echo Mac dinh: http://localhost:5173 - Xem docs\LARGE-DEMO-TEST-CASES.md de thu.
echo Tai khoan khach: bulk001@aerova.demo / UserDemo123!
echo Tai xe Ha Noi: driver.han.high@aerova.demo / DriverDemo123!
echo Neu ban doi port trong .env, hay dung port da cau hinh.
pause
exit /b 0
:failed
echo.
echo Chua hoan tat. Xem loi duoi day va sua truoc khi chay lai.
docker compose logs --tail 60 db-seed backend postgres
pause
exit /b 1
