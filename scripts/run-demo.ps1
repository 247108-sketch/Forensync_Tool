param(
    [int]$Files = 150,
    [int]$Kb = 128,
    [int]$Threads = [Environment]::ProcessorCount,
    [int]$Runs = 3
)

$ErrorActionPreference = "Stop"

$RootDir = Split-Path -Parent $PSScriptRoot
& (Join-Path $PSScriptRoot "build.ps1")
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

$OutMain = Join-Path $RootDir "out\main"
$SampleDir = Join-Path $RootDir "demo-evidence"
$ReportDir = Join-Path $RootDir "reports"

& java -cp $OutMain com.forensync.Main `
    --generate-sample $SampleDir `
    --sample-files $Files `
    --sample-kb $Kb `
    --output $ReportDir `
    --threads $Threads `
    --runs $Runs `
    --case-id "DEMO-2026-001"
exit $LASTEXITCODE
