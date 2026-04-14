@echo off
REM ── Multi-User Chat — Windows Build & Run Script ─────────────────────────
REM Requires: JDK 8+
REM Usage:
REM   run.bat build    — compile sources
REM   run.bat server   — start server
REM   run.bat client   — launch GUI client

SET SRC_DIR=src
SET OUT_DIR=out

IF "%1"=="" GOTO usage

IF "%1"=="build" GOTO build
IF "%1"=="server" GOTO server
IF "%1"=="client" GOTO client
GOTO usage

:build
echo [BUILD] Compiling...
if not exist %OUT_DIR% mkdir %OUT_DIR%
javac -d %OUT_DIR% -sourcepath %SRC_DIR% %SRC_DIR%\chatapp\common\*.java %SRC_DIR%\chatapp\server\*.java %SRC_DIR%\chatapp\client\*.java
echo [BUILD] Done.
GOTO end

:server
CALL :build
echo [SERVER] Starting on port 5000...
java -cp %OUT_DIR% chatapp.server.Server 5000
GOTO end

:client
CALL :build
echo [CLIENT] Launching GUI...
java -cp %OUT_DIR% chatapp.client.ChatClientGUI
GOTO end

:usage
echo Usage: run.bat [build^|server^|client]
GOTO end

:end
