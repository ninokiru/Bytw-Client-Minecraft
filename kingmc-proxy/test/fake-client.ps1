# Fake Minecraft client: status ping through the proxy.
$c = [System.Net.Sockets.TcpClient]::new("127.0.0.1", 25567)
$s = $c.GetStream()

# handshake frame: body = id 0x00, proto varint(769)=81 06, addr len 0x0A + "test.local", port 0x00FF, next=0x01
$addr = [System.Text.Encoding]::ASCII.GetBytes("test.local")
$body = [byte[]](0x00, 0x81, 0x06, 0x0A) + $addr + [byte[]](0x00, 0xFF, 0x01)
$frame = [byte[]](0x11) + $body
$s.Write($frame, 0, $frame.Length)

# status request
$s.Write([byte[]](0x01, 0x00), 0, 2)
Start-Sleep -Milliseconds 600

$buf = New-Object byte[] 8192
if ($s.DataAvailable) {
    $n = $s.Read($buf, 0, 8192)
    $txt = [System.Text.Encoding]::UTF8.GetString($buf, 0, $n)
    "CLIENT GOT STATUS ($n bytes): $txt"
} else {
    "CLIENT GOT NOTHING"
}

# ping request with long payload
$s.Write([byte[]](0x09, 0x01, 1, 2, 3, 4, 5, 6, 7, 8), 0, 10)
Start-Sleep -Milliseconds 400

if ($s.DataAvailable) {
    $n = $s.Read($buf, 0, 8192)
    "CLIENT GOT PONG ($n bytes)"
} else {
    "CLIENT GOT NO PONG"
}

$c.Close()
