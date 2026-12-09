# print the LAN IPv4 of this PC (skip loopback and 169.254 addresses)
(Get-NetIPAddress -AddressFamily IPv4 |
    Where-Object { $_.IPAddress -notmatch '^(127|169\.254)\.' })[0].IPAddress
