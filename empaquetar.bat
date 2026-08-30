@echo off
REM ============================================================
REM  Empaqueta el sistema como una aplicacion de Windows lista
REM  para entregarle al dueno del gimnasio (no necesita instalar
REM  Java; SI necesita tener PostgreSQL instalado y configurado).
REM
REM  Correr este script desde la carpeta raiz del proyecto
REM  (donde esta el pom.xml), con una consola normal de Windows
REM  (cmd o PowerShell), no desde dentro de NetBeans.
REM ============================================================

setlocal

where mvn >nul 2>nul
if errorlevel 1 (
    echo No se encontro "mvn" en el PATH. Abri una consola nueva o
    echo agrega Maven al PATH antes de correr este script.
    pause
    exit /b 1
)

where jpackage >nul 2>nul
if errorlevel 1 (
    echo No se encontro "jpackage" en el PATH. Viene incluido en el
    echo JDK 17 que ya tenes instalado ^(carpeta bin del JDK^); revisa
    echo que esa carpeta este en el PATH.
    pause
    exit /b 1
)

where candle >nul 2>nul
if errorlevel 1 (
    echo No se encontro el WiX Toolset ^(candle.exe^), necesario para
    echo armar el instalador .exe. Instala WiX Toolset v3.11 desde:
    echo   https://wixtoolset.org/docs/wix3/
    echo y volve a abrir la consola despues de instalarlo.
    pause
    exit /b 1
)

echo.
echo === 1/4 Compilando y empaquetando el proyecto ===
call mvn clean package -DskipTests
if errorlevel 1 (
    echo.
    echo Fallo "mvn package". Revisa el error de arriba antes de continuar.
    pause
    exit /b 1
)

echo.
echo === 2/4 Copiando el jar principal a target\dist ===
if not exist target\dist mkdir target\dist
copy /Y target\gimnasio-app-1.0-SNAPSHOT.jar target\dist\ >nul

echo.
echo === 3/4 Descargando los modulos de JavaFX con nativos de Windows ===
call mvn dependency:copy -q -Dartifact=org.openjfx:javafx-base:21.0.3:jar:win -DoutputDirectory=target\dist
call mvn dependency:copy -q -Dartifact=org.openjfx:javafx-graphics:21.0.3:jar:win -DoutputDirectory=target\dist
call mvn dependency:copy -q -Dartifact=org.openjfx:javafx-controls:21.0.3:jar:win -DoutputDirectory=target\dist
call mvn dependency:copy -q -Dartifact=org.openjfx:javafx-fxml:21.0.3:jar:win -DoutputDirectory=target\dist

echo.
echo === 4/4 Generando la aplicacion con jpackage ===
if exist target\installer rmdir /s /q target\installer

jpackage ^
    --type exe ^
    --input target\dist ^
    --dest target\installer ^
    --name Gimnasio ^
    --app-version 1.0 ^
    --main-jar gimnasio-app-1.0-SNAPSHOT.jar ^
    --main-class com.gimnasio.Launcher ^
    --vendor "Sistema Gimnasio" ^
    --win-menu ^
    --win-menu-group "Gimnasio" ^
    --win-shortcut ^
    --win-dir-chooser

if errorlevel 1 (
    echo.
    echo Fallo jpackage. Revisa el error de arriba.
    pause
    exit /b 1
)

echo.
echo === Listo ===
echo El instalador quedo en: target\installer\Gimnasio-1.0.exe
echo.
echo Ese unico archivo es el que le mandas al dueno del gimnasio. El
echo lo ejecuta, sigue el asistente de instalacion ^(Siguiente,
echo Siguiente, Instalar^) y le queda un icono de "Gimnasio" en el
echo Escritorio y el Menu Inicio, como cualquier programa de Windows.
echo No necesita instalar Java aparte.
echo.
echo Lo unico que SI necesita instalar por separado es PostgreSQL,
echo con la misma base "gimnasio_db" y el archivo db\config.properties
echo que corresponda a su instalacion.

pause
endlocal
