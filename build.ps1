# 手动构建「记账Keep Accounts」APK（零 Gradle 依赖）
$ErrorActionPreference = "Stop"
$root = "D:\Deepseek Harness\记账KeepAccounts"
$tc   = "D:\Deepseek Harness\.toolchain"
$jdk  = "$tc\jdk17"
$sdk  = "$tc\android-sdk"
$bt   = "$sdk\build-tools\34.0.0"
$androidJar = "$sdk\platforms\android-34\android.jar"
$build = "$root\build"

$env:PATH = "$jdk\bin;$bt;$env:PATH"
$outApk = "D:\Deepseek Harness\记账Keep Accounts.apk"

Write-Host "=== 1. 生成图标 ==="
& powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$root\gen_icon.ps1"

Write-Host "=== 2. aapt2 compile ==="
Remove-Item -Recurse -Force $build -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path "$build\gen", "$build\classes", "$build\dex" | Out-Null
Push-Location $root
& aapt2.exe compile --dir res -o "$build\compiled.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

Write-Host "=== 3. aapt2 link ==="
& aapt2.exe link -o "$build\base.apk" -I $androidJar --manifest AndroidManifest.xml -R "$build\compiled.zip" --java "$build\gen" --auto-add-overlay
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

Write-Host "=== 4. javac ==="
$javaFiles = Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName }
$javaFiles += "$build\gen\com\keep\accounts\R.java"
& javac.exe -encoding UTF-8 --release 8 -classpath $androidJar -d "$build\classes" $javaFiles
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

Write-Host "=== 5. jar classes ==="
Push-Location "$build\classes"
& jar.exe cf "$build\classes.jar" .
if ($LASTEXITCODE -ne 0) { throw "jar failed" }
Pop-Location

Write-Host "=== 6. d8 dex ==="
& java.exe -cp "$bt\lib\d8.jar" com.android.tools.r8.D8 --release --lib $androidJar --min-api 26 --output "$build\dex" "$build\classes.jar"
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

Write-Host "=== 7. 打包 classes.dex 进 apk ==="
Push-Location "$build\dex"
& jar.exe uf "$build\base.apk" classes.dex
if ($LASTEXITCODE -ne 0) { throw "jar uf failed" }
Pop-Location

Write-Host "=== 8. zipalign ==="
& zipalign.exe -f 4 "$build\base.apk" "$build\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

# 签名密钥位于仓库外 D:\Deepseek Harness\keystore.jks（keep123 仅为本地 debug 签名口令，密钥文件不随仓库发布）
Write-Host "=== 9. 签名 ==="
$ks = "D:\Deepseek Harness\keystore.jks"
if (-not (Test-Path $ks)) {
    & keytool.exe -genkeypair -keystore $ks -alias keep -keyalg RSA -keysize 2048 -validity 10000 -storepass keep123 -keypass keep123 -dname "CN=KeepAccounts, OU=Keep, O=Keep, C=CN"
}
& apksigner.bat sign --ks $ks --ks-pass pass:keep123 --key-pass pass:keep123 --out $outApk "$build\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "apksigner failed" }

Write-Host "=== 10. 验证 ==="
& apksigner.bat verify --print-certs $outApk
if ($LASTEXITCODE -ne 0) { throw "verify failed" }
Write-Host "BUILD OK: $outApk size=$((Get-Item $outApk).Length)"
Pop-Location
