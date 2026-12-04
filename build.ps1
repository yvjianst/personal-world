# PersonalWorld 编译脚本
# 用法: powershell -ExecutionPolicy Bypass -File build.ps1

$ErrorActionPreference = "Stop"

# 改这三行就能换环境
$ServerDir = "G:\mc\jianzhu"
$JdkDir    = "G:\tools\jdk25"
$MwJarName = (Get-ChildItem -LiteralPath (Join-Path $ServerDir "plugins") -Filter "MyWorlds-*.jar" | Select-Object -First 1).Name

$Root  = Split-Path -Parent $MyInvocation.MyCommand.Path
$Out   = Join-Path $Root "build\out"
$SrcFile = Join-Path $Root "src\main\java\cn\yujian\pw\PersonalWorldPlugin.java"

if (-not (Test-Path -LiteralPath $SrcFile)) { throw "找不到源码: $SrcFile" }
if (-not (Test-Path -LiteralPath "$JdkDir\bin\javac.exe")) { throw "找不到 javac: $JdkDir" }

New-Item -ItemType Directory -Force -Path $Out | Out-Null

$cp = @()
$cp += (Get-ChildItem -LiteralPath (Join-Path $ServerDir "libraries") -Recurse -Filter *.jar | ForEach-Object { $_.FullName })
foreach ($p in @(
    "plugins\BKCommonLib-2.0.6[插件前置].jar",
    "plugins\worldguard-bukkit-7.0.21[区域保护].jar",
    "plugins\FastAsyncWorldEdit-Paper-2.16.3[异步编辑].jar"
)) {
    $full = Join-Path $ServerDir $p
    if (Test-Path -LiteralPath $full) { $cp += $full }
}
$cp += (Join-Path $ServerDir "plugins\$MwJarName")
$cp += (Get-ChildItem -LiteralPath (Join-Path $ServerDir "plugins") -Filter "CustomWorldHeight-*.jar" | ForEach-Object { $_.FullName })

$cpString = $cp -join ";"

& "$JdkDir\bin\javac.exe" -encoding UTF-8 --release 21 -cp $cpString -d $Out $SrcFile
if ($LASTEXITCODE -ne 0) { throw "javac 失败，检查上面的报错" }

Copy-Item -LiteralPath (Join-Path $Root "src\main\resources\plugin.yml") -Destination $Out -Force
Copy-Item -LiteralPath (Join-Path $Root "src\main\resources\config.yml") -Destination $Out -Force

$jarOut = Join-Path $Root "build\PersonalWorld.jar"
if (Test-Path -LiteralPath $jarOut) { Remove-Item -LiteralPath $jarOut -Force }
& "$JdkDir\bin\jar.exe" cf $jarOut -C $Out .

Write-Host ""
Write-Host "编译完成" -ForegroundColor Green
Write-Host "class 目录: $Out"
Write-Host "成品 jar  : $jarOut"
