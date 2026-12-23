@echo off
rem Everything downloaded by this script stays inside this folder (C:\trasssh).
setlocal
set "ROOT=%~dp0"
set "D=%ROOT%.downloads"
if not exist "%D%\tmp" mkdir "%D%\tmp"
if not exist "%D%\home" mkdir "%D%\home"
set "TEMP=%D%\tmp"
set "TMP=%D%\tmp"
set "GRADLE_USER_HOME=%D%\gradle-home"
set "JAVA_TOOL_OPTIONS=-Duser.home="%D%\home" -Djava.io.tmpdir="%D%\tmp""

if not exist "%D%\jdk" (
  echo Downloading Java 21...
  curl -fL -o "%D%\jdk.zip" "https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse" || goto :fail
  mkdir "%D%\jdk"
  tar -xf "%D%\jdk.zip" -C "%D%\jdk" --strip-components=1 || goto :fail
  del "%D%\jdk.zip"
)
if not exist "%D%\gradle-8.10.2" (
  echo Downloading Gradle...
  curl -fL -o "%D%\gradle.zip" "https://services.gradle.org/distributions/gradle-8.10.2-bin.zip" || goto :fail
  tar -xf "%D%\gradle.zip" -C "%D%" || goto :fail
  del "%D%\gradle.zip"
)
set "JAVA_HOME=%D%\jdk"
cd /d "%ROOT%"
call "%D%\gradle-8.10.2\bin\gradle.bat" build --no-daemon --project-cache-dir "%D%\project-cache" > build-log.txt 2>&1 || goto :fail
echo DONE. The mod is in build\libs
pause
exit /b 0
:fail
echo FAILED. Send build-log.txt
pause
exit /b 1
