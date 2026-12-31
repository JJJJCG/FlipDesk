param([string]$JdkBin = "$env:JAVA_HOME\bin", [string]$ToolDir = "$PSScriptRoot\..\sdk",
      [string]$BuildRoot = "$PSScriptRoot\..\local-build")
$ErrorActionPreference="Stop"
Set-StrictMode -Version Latest
function Test-ExitStatus { if($LASTEXITCODE -ne 0) { throw "Build tool failed ($LASTEXITCODE)" } }
$bt="$ToolDir\android-15"
$android="$ToolDir\android-35\android.jar"
$deps = @('api','provider','aidl','shared') | ForEach-Object { "$ToolDir\$_\classes.jar" }
$cp=(@($android,"$ToolDir\annotation.jar") + $deps) -join ';'
$b=Join-Path $BuildRoot ([Guid]::NewGuid().ToString("N"))
foreach ($folder in "gen","classes","dex","assets"){ New-Item -ItemType Directory -Path "$b\$folder" -Force | Out-Null }
Copy-Item -LiteralPath "$PSScriptRoot\Shizuku-LICENSE.txt" -Destination "$b\assets"
& "$bt\aidl.exe" --lang=java -I"$PSScriptRoot\aidl" -p"$ToolDir\android-35\framework.aidl" -o"$b\gen" "$PSScriptRoot\aidl\cn\flipdesk\wired\IDesk.aidl"
Test-ExitStatus
& "$bt\aapt2.exe" compile --dir "$PSScriptRoot\res" -o "$b\res.zip"
Test-ExitStatus
& "$bt\aapt2.exe" link -I $android --manifest "$PSScriptRoot\AndroidManifest.xml" --java "$b\gen" -A "$b\assets" -o "$b\base.apk" "$b\res.zip"
Test-ExitStatus
$sources=(Get-ChildItem "$PSScriptRoot\java","$b\gen" -Recurse -Filter *.java).FullName
& "$JdkBin\javac.exe" "-J-Duser.language=en" -Xlint:-options -encoding UTF-8 --release 8 -cp $cp -d "$b\classes" $sources
Test-ExitStatus
$classes=(Get-ChildItem "$b\classes" -Recurse -Filter *.class).FullName
& "$JdkBin\java.exe" -cp "$ToolDir\..\r8-8.7.18.jar" com.android.tools.r8.D8 --min-api 33 --release --lib $android --classpath "$ToolDir\annotation.jar" --output "$b\dex" $classes $deps
Test-ExitStatus
Add-Type -AssemblyName System.IO.Compression.FileSystem
$z=[IO.Compression.ZipFile]::Open("$b\base.apk",[IO.Compression.ZipArchiveMode]::Update)
try {
    foreach($d in (Get-ChildItem "$b\dex" -Filter *.dex)) {
        [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($z,$d.FullName,$d.Name,[IO.Compression.CompressionLevel]::NoCompression) | Out-Null
    }
} finally { $z.Dispose() }
& "$bt\zipalign.exe" -f 4 "$b\base.apk" "$b\aligned.apk"
Test-ExitStatus
$key="$BuildRoot\flipdesk-signing.p12"
$pass="$BuildRoot\signing.pass"
if (!(Test-Path $key)) {
    $bytes=New-Object byte[] 32
    $rng=[Security.Cryptography.RandomNumberGenerator]::Create()
    try{$rng.GetBytes($bytes)}finally{$rng.Dispose()}
    [IO.File]::WriteAllText($pass,[Convert]::ToBase64String($bytes),[Text.Encoding]::ASCII)
    & "$JdkBin\keytool.exe" -genkeypair -keystore $key -storetype PKCS12 -alias flipdesk -keyalg RSA -keysize 3072 -validity 10950 -dname "CN=FlipDesk Local Test" -storepass:file $pass -keypass:file $pass
    Test-ExitStatus
}
$apk="$b\FlipDesk.apk"
& "$JdkBin\java.exe" -jar "$bt\lib\apksigner.jar" sign --ks $key --ks-pass "file:$pass" --ks-key-alias flipdesk --v4-signing-enabled false --out $apk "$b\aligned.apk"
Test-ExitStatus
& "$JdkBin\java.exe" -jar "$bt\lib\apksigner.jar" verify --verbose --print-certs $apk
Test-ExitStatus
& "$bt\zipalign.exe" -c 4 $apk
Test-ExitStatus
Copy-Item -LiteralPath $apk -Destination "$BuildRoot\FlipDesk.apk" -Force
Write-Output "Built $apk"
