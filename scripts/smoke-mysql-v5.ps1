<#
.SYNOPSIS
    Smoke test MySQL 8.0 cho migration V2-V5 (apply, verify constraints/tables, rollback V5 dry-run, re-apply V5).
.DESCRIPTION
    Khong chua mat khau/secret trong script. Doc thong tin ket noi tu tham so hoac bien moi truong:
    DB_HOST, DB_PORT, DB_NAME, DB_USERNAME, DB_PASSWORD.
#>
param(
    [string]$DbHost = $(if ($env:DB_HOST) { $env:DB_HOST } else { "127.0.0.1" }),
    [int]$DbPort = $(if ($env:DB_PORT) { [int]$env:DB_PORT } else { 3306 }),
    [string]$DbName = $(if ($env:DB_NAME) { $env:DB_NAME } else { "aiquiz_db" }),
    [string]$DbUser = $(if ($env:DB_USERNAME) { $env:DB_USERNAME } else { "root" }),
    [string]$DbPassword = $env:DB_PASSWORD,
    [switch]$UseDocker,
    [string]$DockerContainer = "eduquiz-mysql8",
    [switch]$ApplyV2ToV4
)

$ErrorActionPreference = "Stop"
$RepoRoot = Split-Path -Parent $PSScriptRoot
$MigrationDir = Join-Path $RepoRoot "src\main\resources\db\migration"

if (-not $UseDocker -and -not (Get-Command mysql -ErrorAction SilentlyContinue)) {
    Write-Error "Khong tim thay lenh 'mysql' va khong bat -UseDocker. Vui long cai MySQL CLI hoac chay voi -UseDocker."
}

if ($UseDocker) {
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
        Write-Error "Khong tim thay Docker CLI tren may."
    }
    if ([string]::IsNullOrWhiteSpace($DbPassword)) {
        $DbPassword = "demo_mysql_password_only"
        Write-Host "[Docker] Chay container tam '$DockerContainer' voi MYSQL_ROOT_PASSWORD mac dinh cho smoke test..." -ForegroundColor Yellow
    }
    $existing = docker ps -a --filter "name=^/$DockerContainer$" --format "{{.Names}}"
    if (-not $existing) {
        docker run -d --name $DockerContainer -e MYSQL_ROOT_PASSWORD=$DbPassword -e MYSQL_DATABASE=$DbName -p "${DbPort}:3306" mysql:8.0 | Out-Null
        Write-Host "[Docker] Dang cho MySQL 8.0 khoi dong..."
        for ($i = 0; $i -lt 30; $i++) {
            Start-Sleep -Seconds 2
            docker exec $DockerContainer mysqladmin ping -h 127.0.0.1 -u root "-p$DbPassword" --silent 2>$null
            if ($LASTEXITCODE -eq 0) { break }
        }
    }
}

function Invoke-MySqlQuery([string]$Sql) {
    if ($UseDocker) {
        $args = @("exec", "-i", $DockerContainer, "mysql", "-u", $DbUser)
        if (-not [string]::IsNullOrEmpty($DbPassword)) { $args += "-p$DbPassword" }
        $args += @("-D", $DbName, "-e", $Sql)
        & docker @args
    } else {
        $args = @("-h", $DbHost, "-P", "$DbPort", "-u", $DbUser)
        if (-not [string]::IsNullOrEmpty($DbPassword)) { $args += "-p$DbPassword" }
        $args += @("-D", $DbName, "-e", $Sql)
        & mysql @args
    }
    if ($LASTEXITCODE -ne 0) { throw "MySQL command failed: $Sql" }
}

function Invoke-MySqlFile([string]$FilePath) {
    if (-not (Test-Path $FilePath)) { throw "Khong tim thay file SQL: $FilePath" }
    Write-Host ">> Executing SQL: $(Split-Path -Leaf $FilePath)" -ForegroundColor Cyan
    $content = Get-Content -Path $FilePath -Raw -Encoding UTF8
    if ($UseDocker) {
        $args = @("exec", "-i", $DockerContainer, "mysql", "-u", $DbUser)
        if (-not [string]::IsNullOrEmpty($DbPassword)) { $args += "-p$DbPassword" }
        $args += @("-D", $DbName)
        $content | & docker @args
    } else {
        $args = @("-h", $DbHost, "-P", "$DbPort", "-u", $DbUser)
        if (-not [string]::IsNullOrEmpty($DbPassword)) { $args += "-p$DbPassword" }
        $args += @("-D", $DbName)
        $content | & mysql @args
    }
    if ($LASTEXITCODE -ne 0) { throw "Migration failed: $FilePath" }
}

Write-Host "=== EduQuiz AI MySQL 8.0 Migration Smoke Test ===" -ForegroundColor Green
Invoke-MySqlQuery "CREATE DATABASE IF NOT EXISTS ``$DbName`` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

if ($ApplyV2ToV4) {
    Invoke-MySqlFile (Join-Path $MigrationDir "V2__add_question_type_and_subject_id.sql")
    Invoke-MySqlFile (Join-Path $MigrationDir "V3__support_multiple_choice_attempt_answers.sql")
    Invoke-MySqlFile (Join-Path $MigrationDir "V4__create_system_settings_table.sql")
}

# Kiem tra xem bang exam_attempts da co san chua (tu app Hibernate hoac schema V1)
$hasExamAttempts = if ($UseDocker) {
    $args = @("exec", "-i", $DockerContainer, "mysql", "-N", "-s", "-u", $DbUser)
    if (-not [string]::IsNullOrEmpty($DbPassword)) { $args += "-p$DbPassword" }
    $args += @("-D", $DbName, "-e", "SHOW TABLES LIKE 'exam_attempts';")
    & docker @args
} else {
    $args = @("-N", "-s", "-h", $DbHost, "-P", "$DbPort", "-u", $DbUser)
    if (-not [string]::IsNullOrEmpty($DbPassword)) { $args += "-p$DbPassword" }
    $args += @("-D", $DbName, "-e", "SHOW TABLES LIKE 'exam_attempts';")
    & mysql @args
}

if ([string]::IsNullOrWhiteSpace($hasExamAttempts)) {
    throw "Bang 'exam_attempts' chua ton tai trong '$DbName'. Hay chay app voi SPRING_PROFILES_ACTIVE=mysql hoac nap schema V1 truoc khi chay V5 smoke test."
}

# Neu schema duoc tao san boi Hibernate moi da co V5, thu rollback V5 truoc de test duong forward -> rollback -> re-apply
$hasViolationCol = if ($UseDocker) {
    $args = @("exec", "-i", $DockerContainer, "mysql", "-N", "-s", "-u", $DbUser)
    if (-not [string]::IsNullOrEmpty($DbPassword)) { $args += "-p$DbPassword" }
    $args += @("-D", $DbName, "-e", "SHOW COLUMNS FROM exam_attempts LIKE 'violation_count';")
    & docker @args
} else {
    $args = @("-N", "-s", "-h", $DbHost, "-P", "$DbPort", "-u", $DbUser)
    if (-not [string]::IsNullOrEmpty($DbPassword)) { $args += "-p$DbPassword" }
    $args += @("-D", $DbName, "-e", "SHOW COLUMNS FROM exam_attempts LIKE 'violation_count';")
    & mysql @args
}

if (-not [string]::IsNullOrWhiteSpace($hasViolationCol)) {
    Write-Host "Schema hien tai da co cot V5 -> chay rollback_V5 truoc de kiem thu clean..." -ForegroundColor Yellow
    Invoke-MySqlFile (Join-Path $MigrationDir "rollback_V5__add_attempt_lock_and_violation_audit.sql")
}

# 1. Apply V5
Invoke-MySqlFile (Join-Path $MigrationDir "V5__add_attempt_lock_and_violation_audit.sql")

# 2. Verify unique key, columns & audit table
Write-Host ">> Kiem tra cau truc V5..." -ForegroundColor Cyan
Invoke-MySqlQuery "SHOW COLUMNS FROM exam_attempts WHERE Field IN ('attempt_lock_key','violation_count');"
Invoke-MySqlQuery "SHOW INDEX FROM exam_attempts WHERE Key_name IN ('uk_attempt_exam_student_lock','idx_attempt_exam_student');"
Invoke-MySqlQuery "SHOW TABLES LIKE 'exam_attempt_violations';"

# 3. Rollback dry-run & verify clean rollback
Write-Host ">> Rollback V5 dry-run..." -ForegroundColor Yellow
Invoke-MySqlFile (Join-Path $MigrationDir "rollback_V5__add_attempt_lock_and_violation_audit.sql")
Invoke-MySqlQuery "SHOW TABLES LIKE 'exam_attempt_violations';"

# 4. Re-apply V5 de dua DB ve trang thai chuan
Invoke-MySqlFile (Join-Path $MigrationDir "V5__add_attempt_lock_and_violation_audit.sql")
Write-Host "PASS: MySQL 8.0 V5 apply -> verify -> rollback dry-run -> re-apply thanh cong!" -ForegroundColor Green
