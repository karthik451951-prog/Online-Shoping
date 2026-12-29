# Session-only JDK 21 + Maven 3.9.9 environment for ShopSphere.
# Usage (dot-source):  . .\use-java21.ps1
# Does NOT modify system or user PATH / JAVA_HOME defaults (keeps Java 8 intact globally).

$jdk21Path = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
$mavenBin  = "C:\tools\apache-maven-3.9.9\bin"
$mysqlBin  = "C:\Program Files\MySQL\MySQL Server 8.4\bin"

if (-not (Test-Path "$jdk21Path\bin\javac.exe")) {
    throw "JDK 21 not found at $jdk21Path"
}
if (-not (Test-Path "$mavenBin\mvn.cmd")) {
    throw "Maven not found at $mavenBin"
}

$env:JAVA_HOME = $jdk21Path
$pathsToAdd = @("$jdk21Path\bin", $mavenBin)
if (Test-Path "$mysqlBin\mysql.exe") {
    $pathsToAdd += $mysqlBin
}

$env:Path = ($pathsToAdd -join ";") + ";" + $env:Path
Write-Host "ShopSphere session configured:" -ForegroundColor Green
Write-Host "  JAVA_HOME = $env:JAVA_HOME"
Write-Host "  MAVEN_BIN = $mavenBin"
if (Test-Path "$mysqlBin\mysql.exe") {
    Write-Host "  MYSQL_BIN = $mysqlBin"
}
