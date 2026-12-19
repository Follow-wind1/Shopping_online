# Prefer the IPv4 address on the active default-route adapter. This is usually
# the Wi-Fi or phone-hotspot interface that the phone can reach.
$addresses = @(Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
    Where-Object { $_.IPAddress -notmatch '^(127|169\.254)\.' })
$routes = @(Get-NetRoute -AddressFamily IPv4 -DestinationPrefix '0.0.0.0/0' -ErrorAction SilentlyContinue |
    Sort-Object RouteMetric)
foreach ($route in $routes) {
    $candidate = $addresses | Where-Object { $_.InterfaceIndex -eq $route.InterfaceIndex } | Select-Object -First 1
    if ($candidate) {
        Write-Output $candidate.IPAddress
        exit 0
    }
}

# Fall back to a physical network adapter when Windows has no default route.
$physicalIndexes = @(Get-NetAdapter -Physical -ErrorAction SilentlyContinue |
    Where-Object Status -eq 'Up' | Select-Object -ExpandProperty ifIndex)
$fallback = $addresses |
    Where-Object { $physicalIndexes -contains $_.InterfaceIndex } |
    Select-Object -First 1
if ($fallback) {
    Write-Output $fallback.IPAddress
    exit 0
}

exit 1
