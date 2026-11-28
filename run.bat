@echo off
rem Compile + jalankan tanpa VS Code. Sesuaikan JFX jika lokasi JavaFX SDK berbeda.
setlocal
set JFX=C:\javafx-sdk\javafx-sdk-26\lib
set LIBS=lib\postgresql-42.7.2.jar;lib\jbcrypt-0.4.jar

if not exist bin mkdir bin
javac -encoding UTF-8 --module-path "%JFX%" --add-modules javafx.controls,javafx.fxml -cp "%LIBS%" -d bin src\App.java src\com\bank\*.java src\com\bank\model\*.java src\com\bank\database\*.java src\com\bank\controller\*.java
if errorlevel 1 goto :eof

rem File FXML dan CSS harus ikut berada di folder bin
if not exist bin\com\bank\view mkdir bin\com\bank\view
xcopy /y /q "src\com\bank\view\*.*" "bin\com\bank\view\" >nul
xcopy /y /q "src\com\bank\style.css" "bin\com\bank\" >nul
xcopy /y /q "src\com\bank\nexa-logo.png" "bin\com\bank\" >nul

java --module-path "%JFX%" --add-modules javafx.controls,javafx.fxml -cp "bin;%LIBS%" App