# Cria "Dívida de Sal.exe" na área de trabalho, apontando para este projeto (D-232).
# Só precisa rodar de novo se a pasta do projeto mudar de lugar.
param([string]$Raiz = (Resolve-Path "$PSScriptRoot\..\..").Path, [string]$Destino = [Environment]::GetFolderPath('Desktop'))
$ErrorActionPreference = 'Stop'
$cs = Join-Path $env:TEMP 'divida-de-sal-atalho.cs'
$texto = [IO.File]::ReadAllText("$PSScriptRoot\Atalho.cs").Replace('@RAIZ@', $Raiz)
[IO.File]::WriteAllText($cs, $texto, (New-Object Text.UTF8Encoding $true))
$exe = Join-Path $Destino 'Dívida de Sal.exe'
& "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /target:winexe "/out:$exe" "/win32icon:$Raiz\game-client\pacote\etrava.ico" /r:System.Windows.Forms.dll /r:System.Drawing.dll $cs
if ($LASTEXITCODE -ne 0) { throw 'O executável não compilou.' }
Remove-Item $cs
Write-Output $exe
