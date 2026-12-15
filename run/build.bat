@echo off
setlocal
title Build SandBox
rem Build lai game tu source code moi nhat va copy vao folder nay.
rem Chi can chay khi ban da sua code; binh thuong chi can nhan run.bat.

if not defined JAVA_HOME (
    if exist "D:\Game\code\jdk-17.0.12\bin\javac.exe" (
        set "JAVA_HOME=D:\Game\code\jdk-17.0.12"
    ) else if exist "D:\mini desktop\tools\jdk-21.0.13.1+2\bin\javac.exe" (
        set "JAVA_HOME=D:\mini desktop\tools\jdk-21.0.13.1+2"
    )
)

pushd "%~dp0.."
call gradlew.bat lwjgl3:jar
if errorlevel 1 (
    popd
    echo [!] Build that bai.
    pause
    exit /b 1
)
copy /y "lwjgl3\build\libs\SandBox-1.0.0.jar" "%~dp0SandBox.jar" >nul
popd

echo [OK] Da build xong: SandBox.jar
pause
