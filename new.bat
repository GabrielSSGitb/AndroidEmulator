@echo off
REM Kotlin Studio - opens the wizard that creates a new Kotlin project.
REM
REM   new                     opens the window
REM   new -BaseFolder D:\dev  suggests a different destination folder
REM
REM -Sta is required: the wizard is a WPF window.
powershell -NoProfile -ExecutionPolicy Bypass -Sta -File "%~dp0scripts\wizard.ps1" %*
