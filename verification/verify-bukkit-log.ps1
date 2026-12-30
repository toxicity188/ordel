param([Parameter(Mandatory)][string[]] $Path, [switch] $Native)

$ErrorActionPreference = 'Stop'
foreach ($file in Get-Item -Path $Path) {
    $log = (Get-Content -LiteralPath $file.FullName -Raw) -replace '\x1b\[[\d;]*m', ''
    if ($log -match 'Native Brigadier registration unavailable|Using Bukkit execution|Cannot bind native argument|Cannot install native Brigadier|Error occurred while enabling OrdelTest|Ambiguous plugin name|NoSuchMethodError|NoClassDefFoundError') {
        throw "$($file.Name) failed native registration. Check the server log for the original exception."
    }
    if ($Native) {
        foreach ($pattern in @(
            'Vec3 Location.*x=1\.5,y=2\.0,z=3\.5,.*count=7',
            'Vec3 Location.*x=1\.25,y=-2\.75,z=-3\.5,.*count=1',
            'Vec3 Location.*x=7\.5,y=22\.0,z=31\.5,',
            'Vec3 Location.*x=12\.5,y=20\.0,z=25\.0,',
            'BlockPos Location.*nether.*x=10\.0,y=20\.0,z=31\.0,',
            'EntityType PIG',
            'EntityType ZOMBIE',
            'Biome .*plains',
            'Entity MARKER',
            'Entities 1\b'
        )) {
            if ($log -notmatch $pattern) { throw "$($file.Name) missing native result '$pattern'." }
        }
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
