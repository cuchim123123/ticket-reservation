param(
    [Parameter(Mandatory = $true)][string] $PlantUmlJar
)
$ErrorActionPreference = 'Stop'
$jar = (Resolve-Path -LiteralPath $PlantUmlJar).Path
$outDir = Join-Path $PSScriptRoot 'rendered'
New-Item -ItemType Directory -Force $outDir | Out-Null
$env:GRAPHVIZ_DOT = (Get-Command dot.exe).Source
& java '-Dfile.encoding=UTF-8' -jar $jar -charset UTF-8 -tsvg -nometadata -o $outDir (Join-Path $PSScriptRoot '*.puml')
if ($LASTEXITCODE -ne 0) { throw 'PlantUML render failed.' }
foreach ($graph in Get-ChildItem -LiteralPath $PSScriptRoot -Filter '*.dot') {
    & dot -Tsvg $graph.FullName -o (Join-Path $outDir ($graph.BaseName + '.svg'))
    if ($LASTEXITCODE -ne 0) { throw "Graphviz render failed for $($graph.Name)." }
}
foreach ($source in Get-ChildItem -LiteralPath $PSScriptRoot | Where-Object Extension -in '.puml', '.dot') {
    $render = Join-Path $outDir ($source.BaseName + '.svg')
    [xml]$document = Get-Content -Raw -Encoding UTF8 -LiteralPath $render
    if ($document.DocumentElement.LocalName -ne 'svg') { throw "Invalid SVG for $($source.Name)." }
}
Write-Output "Rendered and parsed the SVG for each source in $PSScriptRoot."
