@echo off
setlocal enabledelayedexpansion

set "CMD=%~1"
if "%CMD%"=="" set "CMD=run"

if /i "%CMD%"=="clean" goto :clean
if /i "%CMD%"=="help" goto :usage
if /i "%CMD%"=="-h" goto :usage
if /i "%CMD%"=="--help" goto :usage

where javac >nul 2>&1
if errorlevel 1 (
    echo [Error] javac not found on PATH. Install JDK 17 or newer and retry.
    exit /b 1
)

if /i "%CMD%"=="build" (
    call :compile_main
    exit /b %errorlevel%
)

if /i "%CMD%"=="test" (
    call :compile_main
    if errorlevel 1 exit /b 1
    call :compile_tests
    if errorlevel 1 exit /b 1
    java -cp "out\main;out\test" com.sms.TestRunner
    exit /b %errorlevel%
)

if /i "%CMD%"=="run" (
    call :compile_main
    if errorlevel 1 exit /b 1
    shift
    java -cp out\main com.sms.Main %1 %2 %3 %4 %5
    exit /b %errorlevel%
)

if /i "%CMD%"=="memory" (
    call :compile_main
    if errorlevel 1 exit /b 1
    java -cp out\main com.sms.Main --in-memory
    exit /b %errorlevel%
)

echo [Error] Unknown command: %CMD%
goto :usage

:compile_main
if not exist out\main mkdir out\main
if exist out\sources.txt del /q out\sources.txt
for /r src %%f in (*.java) do (
    set "p=%%~f"
    set "p=!p:\=/!"
    echo "!p!">> out\sources.txt
)
javac --release 17 -Xlint:all -Werror -d out\main @out\sources.txt
set "RC=%errorlevel%"
if exist out\sources.txt del /q out\sources.txt
exit /b %RC%

:compile_tests
if not exist out\test mkdir out\test
if exist out\test-sources.txt del /q out\test-sources.txt
for /r tests %%f in (*.java) do (
    set "p=%%~f"
    set "p=!p:\=/!"
    echo "!p!">> out\test-sources.txt
)
javac --release 17 -Xlint:all -Werror -cp out\main -d out\test @out\test-sources.txt
set "RC=%errorlevel%"
if exist out\test-sources.txt del /q out\test-sources.txt
exit /b %RC%

:clean
if exist out rmdir /s /q out
if exist data\students.csv del /q data\students.csv
echo Cleaned build outputs and local data/students.csv.
exit /b 0

:usage
echo Usage: run.bat [command]
echo.
echo Commands:
echo   run      Compile and launch the interactive CLI (default)
echo   memory   Compile and launch in ephemeral --in-memory mode
echo   test     Compile and run all 21 unit and CLI tests
echo   build    Compile main sources only
echo   clean    Remove build outputs and local data\students.csv
exit /b 0
