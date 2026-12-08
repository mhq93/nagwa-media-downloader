$OutputFile = "codebase_dump.md"
if (Test-Path $OutputFile) { Remove-Item $OutputFile }

$RootPath = (Get-Location).Path
$Targets = @("gradle\libs.versions.toml", "app\build.gradle.kts", "app\src\main")

$Files = Get-ChildItem -Path $Targets -Recurse -File -Include *.kt,*.kts,*.toml,*.xml,*.json |
    Sort-Object FullName

$LangMap = @{
    ".kt"   = "kotlin"
    ".kts"  = "kotlin"
    ".toml" = "toml"
    ".xml"  = "xml"
    ".json" = "json"
}

$Sb = [System.Text.StringBuilder]::new()
[void]$Sb.AppendLine("# Codebase Dump")
[void]$Sb.AppendLine("")
[void]$Sb.AppendLine("## Project Directory Tree")
[void]$Sb.AppendLine("")
[void]$Sb.AppendLine('```text')

foreach ($File in $Files) {$RelativePath = $File.FullName.Substring($RootPath.Length + 1).Replace('\', '/')
    [void]$Sb.AppendLine($RelativePath)
}

[void]$Sb.AppendLine('```')
[void]$Sb.AppendLine("")

foreach ($File in $Files) {
    $RelativePath = $File.FullName.Substring($RootPath.Length + 1).Replace('\', '/')
    $Ext = $File.Extension.ToLower()
    $Lang = if ($LangMap.ContainsKey($Ext)) { $LangMap[$Ext] } else { "" }

    [void]$Sb.AppendLine("---")
    [void]$Sb.AppendLine("")
    [void]$Sb.AppendLine("## ``$RelativePath``")
    [void]$Sb.AppendLine("")
    [void]$Sb.AppendLine("````$Lang")
    [void]$Sb.AppendLine((Get-Content -Path $File.FullName -Raw).TrimEnd())
    [void]$Sb.AppendLine("````")
    [void]$Sb.AppendLine("")
}

[System.IO.File]::WriteAllText((Join-Path $RootPath $OutputFile), $Sb.ToString(), [System.Text.UTF8Encoding]::new($false))
Write-Host "✅ Codebase successfully extracted to $OutputFile" -ForegroundColor Green