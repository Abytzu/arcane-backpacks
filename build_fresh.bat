@echo off
echo ============================================================
echo  Arcane Backpacks - Clean Build Script
echo  This clears ALL Fabric Loom caches to fix build issues.
echo ============================================================
echo.

echo Step 1: Clearing local project .gradle cache...
if exist ".gradle" (
    rd /s /q ".gradle"
    echo Done.
) else (
    echo No local .gradle folder found.
)

echo.
echo Step 2: Clearing global Fabric Loom cache...
set FOUND=0
for /d %%i in ("%USERPROFILE%\.gradle\caches\fabric-loom-*") do (
    echo Deleting: %%i
    rd /s /q "%%i"
    set FOUND=1
)
if %FOUND%==0 echo No Fabric Loom cache found.

echo.
echo Step 3: Building with fresh cache...
echo (This will take 5-10 minutes the first time - downloading MC jar)
echo.
gradlew build --no-daemon --refresh-dependencies

echo.
echo Build complete! Check output above for success/failure.
pause
