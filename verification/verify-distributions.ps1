$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$version = (Get-Content "$root/gradle.properties" | ConvertFrom-StringData).project_version

function Read-OrdelEntries([string]$Path) {
    $zip = [IO.Compression.ZipFile]::OpenRead($Path)
    try {
        $entries = $zip.Entries.FullName
        if ($entries -match '^(org/incendo/|com/mojang/brigadier/|org/bukkit/|io/papermc/|com/velocitypowered/|net/kyori/)') {
            throw "Bundled host or unisolated library classes in $Path"
        }
        return $entries
    } finally {
        $zip.Dispose()
    }
}

foreach ($module in 'engine', 'core', 'bukkit', 'paper', 'velocity', 'fabric') {
    $base = "$root/$module/build"
    $artifact = "ordel-$module-$version"
    foreach ($suffix in '', '-sources', '-javadoc') {
        $entries = Read-OrdelEntries "$base/libs/$artifact$suffix.jar"
        if ($entries -notcontains 'META-INF/LICENSE.md') { throw "Missing license in $artifact$suffix" }
    }
    foreach ($file in 'pom-default.xml', 'module.json') {
        $text = Get-Content "$base/publications/maven/$file" -Raw
        if ($text -match 'org\.incendo|test-plugin|velocity-smoke|spigot-api|paper-api|velocity-api|fabric-permissions-api') { throw "Unexpected dependency in $module/$file" }
        if ($module -eq 'paper' -and $text -match 'ordel-bukkit|adventure-platform') {
            throw "Bukkit dependency in $module/$file"
        }
    }
}

$plugin = Read-OrdelEntries "$root/test-plugin/build/libs/test-plugin-$version-all.jar"
foreach ($entry in 'plugin.yml', 'lang.yml', 'ordeltest/privateapi/kyori/adventure/text/Component.class',
    'io/github/toxicity188/ordel/engine/OrdelEngine.class') {
    if ($plugin -notcontains $entry) { throw "Missing $entry in Bukkit fixture" }
}
$paper = Read-OrdelEntries "$root/verification/paper/build/libs/paper-test-plugin-$version-all.jar"
if ($paper -match '^(ordeltest/privateapi/|io/netty/|io/github/toxicity188/ordel/bukkit/)') {
    throw 'Paper fixture bundles a private platform or host dependency'
}
foreach ($entry in 'plugin.yml', 'lang.yml', 'io/github/toxicity188/ordel/paper/OrdelPaper.class') {
    if ($paper -notcontains $entry) { throw "Missing $entry in Paper fixture" }
}
$proxy = Read-OrdelEntries "$root/verification/velocity/build/libs/velocity-smoke-all.jar"
if ($proxy -notcontains 'velocity-plugin.json') { throw 'Missing Velocity descriptor' }
Write-Output 'Verified six library distributions and three plugin fixtures.'
