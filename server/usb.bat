@echo off
adb reverse tcp:5005 tcp:5005
echo USB-туннель готов. В приложении введите 127.0.0.1
pause
