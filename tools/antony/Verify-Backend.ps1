param([string]$PythonExecutable = 'python')

$ErrorActionPreference = 'Stop'
$repoPath = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
Push-Location -LiteralPath $repoPath
try {
    # Ask Maven for its resolved Mockito version instead of hardcoding a local cache path.
    & ./mvnw.cmd -B -ntp dependency:build-classpath '-DincludeScope=test' '-Dmdep.outputFile=target/antony-test-classpath.txt'
    if ($LASTEXITCODE -ne 0) { throw 'Maven could not resolve the test classpath.' }
    $classpath = Get-Content -LiteralPath 'target/antony-test-classpath.txt' -Raw
    $mockitoAgent = $classpath.Trim().Split([IO.Path]::PathSeparator) |
        Where-Object { [IO.Path]::GetFileName($_) -match '^mockito-core-[0-9].*\.jar$' } |
        Select-Object -First 1
    if (!$mockitoAgent) { throw 'The Mockito agent was not found in the resolved test classpath.' }
    & ./mvnw.cmd -B -ntp "-DargLine=-javaagent:`"$mockitoAgent`"" clean verify
    if ($LASTEXITCODE -ne 0) { throw 'Backend verification failed.' }
    & $PythonExecutable -m unittest discover -s tools/antony -p 'test_*.py' -v
    if ($LASTEXITCODE -ne 0) { throw 'Local notification receiver verification failed.' }
}
finally {
    Pop-Location
}
