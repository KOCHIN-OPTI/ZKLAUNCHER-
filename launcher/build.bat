@echo off
rem Compila ZXLauncher y genera dist\zxlauncher.jar (necesita un JDK 8 o superior)
cd /d "%~dp0"
if exist out rmdir /s /q out
if exist dist rmdir /s /q dist
mkdir out
mkdir dist
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -source 8 -target 8 -d out @sources.txt || goto :error
del sources.txt
jar cfm dist\zxlauncher.jar manifest.mf -C out . -C resources . || goto :error
echo Listo: dist\zxlauncher.jar  ^>  java -jar dist\zxlauncher.jar
goto :eof
:error
echo Fallo la compilacion.
exit /b 1
