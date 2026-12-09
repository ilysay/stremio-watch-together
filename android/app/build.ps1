# Construit l'APK de StremioWT pour Android, sans Gradle :
# aapt2 (ressources, manifeste, classe R), javac puis d8 (code), zipalign, apksigner.
# Sortie : android\app\out\StremioWT-android.apk
# Clé : android\app\release.keystore (créée par toi, à sauvegarder : sans elle, plus de mise à jour possible).
$ErrorActionPreference = 'Stop'
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$bt = "$sdk\build-tools\34.0.0"
$jar = "$sdk\platforms\android-28\android.jar"
$here = $PSScriptRoot
$out = "$here\out"
if (Test-Path $out) { Get-ChildItem $out | Remove-Item -Recurse -Force }
New-Item -ItemType Directory -Force "$out\classes", "$out\dex", "$out\gen", "$out\res" | Out-Null

& "$bt\aapt2.exe" compile --dir "$here\res" -o "$out\res\res.zip"
if ($LASTEXITCODE) { throw 'aapt2 compile a échoué' }
& "$bt\aapt2.exe" link -o "$out\base.apk" -I $jar --manifest "$here\AndroidManifest.xml" -R "$out\res\res.zip" --java "$out\gen" --auto-add-overlay --min-sdk-version 24 --target-sdk-version 28
if ($LASTEXITCODE) { throw 'aapt2 link a échoué' }

$src = @(Get-ChildItem "$here\src", "$out\gen" -Recurse -Filter *.java | ForEach-Object { $_.FullName })
$ErrorActionPreference = 'Continue'   # javac écrit ses notes sur stderr ; seul son code de retour compte
& "$env:JAVA_HOME\bin\javac.exe" -encoding UTF-8 -source 8 -target 8 -bootclasspath "$jar;$bt\core-lambda-stubs.jar" -Xlint:-options -nowarn -d "$out\classes" @src
if ($LASTEXITCODE) { throw 'javac a échoué' }
$classes = Get-ChildItem "$out\classes" -Recurse -Filter *.class | ForEach-Object { $_.FullName }
& "$bt\d8.bat" --release --min-api 24 --lib $jar --output "$out\dex" @classes
if ($LASTEXITCODE) { throw 'd8 a échoué' }
$ErrorActionPreference = 'Stop'

Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open("$out\base.apk", 'Update')
[System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, "$out\dex\classes.dex", 'classes.dex') | Out-Null
$zip.Dispose()
& "$bt\zipalign.exe" -f 4 "$out\base.apk" "$out\aligned.apk"
if ($LASTEXITCODE) { throw 'zipalign a échoué' }

# Clé définitive (release.keystore, créée par toi avec keytool) seulement si son mot de passe est fourni par
# la variable WT_ANDROID_KEY_PASS ; sinon une clé de test locale (APK à ne jamais publier).
if ($env:WT_ANDROID_KEY_PASS) {
  $ks = "$here\release.keystore"; $pass = $env:WT_ANDROID_KEY_PASS
  if (-not (Test-Path $ks)) { throw "release.keystore introuvable : crée-la d'abord avec keytool" }
} else {
  $ks = "$here\test.keystore"; $pass = 'stremiowt-test'
  Write-Host 'Clé de TEST : cet APK ne doit pas être publié.'
}
if (-not (Test-Path $ks)) {
  $ErrorActionPreference = 'Continue'   # keytool écrit son message d'information sur stderr
  & "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -keystore $ks -storepass $pass -keypass $pass -alias stremiowt -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Stremio Watch Together' 2>&1 | Out-Null
  $ErrorActionPreference = 'Stop'
  if (-not (Test-Path $ks)) { throw 'keytool a échoué' }
}
& "$bt\apksigner.bat" sign --ks $ks --ks-pass "pass:$pass" --key-pass "pass:$pass" --out "$out\StremioWT-android.apk" "$out\aligned.apk"
if ($LASTEXITCODE) { throw 'apksigner a échoué' }
"APK : $out\StremioWT-android.apk"
