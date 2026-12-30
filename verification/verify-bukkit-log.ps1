param([Parameter(Mandatory)][string[]] $Path)

$ErrorActionPreference = 'Stop'
foreach ($file in Get-Item -Path $Path) {
    $log = (Get-Content -LiteralPath $file.FullName -Raw) -replace '\x1b\[[\d;]*m', ''
    if ($log -match 'Native Brigadier registration unavailable|Using Bukkit execution|Error occurred while enabling OrdelTest|Ambiguous plugin name|NoSuchMethodError|NoClassDefFoundError') {
        throw "$($file.Name) failed native registration. Check the server log for the original exception."
    }
    $expected = @{
        '[!] Usage: /ordeltest give <player> <item> [amount]' = 2
        '[!] Invalid command. /ordeltest help' = 1
        'Page 1 / 1' = 2
        'Done.' = 1
        'Stopping server' = 1
    }
    foreach ($entry in $expected.GetEnumerator()) {
        $count = [regex]::Matches($log, [regex]::Escape($entry.Key)).Count
        if ($count -ne $entry.Value) {
            throw "$($file.Name) expected $($entry.Value) occurrences of '$($entry.Key)', found $count."
        }
    }
    Write-Output "Verified $($file.Name)"
}
