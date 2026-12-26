# The IaC SDK runs Railway directly from Node. PowerShell's npm launchers alone
# cannot satisfy that lookup. Only change this PowerShell session's environment.
if ($env:OS -ne 'Windows_NT') { return }
if (Get-Command railway.exe -CommandType Application -ErrorAction SilentlyContinue) { return }

$npmRoot = npm.cmd root -g
if ($LASTEXITCODE -ne 0 -or !$npmRoot) { throw 'Cannot locate the global npm directory.' }
$bin = Join-Path $npmRoot '@railway/cli/bin'
if (!(Test-Path -LiteralPath (Join-Path $bin 'railway.exe') -PathType Leaf)) {
    throw 'railway.exe not found. Install the Railway CLI or add its native binary directory to PATH.'
}
$env:Path = $bin + [IO.Path]::PathSeparator + $env:Path
