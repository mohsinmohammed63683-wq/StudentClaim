@echo off
setlocal EnableExtensions

rem ----------------------------------------------------------------------------
rem Apache Maven Wrapper (only-script mode) for Windows
rem Downloads the Maven version specified in .mvn\wrapper\maven-wrapper.properties
rem into %USERPROFILE%\.m2\wrapper\dists and executes it.
rem ----------------------------------------------------------------------------

set "SCRIPT_DIR=%~dp0"
set "PROPS_FILE=%SCRIPT_DIR%.mvn\wrapper\maven-wrapper.properties"

if not exist "%PROPS_FILE%" (
    echo Error: "%PROPS_FILE%" not found. 1>&2
    exit /b 1
)

set "DIST_URL="
for /f "usebackq tokens=1,* delims==" %%A in ("%PROPS_FILE%") do (
    if "%%A"=="distributionUrl" set "DIST_URL=%%B"
)

if "%DIST_URL%"=="" (
    echo Error: distributionUrl missing in "%PROPS_FILE%". 1>&2
    exit /b 1
)

for %%F in ("%DIST_URL%") do set "ARCHIVE_NAME=%%~nxF"
set "MAVEN_DIR_NAME=%ARCHIVE_NAME:-bin.zip=%"

if "%MAVEN_USER_HOME%"=="" (
    set "WRAPPER_BASE=%USERPROFILE%\.m2"
) else (
    set "WRAPPER_BASE=%MAVEN_USER_HOME%"
)

set "WRAPPER_HOME=%WRAPPER_BASE%\wrapper\dists\%MAVEN_DIR_NAME%"
set "MVN_CMD=%WRAPPER_HOME%\%MAVEN_DIR_NAME%\bin\mvn.cmd"

if not exist "%MVN_CMD%" (
    if not exist "%WRAPPER_HOME%" mkdir "%WRAPPER_HOME%"
    set "ZIP_PATH=%WRAPPER_HOME%\%ARCHIVE_NAME%"
    echo Downloading %DIST_URL% ...
    powershell -NoProfile -ExecutionPolicy Bypass -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri '%DIST_URL%' -OutFile '%WRAPPER_HOME%\%ARCHIVE_NAME%'; Expand-Archive -Path '%WRAPPER_HOME%\%ARCHIVE_NAME%' -DestinationPath '%WRAPPER_HOME%' -Force; Remove-Item '%WRAPPER_HOME%\%ARCHIVE_NAME%' -Force"
    if errorlevel 1 (
        echo Error: Failed to download or extract Maven wrapper distribution. 1>&2
        exit /b 1
    )
)

call "%MVN_CMD%" %*
exit /b %ERRORLEVEL%
