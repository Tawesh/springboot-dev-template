#Requires -Version 5.1
<#
.SYNOPSIS
    将模板工程重命名为业务工程（包名、artifactId、应用名、启动类）。
.DESCRIPTION
    在仓库根目录执行：
      .\scripts\init-project.ps1 -ProjectName mes-core -Package com.acme.mes
    可选参数：-GroupId、-Version、-ResetGit。
#>
param(
    [Parameter(Mandatory = $true)]
    [ValidatePattern('^[a-z][a-z0-9-]*$')]
    [string]$ProjectName,

    [Parameter(Mandatory = $true)]
    [ValidatePattern('^[a-z][a-z0-9]*(\.[a-z][a-z0-9]*)+$')]
    [string]$Package,

    [string]$GroupId,
    [string]$Version = "1.0.0",
    [switch]$ResetGit
)

$ErrorActionPreference = "Stop"

$OldPackage = "cn.veshu.template"
$OldArtifact = "springboot-dev-template"
$OldClass = "TemplateApplication"

function ConvertTo-PascalCase([string]$value) {
    $parts = $value -split '[-_]'
    $result = ""
    foreach ($part in $parts) {
        if ($part.Length -gt 0) {
            $result += $part.Substring(0, 1).ToUpper() + $part.Substring(1)
        }
    }
    return $result
}

$repoRoot = Split-Path -Parent $PSScriptRoot
if (-not (Test-Path (Join-Path $repoRoot "pom.xml"))) {
    throw "未找到 pom.xml，请在模板仓库根目录执行本脚本。"
}

if (-not $GroupId) {
    $segments = $Package -split '\.'
    if ($segments.Length -lt 2) {
        throw "无法从包名推导 groupId，请显式传入 -GroupId。"
    }
    $GroupId = ($segments[0..($segments.Length - 2)]) -join '.'
}

$NewClass = (ConvertTo-PascalCase $ProjectName) + "Application"
$PackagePath = $Package -replace '\.', '\'
$OldPackagePath = $OldPackage -replace '\.', '\'

$scriptNames = @("init-project.ps1", "init-project.sh")

Push-Location $repoRoot
try {
    # 1. 移动源码目录
    foreach ($root in @("src\main\java", "src\test\java")) {
        $oldDir = Join-Path $root $OldPackagePath
        $newDir = Join-Path $root $PackagePath
        if (Test-Path $oldDir) {
            $parent = Split-Path -Parent $newDir
            New-Item -ItemType Directory -Force -Path $parent | Out-Null
            if (Test-Path $newDir) {
                Remove-Item -Recurse -Force $newDir
            }
            Move-Item $oldDir $newDir
        }
    }

    # 2. 重命名启动类
    $mainDir = Join-Path "src\main\java" $PackagePath
    $oldClassFile = Join-Path $mainDir "$OldClass.java"
    if (Test-Path $oldClassFile) {
        Rename-Item $oldClassFile "$NewClass.java"
    }

    # 3. 批量替换文本
    $excludeDirs = @('.git', 'target', '.idea', 'node_modules', 'logs')
    $textExtensions = @('.java', '.xml', '.yml', '.yaml', '.properties', '.md', '.txt', '.sql', '.http', '.sh', '.ps1')
    $extraNames = @('Dockerfile', '.env.example', '.gitignore', '.gitattributes', '.editorconfig')
    $files = Get-ChildItem -Recurse -File | Where-Object {
        $relative = $_.FullName.Substring($repoRoot.Length + 1)
        $parts = $relative -split '[\\/]'
        $isExcludedDir = [bool]($parts | Where-Object { $excludeDirs -contains $_ })
        $isScript = $scriptNames -contains $_.Name
        (-not $isExcludedDir) -and (-not $isScript) -and
            (($textExtensions -contains $_.Extension.ToLowerInvariant()) -or ($extraNames -contains $_.Name))
    }

    $utf8 = New-Object System.Text.UTF8Encoding($false)
    foreach ($file in $files) {
        $content = [System.IO.File]::ReadAllText($file.FullName)
        $updated = $content.Replace($OldPackage, $Package).Replace($OldArtifact, $ProjectName).Replace($OldClass, $NewClass)
        if ($updated -ne $content) {
            [System.IO.File]::WriteAllText($file.FullName, $updated, $utf8)
        }
    }

    # 4. 更新 pom 元信息（保持原有格式）
    $pomPath = Join-Path $repoRoot "pom.xml"
    $xmlDoc = New-Object System.Xml.XmlDocument
    $xmlDoc.PreserveWhitespace = $true
    $xmlDoc.Load($pomPath)
    $ns = New-Object System.Xml.XmlNamespaceManager($xmlDoc.NameTable)
    $ns.AddNamespace("m", "http://maven.apache.org/POM/4.0.0")
    $xmlDoc.SelectSingleNode("/m:project/m:groupId", $ns).InnerText = $GroupId
    $xmlDoc.SelectSingleNode("/m:project/m:artifactId", $ns).InnerText = $ProjectName
    $xmlDoc.SelectSingleNode("/m:project/m:version", $ns).InnerText = $Version
    $xmlDoc.SelectSingleNode("/m:project/m:name", $ns).InnerText = $ProjectName
    $xmlDoc.SelectSingleNode("/m:project/m:description", $ns).InnerText = $ProjectName
    $settings = New-Object System.Xml.XmlWriterSettings
    $settings.Indent = $false
    $settings.Encoding = $utf8
    $writer = [System.Xml.XmlWriter]::Create($pomPath, $settings)
    try {
        $xmlDoc.Save($writer)
    }
    finally {
        $writer.Close()
    }

    # 5. 清理 Git 历史（可选）
    if ($ResetGit) {
        $gitDir = Join-Path $repoRoot ".git"
        if (Test-Path $gitDir) {
            Remove-Item -Recurse -Force $gitDir
        }
        git init -b main | Out-Null
        Write-Host "已重新初始化 Git 仓库（main 分支）。"
    }

    Write-Host ""
    Write-Host "初始化完成："
    Write-Host "  artifactId : $ProjectName"
    Write-Host "  groupId    : $GroupId"
    Write-Host "  version    : $Version"
    Write-Host "  package    : $Package"
    Write-Host "  启动类     : $NewClass"
    Write-Host ""
    Write-Host "请检查 README.md / AGENTS.md 中的项目说明，并执行 mvn verify 验证。"
}
finally {
    Pop-Location
}
