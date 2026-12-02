@echo off
chcp 65001 >nul
cd /d "%~dp0"

if not exist "lib\jocl-2.0.4.jar" (
    echo Nao encontrei lib\jocl-2.0.4.jar
    echo Baixe https://repo1.maven.org/maven2/org/jocl/jocl/2.0.4/jocl-2.0.4.jar
    echo e salve o arquivo exatamente em lib\jocl-2.0.4.jar
    pause
    exit /b 1
)

if not exist out mkdir out

echo Compilando...
javac --release 17 -encoding UTF-8 -cp "lib\jocl-2.0.4.jar" -d out src\br\computacao\paralela\analise\*.java
if errorlevel 1 (
    echo.
    echo A compilacao falhou. E preciso do JDK 17 ou mais novo, com javac no PATH.
    pause
    exit /b 1
)

echo.
echo Executando...
java --enable-native-access=ALL-UNNAMED -Dfile.encoding=UTF-8 -cp "out;lib\jocl-2.0.4.jar" br.computacao.paralela.analise.Main %*
set CODIGO=%ERRORLEVEL%
echo.
if %CODIGO%==0 (
    echo Concluido. Resultados em resultados\
) else (
    echo O programa terminou com erro %CODIGO%.
)
pause
exit /b %CODIGO%
