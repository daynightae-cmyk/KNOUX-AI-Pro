# KNOUX AI — unattended resume + visual gate helper.
#
# Run by the scheduled automation `knoux-resume-on-device` every 20 minutes. It is
# idempotent and never destructive:
#   1. pushes any unpushed commits,
#   2. if an Android device is attached: installs the staged debug + signed release
#      APKs (preserving data), keeps the screen awake,
#   3. captures the runtime route matrix into qa-evidence/visual_gate_auto/ and,
#      only if the captures changed, commits and pushes them as evidence.

$ErrorActionPreference = "SilentlyContinue"
$adb  = "D:\Android\sdk\platform-tools\adb.exe"
$repo = "K:\KNOUX-AI-Pro"
$log  = "D:\Temp\opencode\knoux_resume.log"
$shotDir = Join-Path $repo "qa-evidence\visual_gate_auto"

function Log($m) { "$([DateTime]::Now.ToString('s')) $m" | Tee-Object -FilePath $log -Append }

if (-not (Test-Path $adb)) { Log "adb missing"; return }
Set-Location $repo
Log ("push: " + ((git push origin master 2>&1) -join ' '))

$devLine = (& $adb devices) | Select-String "device$" | Select-Object -First 1
if (-not $devLine) { Log "no device attached"; return }
$serial = ($devLine -split "\s+")[0]
Log "device: $serial"

# 1) install staged artefacts (data preserved)
foreach ($apk in @("dist\KNOUX-AI-1.0.0-debug.apk", "dist\KNOUX-AI-1.0.0-release-signed.apk")) {
    $p = Join-Path $repo $apk
    if (Test-Path $p) { Log ($apk + ": " + ((& $adb -s $serial install -r $p 2>&1) -join ' ')) }
}

& $adb -s $serial shell settings put system screen_off_timeout 1800000 | Out-Null
& $adb -s $serial shell svc power stayon true | Out-Null

# 2) capture the route matrix
New-Item -ItemType Directory -Force -Path $shotDir | Out-Null
$routes = @(
  "home","deepscan","smartclean","storage","privacy","battery","duplicates","residue",
  "appmanager","ai","reports","google-storage","microsoft-storage","cloud-cleaner",
  "backup-restore","developer-studio","duplicate-group","privacy-risk","deep-scan-summary",
  "performance-report","residue-item","storage-breakdown","bat-readings","ai-recommendations",
  "pro","settings"
)
$i = 0
foreach ($route in $routes) {
    $i++
    & $adb -s $serial shell input keyevent KEYCODE_WAKEUP | Out-Null
    & $adb -s $serial shell wm dismiss-keyguard | Out-Null
    & $adb -s $serial shell am force-stop com.knoux.ai.debug | Out-Null
    & $adb -s $serial shell am start -n com.knoux.ai.debug/com.knoux.ai.MainActivity --es route $route 2>&1 | Out-Null
    Start-Sleep -Seconds 5
    $name = "{0:d2}-{1}.png" -f $i, $route
    & $adb -s $serial exec-out screencap -p > (Join-Path $shotDir $name)
}
Log ("captured " + $routes.Count + " routes")

# 3) commit evidence only if it changed
git add qa-evidence/visual_gate_auto 2>&1 | Out-Null
$status = git status --porcelain qa-evidence/visual_gate_auto
if ($status) {
    git commit -q -m "evidence: runtime visual gate capture ($serial)"
    Log ("committed: " + ((git push origin master 2>&1) -join ' '))
} else {
    Log "no visual-gate changes"
}
