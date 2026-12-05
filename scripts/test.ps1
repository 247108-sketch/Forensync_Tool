$ErrorActionPreference = "Stop"

$RootDir = Split-Path -Parent $PSScriptRoot
& (Join-Path $PSScriptRoot "build.ps1")
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

$Classpath = (Join-Path $RootDir "out\main") + ";" + (Join-Path $RootDir "out\test")
& java -cp $Classpath com.forensync.TestRunner
exit $LASTEXITCODE
