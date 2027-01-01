# Fake Minecraft status-phase upstream for loopback smoke testing.
$l = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Loopback, 25566)
$l.Start()
$c = $l.AcceptTcpClient()
$s = $c.GetStream()
$buf = New-Object byte[] 4096

# read handshake + status request (client sends both back to back)
$null = $s.Read($buf, 0, 4096)
$null = $s.Read($buf, 0, 4096)

$json = '{"version":{"name":"1.21.4","protocol":769},"description":{"text":"fake"}}'
$jb = [System.Text.Encoding]::UTF8.GetBytes($json)
$jl = $jb.Length

$body = New-Object System.Collections.Generic.List[byte]
$body.Add(0x00)
if ($jl -lt 128) { $body.Add([byte]$jl) } else { $body.Add([byte](($jl -band 0x7F) -bor 0x80)); $body.Add([byte]($jl -shr 7)) }
$body.AddRange($jb)

$frame = New-Object System.Collections.Generic.List[byte]
$bl = $body.Count
if ($bl -lt 128) { $frame.Add([byte]$bl) } else { $frame.Add([byte](($bl -band 0x7F) -bor 0x80)); $frame.Add([byte]($bl -shr 7)) }
$frame.AddRange($body)
$s.Write($frame.ToArray(), 0, $frame.Count)
$s.Flush()

# read ping, reply pong
$null = $s.Read($buf, 0, 4096)
$pong = [byte[]](0x09, 0x01, 1, 2, 3, 4, 5, 6, 7, 8)
$s.Write($pong, 0, 10)
$s.Flush()
Start-Sleep -Milliseconds 400

$c.Close()
$l.Stop()
"DONE"
