param([string]$Artifact = "$PSScriptRoot/build/libs/ordel-fabric-2.0.1.jar")
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression
$ids = @{}
$classes = @{}
function Test-Mod([IO.Stream]$Stream, [string]$Name) {
    $zip = [IO.Compression.ZipArchive]::new($Stream, [IO.Compression.ZipArchiveMode]::Read, $true)
    try {
        $reader = [IO.StreamReader]::new($zip.GetEntry('fabric.mod.json').Open())
        try { $metadata = $reader.ReadToEnd() | ConvertFrom-Json } finally { $reader.Dispose() }
        if ($metadata.id -eq 'ordel' -and $metadata.depends.minecraft -ne '~26.4') {
            throw "Unexpected Minecraft range $($metadata.depends.minecraft)"
        }
        if ($ids.ContainsKey($metadata.id)) { throw "Duplicate mod ID $($metadata.id) in $Name" }
        $ids[$metadata.id] = $Name
        foreach ($item in $zip.Entries) {
            $path = $item.FullName
            if (!$path.EndsWith('.class') -or $path.EndsWith('module-info.class')) { continue }
            if ($path -match '^(me/lucko/fabric/api/permissions/|org/incendo/|com/mojang/brigadier/|net/minecraft/|net/fabricmc/loader/)') {
                throw "Unexpected packaged class $path in $Name"
            }
            if ($classes.ContainsKey($path)) { throw "Duplicate $path in $Name and $($classes[$path])" }
            $classes[$path] = $Name
        }
        foreach ($child in $metadata.jars) {
            $memory = [IO.MemoryStream]::new()
            try {
                $source = $zip.GetEntry($child.file).Open()
                try { $source.CopyTo($memory) } finally { $source.Dispose() }
                $memory.Position = 0
                Test-Mod $memory $child.file
            } finally { $memory.Dispose() }
        }
    } finally { $zip.Dispose() }
}
$stream = [IO.File]::OpenRead((Resolve-Path -LiteralPath $Artifact))
try { Test-Mod $stream 'ordel' } finally { $stream.Dispose() }
if ($ids.Count -ne 3 -or !($ids.Values -like "META-INF/jars/ordel-core-*.jar") -or !($ids.Values -like "META-INF/jars/ordel-engine-*.jar")) {
    throw "Expected only Ordel core and engine as nested JARs."
}
Write-Output "Verified $($ids.Count) mod IDs and $($classes.Count) classes."
