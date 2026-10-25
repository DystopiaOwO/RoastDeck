function Read-PolishUi {
    adb -s adb-R5CX132S5MA-V04MY1._adb-tls-connect._tcp shell uiautomator dump /sdcard/ui-polish.xml | Out-Null
    [xml]$script:polishTree = adb -s adb-R5CX132S5MA-V04MY1._adb-tls-connect._tcp shell cat /sdcard/ui-polish.xml
    if (-not $script:polishTree) { throw 'UI unavailable' }
    $script:polishTree.SelectNodes('//node') | Where-Object { $_.text -ne '' -or $_.'content-desc' -ne '' } | Select-Object text,content-desc,bounds
}
function Tap-PolishText([string]$label) {
    Read-PolishUi | Out-Null
    $polishNode = $script:polishTree.SelectNodes('//node') | Where-Object { $_.text -eq $label -or $_.'content-desc' -eq $label } | Select-Object -First 1
    if (-not $polishNode) { throw "Not visible: $label" }
    $polishCoords = [regex]::Matches($polishNode.bounds,'\d+') | ForEach-Object { [int]$_.Value }
    $polishX=[int](($polishCoords[0]+$polishCoords[2])/2); $polishY=[int](($polishCoords[1]+$polishCoords[3])/2)
    adb -s adb-R5CX132S5MA-V04MY1._adb-tls-connect._tcp shell input tap $polishX $polishY
    Start-Sleep -Milliseconds 250
}
function Save-PolishScreen([string]$name) {
    Read-PolishUi
    adb -s adb-R5CX132S5MA-V04MY1._adb-tls-connect._tcp exec-out screencap -p > "C:/artisan_mobile_art20/docs/ui/screenshots/pages-polish/$name.png"
}
