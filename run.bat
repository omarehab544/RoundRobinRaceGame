@echo off
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > sources.txt
javac --release 11 -d out @sources.txt
del sources.txt
java -cp out racegame.Main %*
