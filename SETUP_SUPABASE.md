# Panduan Setup Supabase SigapKu v2.0 (Anti-Ribet, 2 Menit Beres!)

Project Supabase yang dipakai SigapKu:
`https://qmsftdqtdxdaqsajoejb.supabase.co` (schema `sigapku`)

## Langkah 1: Jalankan Skrip SQL (1x Saja)
1. Buka **Supabase Dashboard** -> pilih project `qmsftdqtdxdaqsajoejb`.
2. Masuk ke menu **SQL Editor** -> klik **New query**.
3. Salin seluruh isi file `supabase/setup_sigapku_v2.sql` lalu klik **Run**.
4. Pastikan muncul status **Success**. Skrip ini otomatis membuat:
   - `sigapku.peringatan_darurat` (lengkap dengan 4 data peringatan awal wilayah Riau/Indonesia)
   - `sigapku.tas_siaga_items` (checklist + item custom + tanggal kedaluwarsa per user, dilindungi RLS)
   - `sigapku.user_profiles` (profil + Kartu Medis Darurat + kontak keluarga per user, dilindungi RLS)

## Langkah 2: Cek Pengaturan API & Auth (Sangat Disarankan Agar Anti-Ribet)
1. **Exposed Schema**: Masuk ke **Project Settings -> Data API (atau API)** -> pastikan `sigapku` sudah tercantum di **Exposed schemas** (biasanya sudah karena `catatan_kejadian` sudah berjalan di schema ini).
2. **Auth Anti-Ribet (Opsional tapi Mantap untuk Demo!)**:
   - Masuk ke **Authentication -> Providers -> Email**.
   - Matikan sementara **"Confirm email"** -> klik **Save**.
   - Manfaat: Saat demo di depan dosen, user yang **Daftar Akun Baru** di aplikasi bisa **langsung masuk seketika** tanpa perlu buka inbox email untuk verifikasi!

## Langkah 3: Isi `local.properties` di Android Studio
Di root folder `SigapKu`, pastikan file `local.properties` berisi:

```properties
sdk.dir=C\:\\Users\\<USER_ANDA>\\AppData\\Local\\Android\\Sdk
SUPABASE_API_KEY=<paste_anon_or_publishable_key_dari_Supabase_Dashboard>
```

> Ambil `SUPABASE_API_KEY` dari **Supabase Dashboard -> Project Settings -> API -> Project API keys -> `anon` / `publishable` key** (JANGAN pakai `service_role`).

## Catatan Keamanan Saat Presentasi
- Jika internet sedang mati/lemot saat demo, SigapKu sudah **Offline-First**:
  - **Login** punya tombol **Masuk Mode Demo (1 Klik)**.
  - **Peringatan Dini**, **Tas Siaga**, dan **Catatan Kejadian** semuanya tersimpan di cache lokal **Room Database** sehingga tetap jalan mulus!
