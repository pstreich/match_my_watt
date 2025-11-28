# PowerShell script to update CSV dates
$inputFile = "LU_ENO_DELPHI_LU_virtual_ind_00004.csv"
$outputFile = "LU_ENO_DELPHI_LU_virtual_ind_00004_new.csv"

# Read all lines
$lines = Get-Content $inputFile

# Write header
$lines[0] | Out-File $outputFile -Encoding UTF8

# Process data lines
$dataLines = $lines[1..($lines.Length-1)]

# Get first and last dates to calculate shift
$firstLine = $dataLines[0] -split ','
$lastLine = $dataLines[-1] -split ','

$firstDate = [DateTime]::ParseExact($firstLine[0], 'yyyy-MM-dd HH:mm:ss', $null)
$lastDate = [DateTime]::ParseExact($lastLine[0], 'yyyy-MM-dd HH:mm:ss', $null)

# Target end date: November 27, 2025 23:45:00
$targetEnd = Get-Date "2025-11-27 23:45:00"

# Calculate days to shift
$daysToShift = ($targetEnd - $lastDate).Days

Write-Host "Original range: $firstDate to $lastDate"
Write-Host "Shifting by $daysToShift days"
Write-Host "New range will be: $($firstDate.AddDays($daysToShift)) to $targetEnd"

# Process each line
foreach ($line in $dataLines) {
    $parts = $line -split ','
    $oldDate = [DateTime]::ParseExact($parts[0], 'yyyy-MM-dd HH:mm:ss', $null)
    $newDate = $oldDate.AddDays($daysToShift)
    $newLine = "$($newDate.ToString('yyyy-MM-dd HH:mm:ss')),$($parts[1])"
    $newLine | Out-File $outputFile -Append -Encoding UTF8
}

Write-Host "Updated file written to $outputFile"
Write-Host "Replacing original file..."

# Replace original file
Remove-Item $inputFile
Rename-Item $outputFile $inputFile

Write-Host "Done! File updated successfully."
