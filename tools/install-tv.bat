@echo off
setlocal
if "%~1"=="" (
  echo Pemakaian: install-tv.bat 192.168.1.50 [port]
  echo Contoh   : install-tv.bat 192.168.1.50
  echo            install-tv.bat 192.168.1.50 43215
  exit /b 1
)

set TVIP=%~1
set TVPORT=%~2
if "%TVPORT%"=="" set TVPORT=5555
set ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe
set APK=%~dp0..\app\build\outputs\apk\debug\app-debug.apk

if not exist "%ADB%" (
  echo [X] adb tidak ditemukan di %ADB%
  exit /b 1
)
if not exist "%APK%" (
  echo [X] APK belum ada. Jalankan: gradlew.bat :app:assembleDebug
  exit /b 1
)

echo [1/4] Menghubungkan ke %TVIP%:%TVPORT% ...
"%ADB%" connect %TVIP%:%TVPORT%
if errorlevel 1 goto gagal

echo.
echo [2/4] Cek perangkat ...
"%ADB%" devices

echo.
echo [3/4] Memasang APK ...
"%ADB%" install -r "%APK%"
if errorlevel 1 goto gagal

echo.
echo [4/4] Membuka aplikasi di TV ...
"%ADB%" shell am start -n com.marzuki.movietv/.MainActivity

echo.
echo Selesai. Kalau TV menampilkan dialog "Allow debugging?", pilih Allow/OK.
exit /b 0

:gagal
echo.
echo [X] Gagal. Cek: TV dan PC harus beda subnet sama, izin debugging aktif, dan port benar.
exit /b 1
