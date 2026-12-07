# KNOUX AI — unattended resume helper.
#
# Run by the scheduled automation `knoux-resume-on-device`. It is idempotent:
#  - tries to push any unpushed commits,
#  - if an Android device is attached, installs the staged debug + signed release
#    APKs (preserving data), keeps the screen awake, and launches the app.
#
# It never deletes data and never runs a destructive command.

$ErrorActionPreference = "SilentlyContinue"
$adb  = "D:\Android\sdk\platform-tools\adb.exe"
$repo = "K:\KNOUX-AI-Pro"
$out  = "D:\Temp\opencode\knoux_resume.log"

function Log($m) { "$([DateTime]::Now.ToString('s')) $m" | Tee-Object -FilePath $out -Append }

if (-not (Test-Path $adb)) { Log "adb missing at $adb"; return }

Set-Location $repo
$push = git push origin master 2>&1
Log ("push: " + ($push -join ' ' | Select-Object -First 1))

$devLine = (& $adb devices) | Select-String "device$" | Select-Object -First 1
if (-not $devLine) { Log "no device attached"; return }
$serial = ($devLine -split "\s+")[0]
Log "device: $serial"

$debugApk   = Join-Path $repo "dist\KNOUX-AI-1.0.0-debug.apk"
$releaseApk = Join-Path $repo "dist\KNOUX-AI-1.0.0-release-signed.apk"

if (Test-Path $debugApk)   { $r = & $adb -s $serial install -r $debugApk 2>&1;   Log ("debug install: "   + ($r -join ' ')) }
if (Test-Path $releaseApk) { $r = & $adb -s $serial install -r $releaseApk 2>&1; Log ("release install: " + ($r -join ' ')) }

& $adb -s $serial shell settings put system screen_off_timeout 1800000 | Out-Null
& $adb -s $serial shell svc power stayon true | Out-Null
& $adb -s $serial shell input keyevent KEYCODE_WAKEUP | Out-Null
& $adb -s $serial shell wm dismiss-keyguard | Out-Null
& $adb -s $serial shell am start -n com.knoux.ai.debug/com.knoux.ai.MainActivity | Out-Null
Log "launched com.knoux.ai.debug"
