# RCON 小客户端（被调用方用 Invoke-Expression 执行，所以不写 param 块）。
# 用法：
#   $Commands = @('list', 'say hi')
#   (Get-Content .\tools\rcon.ps1 -Raw) | Invoke-Expression
# 可选变量：$RconHost（默认 127.0.0.1）、$RconPort（默认 25575）、$RconPassword（默认 fca）

if (-not (Get-Variable -Name RconHost -ErrorAction SilentlyContinue)) { $RconHost = '127.0.0.1' }
if (-not (Get-Variable -Name RconPort -ErrorAction SilentlyContinue)) { $RconPort = 25575 }
if (-not (Get-Variable -Name RconPassword -ErrorAction SilentlyContinue)) { $RconPassword = 'fca' }
if (-not (Get-Variable -Name RconQuiet -ErrorAction SilentlyContinue)) { $RconQuiet = $false }

$ErrorActionPreference = 'Stop'

$rconClient = New-Object System.Net.Sockets.TcpClient
$rconClient.Connect($RconHost, $RconPort)
$rconStream = $rconClient.GetStream()
$rconStream.ReadTimeout = 5000

function Read-RconExact([int]$n) {
    $buf = New-Object byte[] $n
    $off = 0
    while ($off -lt $n) {
        $r = $rconStream.Read($buf, $off, $n - $off)
        if ($r -le 0) { throw 'rcon stream closed' }
        $off += $r
    }
    return , $buf
}

function Send-RconPacket([int]$id, [int]$type, [string]$body) {
    $b = [System.Text.Encoding]::UTF8.GetBytes($body)
    $len = 4 + 4 + $b.Length + 2
    $ms = New-Object System.IO.MemoryStream
    $bw = New-Object System.IO.BinaryWriter($ms)
    $bw.Write([int]$len)
    $bw.Write([int]$id)
    $bw.Write([int]$type)
    $bw.Write($b)
    $bw.Write([byte]0)
    $bw.Write([byte]0)
    $bw.Flush()
    $bytes = $ms.ToArray()
    $rconStream.Write($bytes, 0, $bytes.Length)
    $rconStream.Flush()
}

function Read-RconPacket {
    $lenBytes = Read-RconExact 4
    $len = [BitConverter]::ToInt32($lenBytes, 0)
    $data = Read-RconExact $len
    $id = [BitConverter]::ToInt32($data, 0)
    $type = [BitConverter]::ToInt32($data, 4)
    $body = [System.Text.Encoding]::UTF8.GetString($data, 8, $len - 10)
    return [pscustomobject]@{ id = $id; type = $type; body = $body }
}

Send-RconPacket 1 3 $RconPassword
$auth = Read-RconPacket
if ($auth.id -eq -1) { Write-Output 'AUTH FAILED'; $rconClient.Close(); return }

foreach ($c in $Commands) {
    Send-RconPacket 2 2 $c
    $sb = New-Object System.Text.StringBuilder
    $deadline = (Get-Date).AddSeconds(8)
    while ((Get-Date) -lt $deadline) {
        try { $p = Read-RconPacket } catch { break }
        if ($p.id -ne 2) { break }
        [void]$sb.Append($p.body)
        if ($p.type -eq 2) { break }
    }
    $out = $sb.ToString()
    if ($out -or -not $RconQuiet) { Write-Output ("$ " + $c) }
    if ($out) { Write-Output $out }
}

$rconClient.Close()
