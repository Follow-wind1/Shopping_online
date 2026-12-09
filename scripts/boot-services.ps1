$ErrorActionPreference = 'Stop'
$Root = 'C:\Users\snow\Desktop\soft_ject\work'
$Java = 'D:\JavaNew\bin\java.exe'
$LogDir = Join-Path $Root 'logs'
$RunDir = Join-Path $Root '.run'
New-Item -ItemType Directory -Force -Path $LogDir, $RunDir | Out-Null

$services = @(
    @{ Name = 'gateway';           Jar = 'gateway/build/libs/gateway-0.1.0.jar' },
    @{ Name = 'user-service';      Jar = 'user-service/build/libs/user-service-0.1.0.jar' },
    @{ Name = 'product-service';   Jar = 'product-service/build/libs/product-service-0.1.0.jar' },
    @{ Name = 'order-service';     Jar = 'order-service/build/libs/order-service-0.1.0.jar' },
    @{ Name = 'payment-service';   Jar = 'payment-service/build/libs/payment-service-0.1.0.jar' },
    @{ Name = 'logistics-service'; Jar = 'logistics-service/build/libs/logistics-service-0.1.0.jar' },
    @{ Name = 'aftersale-service'; Jar = 'aftersale-service/build/libs/aftersale-service-0.1.0.jar' },
    @{ Name = 'chat-service';      Jar = 'chat-service/build/libs/chat-service-0.1.0.jar' }
)
$ports = @{ 'gateway' = 8080; 'user-service' = 8081; 'product-service' = 8082; 'order-service' = 8083;
            'payment-service' = 8084; 'logistics-service' = 8085; 'aftersale-service' = 8086; 'chat-service' = 8087 }

$pidFile = Join-Path $RunDir 'pids.txt'
Set-Content -Path $pidFile -Value '' -Encoding ASCII

foreach ($s in $services) {
    $port = $ports[$s.Name]
    $jar = Join-Path $Root $s.Jar
    $out = Join-Path $LogDir ($s.Name + '.log')
    $err = Join-Path $LogDir ($s.Name + '.err.log')
    $p = Start-Process -FilePath $Java -ArgumentList @('-jar', ('"' + $jar + '"'), ('--server.port=' + $port)) `
         -RedirectStandardOutput $out -RedirectStandardError $err -WindowStyle Hidden -PassThru `
         -WorkingDirectory $Root
    Add-Content -Path $pidFile -Value ($s.Name + '|' + $p.Id + '|' + $port)
    Write-Output ($s.Name + ' -> pid ' + $p.Id + ' port ' + $port)
}
