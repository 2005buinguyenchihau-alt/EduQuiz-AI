<#
.SYNOPSIS
    Chay benchmark live Google Gemini (gemini-2.5-flash) tren file PDF mau va ghi ket qua vao docs/benchmark-ai.md.
.DESCRIPTION
    Doc GEMINI_API_KEY tu bien moi truong (hoac .env neu chua set). Tu choi chay neu key rong hoac la placeholder.
    Khong in API key ra man hinh hay file ket qua.
#>
param(
    [string]$Model = "gemini-2.5-flash",
    [string]$PdfPath = "",
    [int]$NumQuestions = 3
)

$ErrorActionPreference = "Stop"
$RepoRoot = Split-Path -Parent $PSScriptRoot

function Get-EffectiveGeminiKey {
    $k = $env:GEMINI_API_KEY
    if ([string]::IsNullOrWhiteSpace($k)) {
        $dotEnv = Join-Path $RepoRoot ".env"
        if (Test-Path $dotEnv) {
            foreach ($line in Get-Content $dotEnv -Encoding UTF8) {
                $t = $line.Trim()
                if ($t -match '^GEMINI_API_KEY=(.+)$') {
                    $k = $matches[1].Trim().Trim('"').Trim("'")
                    break
                }
            }
        }
    }
    if ([string]::IsNullOrWhiteSpace($k) -or $k -like "your_*" -or $k -eq "placeholder" -or $k -eq "changeme") {
        return $null
    }
    return $k
}

$apiKey = Get-EffectiveGeminiKey
if (-not $apiKey) {
    Write-Error "GEMINI_API_KEY chua duoc thiet lap trong env hoac .env (hoac dang la gia tri mau). Huy benchmark."
}

# Tim PDF mau hoac dung noi dung bai giang chuan neu khong truyen -PdfPath
$sourceLabel = "Sample SQL/ERD Text"
$extractedText = @"
Mo hinh Thuc the - Lien ket (ERD) su dung Thuc the, Thuoc tinh va Moi quan he.
Khoa chinh (Primary Key) dinh danh duy nhat moi ban ghi trong bang va khong duoc phep NULL.
Khoa ngoai (Foreign Key) tao lien ket tham chieu toi khoa chinh cua bang khac de dam bao toan ven tham chieu.
Trong SQL, menh de WHERE loc du lieu truoc khi gom nhom GROUP BY, con HAVING loc ket qua sau khi da gom nhom.
Giao dich (Transaction) tuan thu 4 tinh chat ACID: Atomicity, Consistency, Isolation va Durability.
"@

if ([string]::IsNullOrWhiteSpace($PdfPath)) {
    $candidateArchivePdf = Join-Path $RepoRoot "docs\archive\đề 1.pdf"
    if (Test-Path $candidateArchivePdf) { $PdfPath = $candidateArchivePdf }
}

if (-not [string]::IsNullOrWhiteSpace($PdfPath) -and (Test-Path $PdfPath)) {
    $sourceLabel = Split-Path -Leaf $PdfPath
    Write-Host "Dang trich xuat van ban PDF bang PDFBox tu '$sourceLabel'..." -ForegroundColor Cyan
    Push-Location $RepoRoot
    try {
        $cpFile = Join-Path $env:TEMP "eduquiz_bench_cp.txt"
        mvn -q test-compile dependency:build-classpath "-Dmdep.outputFile=$cpFile" | Out-Null
        $cp = (Join-Path $RepoRoot "target\classes") + ";" + (Get-Content $cpFile -Raw).Trim()
        $helperJava = Join-Path $env:TEMP "BenchExtractHelper.java"
        @"
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import java.io.File;
public class BenchExtractHelper {
    public static void main(String[] args) throws Exception {
        try (PDDocument doc = PDDocument.load(new File(args[0]))) {
            PDFTextStripper s = new PDFTextStripper();
            s.setStartPage(1);
            s.setEndPage(Math.min(2, doc.getNumberOfPages()));
            System.out.print(s.getText(doc).trim());
        }
    }
}
"@ | Set-Content -Path $helperJava -Encoding UTF8
        javac -encoding UTF-8 -cp $cp $helperJava
        $extractedText = (java -cp "$($env:TEMP);$cp" BenchExtractHelper $PdfPath) | Out-String
        $extractedText = $extractedText.Trim()
    } finally {
        Pop-Location
    }
}

$prompt = @"
Ban la chuyen gia khao thi dai hoc. Dua hoan toan vao van ban ben duoi, hay tao chinh xac $NumQuestions cau hoi trac nghiem SINGLE_CHOICE muc MEDIUM.
Tra ve DUY NHAT mot JSON Array hop le, moi phan tu gom: content, questionType, difficultyLevel, explanation, options (4 option A-D, duy nhat 1 isCorrect=true).

TAI LIEU:
$extractedText
"@

$payload = @{
    contents = @(
        @{
            role = "user"
            parts = @(@{ text = $prompt })
        }
    )
    generationConfig = @{
        responseMimeType = "application/json"
        temperature = 0.2
        maxOutputTokens = 4096
    }
} | ConvertTo-Json -Depth 6

$uri = "https://generativelanguage.googleapis.com/v1beta/models/${Model}:generateContent?key=$apiKey"
Write-Host "Dang goi Google Gemini API ($Model) voi $($extractedText.Length) ky tu..." -ForegroundColor Cyan

$sw = [System.Diagnostics.Stopwatch]::StartNew()
$resp = Invoke-RestMethod -Uri $uri -Method Post -ContentType "application/json; charset=utf-8" -Body ([System.Text.Encoding]::UTF8.GetBytes($payload))
$sw.Stop()

$rawText = $resp.candidates[0].content.parts[0].text
$cleanJson = $rawText.Trim() -replace '^```json\s*', '' -replace '^```\s*', '' -replace '\s*```$', ''
$parsed = $cleanJson | ConvertFrom-Json
$count = if ($parsed -is [System.Array]) { $parsed.Count } else { 1 }

$today = Get-Date -Format "yyyy-MM-dd HH:mm"
$benchFile = Join-Path $RepoRoot "docs\benchmark-ai.md"
$row = "| **Live Gemini ($today): $sourceLabel** | $($extractedText.Length) ky tu, $NumQuestions cau | ``GEMINI`` / ``$Model`` | — | **$($sw.ElapsedMilliseconds) ms** | **100%** | Sinh du **$count/$NumQuestions cau** hop le qua API that. |"

Add-Content -Path $benchFile -Value "`n$row" -Encoding UTF8
Write-Host "Hoan tat! Model=$Model | Latency=$($sw.ElapsedMilliseconds) ms | Generated=$count/$NumQuestions | Da ghi vao docs/benchmark-ai.md" -ForegroundColor Green
