param([string]$Ssid, [string]$Password)

Add-Type -AssemblyName System.Runtime.WindowsRuntime

$connectionProfile = [Windows.Networking.Connectivity.NetworkInformation,Windows.Networking.Connectivity,ContentType=WindowsRuntime]::GetInternetConnectionProfile()
$tetheringManager  = [Windows.Networking.NetworkOperators.NetworkOperatorTetheringManager,Windows.Networking.NetworkOperators,ContentType=WindowsRuntime]::CreateFromConnectionProfile($connectionProfile)

$config = $tetheringManager.GetCurrentAccessPointConfiguration()
$config.Ssid       = $Ssid
$config.Passphrase = $Password

$tetheringManager.ConfigureAccessPointAsync($config).AsTask().Wait()
$tetheringManager.StartTetheringAsync().AsTask().Wait()

Write-Output "Started"