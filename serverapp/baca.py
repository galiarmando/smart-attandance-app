import pandas as pd

# Ganti 'data.xlsx' dengan nama file excel Anda
nama_file = 'data.xlsx'

# Membaca file excel
df = pd.read_excel('rekap_absensi.xlsx')

# Menampilkan 5 baris pertama dari data
print(df.head())
