@echo off
REM Boots __PROJECT_NAME__ and lets you pick the runnable.
REM
REM   run                   dev environment, runnable menu
REM   run dev               test environment
REM   run --real            production environment
REM   run dev -r emulator   pick the runnable up front
REM   run --list            show the runnables
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\run.ps1" %*
