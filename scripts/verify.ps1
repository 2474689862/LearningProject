# Health check script (Windows) - verify AI Study Assistant deployment
# Usage: powershell -ExecutionPolicy Bypass -File scripts/verify.ps1 -BaseUrl http://localhost:8080/ai-study
param(
    [string]$BaseUrl = "http://localhost:8080/ai-study"
)
$ErrorActionPreference = "Stop"
$BaseUrl = $BaseUrl.TrimEnd("/")
$script:fail = 0
function Check($name, $cond, $detail) {
    if ($cond) { Write-Host "[PASS] $name" -ForegroundColor Green }
    else { Write-Host ("[FAIL] {0}  ->  {1}" -f $name, $detail) -ForegroundColor Red; $script:fail++ }
}

Write-Host ("=== AI Study Assistant deploy verify: {0} ===" -f $BaseUrl) -ForegroundColor Cyan

# 1. login page reachable
try {
    $r = Invoke-WebRequest -Uri "$BaseUrl/" -UseBasicParsing -TimeoutSec 15
    Check "login page reachable" ($r.StatusCode -eq 200 -and $r.Content -match "login|AI|") ("status=" + $r.StatusCode)
} catch { Check "login page reachable" $false $_.Exception.Message }

# 2. login success
$sess = $null
try {
    $r2 = Invoke-WebRequest -Uri "$BaseUrl/auth/login.action" -Method Post `
        -Body "username=student&password=123456" -ContentType "application/x-www-form-urlencoded" `
        -UseBasicParsing -TimeoutSec 15 -SessionVariable sess
    $j = $r2.Content | ConvertFrom-Json
    Check "student/123456 login success" ($j.code -eq 0) ("resp=" + $r2.Content)
} catch { Check "student/123456 login success" $false $_.Exception.Message }

# 3. authenticated stats
if ($sess) {
    try {
        $r3 = Invoke-WebRequest -Uri "$BaseUrl/api/stats.action" -WebSession $sess -UseBasicParsing -TimeoutSec 15
        $j3 = $r3.Content | ConvertFrom-Json
        $ok = ($j3.code -eq 0) -and ($null -ne $j3.data.totalQuestions)
        Check "authenticated stats (totalQuestions)" $ok ("resp=" + $r3.Content)
        if ($ok) { Write-Host ("       totalQuestions={0}, subjects={1}" -f $j3.data.totalQuestions, $j3.data.subjectStats.Count) }
    } catch { Check "authenticated stats" $false $_.Exception.Message }
}

# 4. unauthenticated protected endpoint blocked (business rule)
try {
    $r4 = Invoke-WebRequest -Uri "$BaseUrl/api/questions.action?page=1&size=1" -UseBasicParsing -TimeoutSec 15
    $j4 = $r4.Content | ConvertFrom-Json
    Check "unauth /api blocked (code=401)" ($j4.code -eq 401) ("resp=" + $r4.Content)
} catch { Check "unauth /api blocked (code=401)" $false $_.Exception.Message }

Write-Host ""
if ($script:fail -eq 0) {
    Write-Host "=== ALL PASSED: deployment OK ===" -ForegroundColor Green
    exit 0
} else {
    Write-Host ("=== {0} check(s) failed, see log above ===" -f $script:fail) -ForegroundColor Red
    exit 1
}
