@echo off
REM Kotlin Studio - opens the wizard that creates a new Kotlin project.
REM
REM   new                     opens the window
REM   new -BaseFolder D:\dev  suggests a different destination folder
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\wizard.ps1" %*
