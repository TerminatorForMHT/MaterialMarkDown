$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$javaHome = Join-Path $projectRoot ".tooling\jdk-extract\jdk-17.0.21.1+2"
if (-not (Test-Path (Join-Path $javaHome "bin\java.exe"))) {
    throw "未找到项目内 JDK：$javaHome"
}
$env:JAVA_HOME = $javaHome
$env:ANDROID_HOME = Join-Path $projectRoot ".tooling\android-sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:PATH = "$javaHome\bin;$env:ANDROID_HOME\platform-tools;$env:PATH"
& (Join-Path $projectRoot "gradlew.bat") @args
exit $LASTEXITCODE
