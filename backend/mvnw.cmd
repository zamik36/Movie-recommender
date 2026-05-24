@echo off
where mvn >NUL 2>NUL
if %ERRORLEVEL%==0 (
  mvn %*
) else (
  docker run --rm -v "%cd%":/workspace -w /workspace maven:3.9-eclipse-temurin-17 mvn %*
)
