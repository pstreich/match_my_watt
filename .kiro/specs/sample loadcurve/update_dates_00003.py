import csv
from datetime import datetime, timedelta

# Read the original CSV
input_file = 'LU_ENO_DELPHI_LU_virtual_ind_00003.csv'
output_file = 'LU_ENO_DELPHI_LU_virtual_ind_00003_updated.csv'

# Calculate the date shift needed
# Original data starts: 2022-01-01
# We want it to end: 2025-11-27
# Need to shift forward by approximately 3 years and 11 months

with open(input_file, 'r') as infile:
    reader = csv.reader(infile)
    header = next(reader)
    
    rows = list(reader)
    
    # Get first and last dates
    first_date = datetime.strptime(rows[0][0], '%Y-%m-%d %H:%M:%S')
    last_date = datetime.strptime(rows[-1][0], '%Y-%m-%d %H:%M:%S')
    
    # Calculate how many days to shift
    target_end = datetime(2025, 11, 27, 23, 45, 0)
    days_to_shift = (target_end - last_date).days
    
    print(f"Original range: {first_date} to {last_date}")
    print(f"Shifting by {days_to_shift} days")
    print(f"New range will be: {first_date + timedelta(days=days_to_shift)} to {target_end}")
    
    # Write updated CSV
    with open(output_file, 'w', newline='') as outfile:
        writer = csv.writer(outfile)
        writer.writerow(header)
        
        for row in rows:
            old_date = datetime.strptime(row[0], '%Y-%m-%d %H:%M:%S')
            new_date = old_date + timedelta(days=days_to_shift)
            writer.writerow([new_date.strftime('%Y-%m-%d %H:%M:%S'), row[1]])

print(f"Updated file written to {output_file}")

# Replace original file
import os
os.remove(input_file)
os.rename(output_file, input_file)
print(f"Original file replaced with updated data")
