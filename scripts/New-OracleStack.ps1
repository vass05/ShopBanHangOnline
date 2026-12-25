param([string]$PublicKeyPath = (Join-Path $HOME '.ssh/helishop_oci.pub'))
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$key = [IO.File]::ReadAllText((Resolve-Path -LiteralPath $PublicKeyPath)).Trim()
if ($key -notmatch '\Assh-ed25519 [A-Za-z0-9+/=]+( [^\r\n]+)?\z') { throw 'Expected an Ed25519 PUBLIC key.' }
Add-Type -AssemblyName System.IO.Compression.FileSystem
$out = Join-Path $root '.integration/oci'
[IO.Directory]::CreateDirectory($out) | Out-Null
$zip = Join-Path $out 'helishop-oci.zip'
$temp = Join-Path $out ("stack-" + [guid]::NewGuid() + ".zip")
$archive = [IO.Compression.ZipFile]::Open($temp, 'Create')
try {
    $files = [ordered]@{
        'main.tf' = [IO.File]::ReadAllText((Join-Path $root 'deploy/oci/main.tf'))
        'cloud-init.yaml' = [IO.File]::ReadAllText((Join-Path $root 'deploy/oci/cloud-init.yaml'))
        'helishop_oci.pub' = $key
    }
    foreach ($name in $files.Keys) {
        $writer = [IO.StreamWriter]::new($archive.CreateEntry($name).Open(), [Text.UTF8Encoding]::new($false))
        try { $writer.Write($files[$name].Replace("`r`n", "`n")) } finally { $writer.Dispose() }
    }
} finally { $archive.Dispose() }
Move-Item -LiteralPath $temp -Destination $zip -Force
Write-Output $zip
