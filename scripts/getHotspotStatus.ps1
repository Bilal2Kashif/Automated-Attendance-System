Add-Type -AssemblyName System.Runtime.WindowsRuntime

try {
    $connectionProfile = [Windows.Networking.Connectivity.NetworkInformation,Windows.Networking.Connectivity,ContentType=WindowsRuntime]::GetInternetConnectionProfile()
    $tetheringManager  = [Windows.Networking.NetworkOperators.NetworkOperatorTetheringManager,Windows.Networking.NetworkOperators,ContentType=WindowsRuntime]::CreateFromConnectionProfile($connectionProfile)

    Write-Output $tetheringManager.TetheringOperationalState   # On / Off / InTransition
    Write-Output $tetheringManager.ClientCount
} catch {
    Write-Output "Off"
    Write-Output "0"
}