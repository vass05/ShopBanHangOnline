[CmdletBinding()]
param(
    [Parameter(Mandatory)][ipaddress]$Server,
    [Parameter(Mandatory)][ValidatePattern('^([a-z0-9][a-z0-9-]*\.)+[a-z]{2,63}$')][string]$Domain,
    [string]$IdentityFile = (Join-Path $HOME '.ssh/helishop_oci'),
    [switch]$EnableAutoUpdate,
    [switch]$Initialize
)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$domain = $Domain.ToLowerInvariant()
if ($Server.AddressFamily -ne 'InterNetwork' -or $domain -match '[^a-z0-9.-]') { throw 'Expected an IPv4 address and hostname.' }
$dns = @([Net.Dns]::GetHostAddresses($domain) | ForEach-Object { $_.IPAddressToString })
if ($dns.Count -ne 1 -or $dns[0] -ne $Server.IPAddressToString) { throw 'Point the hostname directly to this VM before deploying.' }
$remote = "ubuntu@$($Server.IPAddressToString)"
$opts = @('-o','BatchMode=yes','-o','IdentitiesOnly=yes','-o','StrictHostKeyChecking=yes','-i',$IdentityFile)
function Invoke-StagingCommand([string] $Command) {
    & ssh.exe @opts $remote $Command
    if ($LASTEXITCODE) { throw 'SSH command failed.' }
}
$ref = git -C $root rev-parse --verify HEAD
if ($LASTEXITCODE -or $ref -notmatch '^[0-9a-f]{40}$') { throw 'Expected a committed release.' }
$dir = Join-Path $root '.integration/oci'
[IO.Directory]::CreateDirectory($dir) | Out-Null
$archive = Join-Path $dir "$ref.tar.gz"
git -C $root archive --format=tar.gz "--output=$archive" $ref -- backend frontend deploy/oci docker-compose.production.yml
if ($LASTEXITCODE) { throw 'Could not package the release.' }
Invoke-StagingCommand 'set -eu; cloud-init status --wait; docker compose version; umask 077; mkdir -p helishop-staging/releases'
$base = "cd helishop-staging && "
& scp.exe @opts $archive "${remote}:helishop-staging/$ref.tar.gz"
if ($LASTEXITCODE) { throw 'Could not upload the release.' }
Invoke-StagingCommand ($base + "umask 077 && mkdir -p releases/$ref && tar -xzf $ref.tar.gz -C releases/$ref && rm $ref.tar.gz")
if ($Initialize) {
    # Only send the two SMTP values through verified SSH. Never place secrets in arguments.
    $mail = [IO.File]::ReadAllText((Join-Path $root '.env.gmail.local'))
    $sender = [regex]::Match($mail, '(?m)^SMTP_USERNAME=([a-zA-Z0-9.]+@gmail\.com)\r?$').Groups[1].Value
    $password = [regex]::Match($mail, '(?m)^SMTP_PASSWORD=([a-zA-Z0-9]{16})\r?$').Groups[1].Value
    if (!$sender -or !$password) { throw 'Check Gmail SMTP credentials locally.' }
    @($sender,$password) | & ssh.exe @opts $remote ($base + "bash releases/$ref/deploy/oci/init.sh $domain")
    if ($LASTEXITCODE) { throw 'Initialization failed. For updates omit -Initialize.' }
}
Invoke-StagingCommand ($base + "grep -Fxq 'SITE_DOMAIN=$domain' .env.staging && bash releases/$ref/deploy/oci/release.sh deploy $ref")
& curl.exe -fsS --retry 6 --retry-delay 5 --retry-all-errors --max-time 15 -o NUL "https://$domain/api/v1/categories/tree"
if ($LASTEXITCODE) { throw 'Check public DNS, TLS certificate issuance and the web ports.' }
& curl.exe -fsS --max-time 15 -o NUL "https://$domain/register"
if ($LASTEXITCODE) { throw 'Registration page unavailable.' }
if ($EnableAutoUpdate) { Invoke-StagingCommand ($base + "bash releases/$ref/deploy/oci/schedule.sh") }
Write-Output "Verified https://$domain/register"
