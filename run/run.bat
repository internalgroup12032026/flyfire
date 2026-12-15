@echo off
setlocal
title SandBox
cd /d "%~dp0"

set "JAR=%~dp0SandBox.jar"
if not exist "%JAR%" (
    echo [!] Khong tim thay SandBox.jar. Hay chay build.bat truoc.
    pause
    exit /b 1
)

rem ---- Tim Java: uu tien JRE di kem trong folder ----
set "JAVA_EXE="
if exist "%~dp0jre\bin\javaw.exe" set "JAVA_EXE=%~dp0jre\bin\javaw.exe"
if not defined JAVA_EXE if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javaw.exe" set "JAVA_EXE=%JAVA_HOME%\bin\javaw.exe"
if not defined JAVA_EXE if exist "D:\mini desktop\tools\jdk-21.0.13.1+2\bin\javaw.exe" set "JAVA_EXE=D:\mini desktop\tools\jdk-21.0.13.1+2\bin\javaw.exe"
if not defined JAVA_EXE (
    where javaw >nul 2>&1 && set "JAVA_EXE=javaw"
)
if not defined JAVA_EXE (
    echo [!] Khong tim thay Java. Can cai Java 17+ hoac dat JRE vao folder "jre".
    pause
    exit /b 1
)

start "" "%JAVA_EXE%" -jar "%JAR%"
exit /b 0
