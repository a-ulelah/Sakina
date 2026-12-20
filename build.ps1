$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$sdk="$env:LOCALAPPDATA\Android\Sdk"
if($env:ANDROID_HOME){$sdk=$env:ANDROID_HOME}
$bt="$sdk\build-tools\34.0.0"
$jar="$sdk\platforms\android-34\android.jar"
$build=Join-Path $env:TEMP ("Sakina-"+[guid]::NewGuid())
New-Item -ItemType Directory "$build\classes","$build\dex" | Out-Null
function CheckResult {if ($LASTEXITCODE -ne 0){throw "Build failed $LASTEXITCODE"}}
$cp=$jar

java Compile.java $cp "$build\classes" (Get-ChildItem src\*.java).FullName
CheckResult
jar cf "$build\code.jar" -C "$build\classes" .
CheckResult
& "$bt\d8.bat" --lib $jar --min-api 28 --output "$build\dex" "$build\code.jar"
CheckResult
& "$bt\aapt.exe" package -f -M AndroidManifest.xml -S res -A assets -I $jar -0 bin -F "$build\base.apk"
CheckResult
Push-Location "$build\dex"
& "$bt\aapt.exe" add "$build\base.apk" classes.dex
CheckResult
Pop-Location
& "$bt\zipalign.exe" -f 4 "$build\base.apk" "$build\aligned.apk"
CheckResult
$key="$HOME\.android\debug.keystore"
if(!(Test-Path $key)){throw 'Android debug keystore required'}
& "$bt\apksigner.bat" sign --ks $key --out "$build\Sakina.apk" "$build\aligned.apk"
CheckResult
& "$bt\apksigner.bat" verify "$build\Sakina.apk"
CheckResult
Copy-Item "$build\Sakina.apk" . -Force
Write-Output 'Verified Sakina.apk'

