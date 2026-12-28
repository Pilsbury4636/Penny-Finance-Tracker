@echo off
rem Builds Penny and puts it on the server. Use it for the first time and for every update:
rem   deploy\deploy.cmd penny.example.com C:\path\to\penny.pem
setlocal
if "%~2"=="" (
  echo Usage: deploy\deploy.cmd your-domain path-to-key.pem
  exit /b 1
)
set "server=ubuntu@%~1"
set "key=%~f2"
cd /d "%~dp0.."

call .\gradlew.bat -q bootJar || exit /b 1
cd web
call npm.cmd run build || exit /b 1
cd ..

ssh -i "%key%" %server% "rm -rf penny && mkdir penny" || exit /b 1
scp -q -i "%key%" build\libs\finance-0.0.1-SNAPSHOT.jar %server%:penny/penny.jar || exit /b 1
scp -q -r -i "%key%" web\dist %server%:penny/web || exit /b 1
scp -q -r -i "%key%" deploy %server%:penny/deploy || exit /b 1
ssh -i "%key%" %server% "sudo bash penny/deploy/install.sh %~1"
