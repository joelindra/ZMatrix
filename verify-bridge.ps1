param(
    [string]$ApiJar = "$env:USERPROFILE/.m2/repository/net/portswigger/burp/extensions/montoya-api/2023.12.1/montoya-api-2023.12.1.jar",
    [string]$JavaBin = "$env:JAVA_HOME/bin"
)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    New-Item -ItemType Directory -Force target/bridge-classes, target/bridge-test-classes | Out-Null
    $sources = Get-ChildItem src/main/java/burp/*.java | ForEach-Object FullName
    & "$JavaBin/javac.exe" --release 11 -encoding UTF-8 -cp $ApiJar -d target/bridge-classes $sources
    if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed' }
    & "$JavaBin/javac.exe" --release 11 -encoding UTF-8 -cp "$ApiJar;target/bridge-classes" -d target/bridge-test-classes src/test/java/burp/BridgeTest.java
    if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed' }
    & "$JavaBin/java.exe" -cp "$ApiJar;target/bridge-classes;target/bridge-test-classes" burp.BridgeTest
    if ($LASTEXITCODE -ne 0) { throw 'Bridge tests failed' }
    & "$JavaBin/jar.exe" --create --file target/zmatrix-2.0.0.jar -C target/bridge-classes .
    if ($LASTEXITCODE -ne 0) { throw 'JAR packaging failed' }
} finally { Pop-Location }
