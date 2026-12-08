@echo off
setlocal
set "project=%~dp0"
set "javaExe="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "javaExe=%JAVA_HOME%\bin\java.exe"
if not defined javaExe for /d %%J in ("%ProgramFiles%\Microsoft\jdk-*") do if exist "%%~fJ\bin\java.exe" set "javaExe=%%~fJ\bin\java.exe"
if not defined javaExe set "javaExe=java.exe"
set "jar=%project%target\ea-generator.jar"
if not exist "%jar%" set "jar=%project%ea-generator.jar"
set "template=%project%templates\EABase-1220-Jet4.eapx"
if not exist "%template%" (
    >&2 echo Missing Jet 4.0 template: "%template%"
    >&2 echo See README.md for obtaining the template from Sparx Systems.
    if "%~1"=="" pause
    exit /b 1
)
if not exist "%jar%" (
    >&2 echo Missing ea-generator.jar. Build with Maven or use the binary ZIP.
    if "%~1"=="" pause
    exit /b 1
)
if "%~1"=="" (
    set "input=%project%examples\library.json"
    set "output=%project%examples\library-generated.eap"
) else (
    set "input=%~f1"
    set "output=%~dpn1.eap"
)
if not "%~2"=="" set "output=%~f2"
"%javaExe%" -jar "%jar%" generate "%input%" "%template%" "%output%"
set "result=%errorlevel%"
if "%~1"=="" pause
exit /b %result%
