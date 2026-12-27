# Light Horde engine add-on: install.ps1 [-Remove] [-Game <folder of Project Zomboid>]
# Copies LightHordeEngine.jar next to the game and changes the start settings in ProjectZomboid64.json. -Remove takes exactly those changes out again.
param([switch]$Remove, [string]$Game)
$ErrorActionPreference = "Stop"
$slim = "-XX:+UseG1GC", "-XX:+UseCompactObjectHeaders", "-XX:+UseStringDeduplication", "-XX:G1PeriodicGCInterval=20000", "-XX:MinHeapFreeRatio=10", "-XX:MaxHeapFreeRatio=25"
$lines = @("--add-opens=java.base/java.lang=ALL-UNNAMED", ("-Dlighthorde.server=" + ($slim -join " "))) + $slim[1..5]
$old = @("-javaagent:LightHordeEngine.jar")                    # the first version; with it the game did not start
$main = '"zombie/gameStates/MainScreenState"'; $ours = '"lighthorde/Main"'

function Find-Game {
    $steam = (Get-ItemProperty "HKCU:\Software\Valve\Steam" -ErrorAction SilentlyContinue).SteamPath
    if (-not $steam) { return $null }
    $libraries = @($steam)
    $list = Join-Path $steam "steamapps\libraryfolders.vdf"
    if (Test-Path -LiteralPath $list) { $libraries += [regex]::Matches([IO.File]::ReadAllText($list), '"path"\s+"([^"]+)"') | ForEach-Object { $_.Groups[1].Value -replace '\\\\', '\' } }
    foreach ($l in $libraries) { $g = Join-Path $l "steamapps\common\ProjectZomboid"; if (Test-Path -LiteralPath (Join-Path $g "ProjectZomboid64.json")) { return $g } }
}

if (-not $Game) { $Game = Find-Game }
$file = if ($Game) { Join-Path $Game "ProjectZomboid64.json" }
if (-not $file -or -not (Test-Path -LiteralPath $file)) { Write-Host "Project Zomboid was not found. Run:  install.ps1 -Game `"X:\...\steamapps\common\ProjectZomboid`""; exit 1 }
if (Get-Process ProjectZomboid64 -ErrorAction SilentlyContinue) { Write-Host "The game is running. Close it first."; exit 1 }

$text = [IO.File]::ReadAllText($file)
# take out what an earlier install put in, then the file is as the game shipped it
if ($text.Contains("LightHordeEngine.jar")) {
    foreach ($l in $lines + $old) { $text = $text -replace ("(?m)^\t\t" + [regex]::Escape('"' + $l + '",') + "\r?\n"), "" }
    $text = $text.Replace($ours, $main) -replace ',\r?\n\t\t"LightHordeEngine\.jar"', ''
    $text = $text -replace '("10\.0\.17134"[^\]]*?)"-XX:\+UseG1GC"', '$1"-XX:+UseZGC"'
}
if (-not $Remove) {
    $eol = if ($text.Contains("`r`n")) { "`r`n" } else { "`n" }
    $first = [regex]'"vmArgs"\s*:\s*\[\r?\n'
    $jar = '"projectzomboid.jar"'
    if (-not $first.IsMatch($text) -or -not $text.Contains($main) -or -not $text.Contains($jar) -or $text -notmatch '"10\.0\.17134"[^\]]*?"-XX:\+UseZGC"') { Write-Host "ProjectZomboid64.json does not look as expected (the game may have been updated). Nothing was changed."; exit 1 }
    $text = $text -replace '("10\.0\.17134"[^\]]*?)"-XX:\+UseZGC"', '$1"-XX:+UseG1GC"'
    $text = $text.Replace($main, $ours).Replace($jar, $jar + "," + $eol + "`t`t" + '"LightHordeEngine.jar"')
    $m = $first.Match($text)
    $text = $text.Insert($m.Index + $m.Length, (($lines | ForEach-Object { "`t`t`"$_`"," + $eol }) -join ""))
    $null = $text | ConvertFrom-Json
    if (-not (Test-Path -LiteralPath "$file.before_lighthorde")) { Copy-Item -LiteralPath $file "$file.before_lighthorde" }
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot "LightHordeEngine.jar") $Game -Force
}
[IO.File]::WriteAllText($file, $text, (New-Object Text.UTF8Encoding $false))
Write-Host $(if ($Remove) { "Removed. The game starts as before. LightHordeEngine.jar in the game folder is no longer used and can be deleted." } else { "Installed in $Game" })
