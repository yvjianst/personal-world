# PersonalWorld 编译脚本
# 用法: powershell -ExecutionPolicy Bypass -File build.ps1

$ErrorActionPreference = "Stop"

# 改这三行就能换环境
$ServerDir = "G:\mc\jianzhu"
$JdkDir    = "G:\tools\jdk25"
$MwJarName = "MyWorlds-2.0.2[个人世界].jar"

$Root  = Split-Path -Parent $MyInvocation.MyCommand.Path
$Out   = Join-Path $Root "build\out"
$MwApi = Join-Path $Root "build\mwapi"
$SrcFile = Join-Path $Root "src\main\java\cn\yujian\pw\PersonalWorldPlugin.java"

if (-not (Test-Path -LiteralPath $SrcFile)) { throw "找不到源码: $SrcFile" }
if (-not (Test-Path -LiteralPath "$JdkDir\bin\javac.exe")) { throw "找不到 javac: $JdkDir" }

New-Item -ItemType Directory -Force -Path $Out | Out-Null

# MyWorlds 的 jar 直接挂 classpath 会缺内部类，先解出来当 API 目录用
if (-not (Test-Path -LiteralPath (Join-Path $MwApi "com"))) {
    New-Item -ItemType Directory -Force -Path $MwApi | Out-Null
    Push-Location -LiteralPath $MwApi
    & "$JdkDir\bin\jar.exe" xf (Join-Path $ServerDir "plugins\$MwJarName")
    Pop-Location
}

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
$cp += $MwApi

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
