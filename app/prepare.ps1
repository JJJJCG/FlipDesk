# Windows, PowerShell 7. Reuse the exact SDK inputs of this test build.
$ErrorActionPreference="Stop"
$dir=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot "..\sdk"))
New-Item -ItemType Directory -Force $dir | Out-Null
function Get-CheckedDependency([string]$file,[string]$url,[string]$hash) {
    $target=Join-Path $dir $file
    if (!(Test-Path -LiteralPath $target)) {
        & curl.exe --fail --location --retry 2 --silent --show-error --proto '=https' -o $target $url
        if($LASTEXITCODE -ne 0){throw "Download failed for $file"}
    }
    if((Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash -ne $hash) {throw "SHA-256 mismatch for $file"}
    Write-Host "OK $file"
}
Get-CheckedDependency "build-tools.zip" "https://dl.google.com/android/repository/build-tools_r35_windows.zip" "5753C679A1B90BCF6FBC9945A2CE39DFB9E74F1DF0831A1E1866AE5B594326F0"
Get-CheckedDependency "platform.zip" "https://dl.google.com/android/repository/platform-35_r02.zip" "0988CACAD01B38A18A47BAC14A0695F246BC76C1B06C0EEB8EB0DC825AB0C8E0"
Get-CheckedDependency "..\r8-8.7.18.jar" "https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.7.18/r8-8.7.18.jar" "58366F77067207C39A17D469DE7B05701D2877212A9C55201BCB0AF43E59E903"
Get-CheckedDependency "annotation.jar" "https://dl.google.com/dl/android/maven2/androidx/annotation/annotation/1.3.0/annotation-1.3.0.jar" "97DC45AFEFE3A1E421DA42B8B6E9F90491477C45FC6178203E3A5E8A05EE8553"
$libs=@{
    api="4DEF9BDE498EF8626614C2FC5DB9AF4749C86F16F6C33E3F5658D35E70BAB59B"
    aidl="33FE7191CDD69FCB66D649264F3B0C47ACB2F3D6343AFC05B98DBBFF6F221963"
    shared="4659642C9339BE0A26E9C65BB8648F7AD6D8F4A465F557993CCBC78802381635"
    provider="B0F18CD9812464EC171C53CAC93A819FE411718A3965C311F01EB4DE265381B3"
}
foreach($name in $libs.Keys) {
    Get-CheckedDependency "$name.aar" "https://repo.maven.apache.org/maven2/dev/rikka/shizuku/$name/13.1.5/$name-13.1.5.aar" $libs[$name]
    New-Item -ItemType Directory -Force "$dir\$name" | Out-Null
    tar.exe -xf "$dir\$name.aar" -C "$dir\$name" classes.jar
    if($LASTEXITCODE -ne 0){throw "Cannot extract $name"}
}
tar.exe -xf "$dir\platform.zip" -C $dir android-35/android.jar android-35/framework.aidl
if($LASTEXITCODE -ne 0){throw "Cannot extract SDK"}
tar.exe -xf "$dir\build-tools.zip" -C $dir android-15/aapt2.exe android-15/zipalign.exe android-15/lib/apksigner.jar android-15/libwinpthread-1.dll android-15/lib64/libwinpthread-1.dll android-15/aidl.exe
if($LASTEXITCODE -ne 0){throw "Cannot extract build tools"}
