@echo off
setlocal enabledelayedexpansion

set "SCRIPT_DIR=%~dp0"
set "MVN_HOME=%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.9"
set "MVN_CMD=%MVN_HOME%\bin\mvn.cmd"

if not defined JAVA_HOME (
    if exist "C:\Program Files\Java\jdk-21.0.12" (
        set "JAVA_HOME=C:\Program Files\Java\jdk-21.0.12"
    )
)

where mvn >nul 2>&1
if %errorlevel%==0 (
    mvn %*
    exit /b %errorlevel%
)

if not exist "%MVN_CMD%" (
    echo Baixando Apache Maven 3.9.9 para o wrapper...
    set "ZIP_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip"
    set "DIST_ROOT=%USERPROFILE%\.m2\wrapper\dists"
    set "ZIP_FILE=!DIST_ROOT!\apache-maven-3.9.9-bin.zip"
    if not exist "!DIST_ROOT!" mkdir "!DIST_ROOT!"
    powershell -NoProfile -ExecutionPolicy Bypass -Command ^
        "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri '!ZIP_URL!' -OutFile '!ZIP_FILE!'; Expand-Archive -Path '!ZIP_FILE!' -DestinationPath '!DIST_ROOT!' -Force; Remove-Item '!ZIP_FILE!' -Force"
    if errorlevel 1 (
        echo Falha ao baixar o Maven. Verifique a conexao com a internet.
        exit /b 1
    )
)

call "%MVN_CMD%" %*
exit /b %errorlevel%
