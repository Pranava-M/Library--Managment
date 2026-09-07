@echo off
setlocal
cd /d "%~dp0"
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
del sources.txt
if exist data-test rmdir /s /q data-test
java -cp out com.library.test.LibraryTests
pause
