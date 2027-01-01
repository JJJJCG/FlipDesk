param(
    [string]$JdkBin = "$env:JAVA_HOME\bin",
    [string]$BuildRoot = "$PSScriptRoot\test-build"
)
$ErrorActionPreference = "Stop"
Set-StrictMode -Version Latest
$src = Join-Path $PSScriptRoot 'app\java\cn\flipdesk\wired'
$tests = Join-Path $PSScriptRoot 'app\tests'
$classes = Join-Path $BuildRoot ([Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $classes -Force | Out-Null

& "$JdkBin\javac.exe" -encoding UTF-8 -Xlint:-options --release 8 -d $classes "$src\PadGestures.java" "$src\PointerTuning.java" "$src\RenderSize.java" "$tests\PadGesturesTest.java" "$tests\RenderSizeTest.java" "$tests\PointerTuningTest.java"
if ($LASTEXITCODE -ne 0) {throw "Java compilation failed"}
foreach ($test in 'PadGesturesTest','RenderSizeTest','PointerTuningTest') {
    & "$JdkBin\java.exe" -cp $classes "cn.flipdesk.wired.$test"
    if ($LASTEXITCODE -ne 0) {throw "$test failed"}
}
