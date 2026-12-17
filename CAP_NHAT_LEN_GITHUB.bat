@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion
cd /d "%~dp0"

echo ========================================================
echo   BrainForge v3.0 — Cap nhat an toan len GitHub Actions
echo ========================================================
echo.

:: 1. Kiem tra cau truc thu muc goc (chong loi long thu muc)
if not exist "package.json" (
  echo [LOI] Khong thay package.json! Ban dang chay sai thu muc.
  pause
  exit /b 1
)
if not exist "www\index.html" (
  echo [LOI] Khong thay www\index.html!
  pause
  exit /b 1
)
if not exist ".github\workflows\build-apk.yml" (
  echo [LOI] Khong thay .github\workflows\build-apk.yml!
  pause
  exit /b 1
)
echo [OK] Cau truc thu muc goc hop le.

:: 2. Canh bao bao mat: kiem tra file la trong www\packs\
set "EXTRA_PACKS=0"
for %%f in ("www\packs\*.*") do (
  if /I not "%%~nxf"=="sample-pack.json" (
    echo [CANH BAO BAO MAT] Phat hien tep de la trong www\packs\: %%~nxf
    set "EXTRA_PACKS=1"
  )
)
if "!EXTRA_PACKS!"=="1" (
  echo.
  echo LUU Y: Khong day de thi nhay cam len GitHub!
  set /p "CONFIRM_SEC=Ban co CHAC CHAN muon tiep tuc day tep tren len Git? (y/N): "
  if /I not "!CONFIRM_SEC!"=="y" (
    echo Da huy an toan. Hay di chuyen tep nhay cam ra khoi thu muc du an.
    pause
    exit /b 0
  )
)

:: 3. Kiem tra Git
where git >nul 2>nul
if errorlevel 1 (
  echo [LOI] May chua cai Git. Vui long cai Git for Windows truoc.
  pause
  exit /b 1
)

if not exist ".git" (
  echo [INFO] Khoi tao Git lan dau trong thu muc nay...
  git init
  git branch -M main
)

:: Kiem tra remote origin
git remote get-url origin >nul 2>nul
if errorlevel 1 (
  set /p "REPO_URL=Dan link GitHub repo (VD: https://github.com/hoangvkts1-spec/brainforge-study.git): "
  if "!REPO_URL!"=="" (
    echo [LOI] Chua nhap link repo.
    pause
    exit /b 1
  )
  git remote add origin "!REPO_URL!"
)

echo.
echo --- Danh sach thay doi sap day len GitHub ---
git status -s
echo.

set /p "MSG=Nhap ghi chu cap nhat (bo trong de dung mac dinh): "
if "!MSG!"=="" set "MSG=Update BrainForge v3.0"

git add .
git diff --cached --quiet
if errorlevel 1 (
  git commit -m "!MSG!"
) else (
  echo [INFO] Khong co thay doi moi de commit, thu day nhanh main hien tai...
)

echo.
echo Dang dong bo va day len GitHub...
git push -u origin main
if errorlevel 1 (
  echo.
  echo [LUU Y] GitHub dang co lich su cu khac voi may cua ban.
  echo 1 = Keo gop an toan (git pull --allow-unrelated-histories -X ours)
  echo 2 = Ghi de toan bo repo bang ban v3.0 hien tai (git push --force)
  echo 3 = Huy thao tac
  set /p "CHOICE=Chon cach xu ly (1/2/3): "
  if "!CHOICE!"=="1" (
    git pull origin main --allow-unrelated-histories --no-rebase -X ours --no-edit
    git push -u origin main
  ) else if "!CHOICE!"=="2" (
    git push -u origin main --force
  ) else (
    echo Da huy.
    pause
    exit /b 0
  )
)

echo.
echo ========================================================
echo   HOAN TAT! Mo tab Actions tren GitHub de tai file APK.
echo ========================================================
pause
