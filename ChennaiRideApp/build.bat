@echo off
setlocal enabledelayedexpansion

cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out

dir /s /b src\*.java > sources.txt
javac --release 17 -d out @sources.txt
if errorlevel 1 exit /b 1
del sources.txt

echo Build succeeded (Java 17).
java -cp out com.ridehailing.app.ChennaiRideApp %*
if errorlevel 1 exit /b 1
java -cp out com.ridehailing.check.SelfCheck
