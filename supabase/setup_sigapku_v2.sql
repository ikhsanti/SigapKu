-- ============================================================================
-- SIGAPKU v2.0 - SUPABASE DATABASE SETUP (Schema: sigapku)
-- Jalankan SELURUH skrip ini 1x di Supabase Dashboard -> SQL Editor -> Run
-- Aman dijalankan berulang kali (idempotent).
-- ============================================================================

-- 1. Pastikan schema sigapku ada dan dapat diakses oleh PostgREST Data API
create schema if not exists sigapku;

grant usage on schema sigapku to anon, authenticated;

-- 2. Pastikan tabel existing catatan_kejadian tetap tersedia + RLS lengkap agar CRUD tidak 401/403
create table if not exists sigapku.catatan_kejadian (
    id bigint generated always as identity primary key,
    judul text not null,
    kategori text,
    tingkat_bahaya text,
    lokasi text,
    deskripsi text,
    create_at timestamptz not null default now()
);

alter table sigapku.catatan_kejadian enable row level security;

drop policy if exists "catatan_select_public" on sigapku.catatan_kejadian;
create policy "catatan_select_public"
    on sigapku.catatan_kejadian
    for select
    to anon, authenticated
    using (true);

drop policy if exists "catatan_insert_all" on sigapku.catatan_kejadian;
create policy "catatan_insert_all"
    on sigapku.catatan_kejadian
    for insert
    to anon, authenticated
    with check (char_length(trim(judul)) >= 1);

drop policy if exists "catatan_update_all" on sigapku.catatan_kejadian;
create policy "catatan_update_all"
    on sigapku.catatan_kejadian
    for update
    to anon, authenticated
    using (true)
    with check (char_length(trim(judul)) >= 1);

drop policy if exists "catatan_delete_all" on sigapku.catatan_kejadian;
create policy "catatan_delete_all"
    on sigapku.catatan_kejadian
    for delete
    to anon, authenticated
    using (true);

grant select, insert, update, delete on sigapku.catatan_kejadian to anon, authenticated;
grant usage, select on all sequences in schema sigapku to anon, authenticated;

-- ============================================================================
-- 3. FITUR SUPABASE #2: PERINGATAN DINI (sigapku.peringatan_darurat)
-- ============================================================================
create table if not exists sigapku.peringatan_darurat (
    id bigint generated always as identity primary key,
    judul text not null,
    deskripsi text not null,
    tingkat text not null check (tingkat in ('Waspada', 'Siaga', 'Awas')),
    wilayah text not null,
    sumber text not null default 'SigapKu / BPBD',
    langkah_aman text not null,
    latitude double precision,
    longitude double precision,
    is_active boolean not null default true,
    created_at timestamptz not null default now()
);

create index if not exists idx_peringatan_darurat_active_created
    on sigapku.peringatan_darurat (is_active, created_at desc);

alter table sigapku.peringatan_darurat enable row level security;

drop policy if exists "peringatan_select_public" on sigapku.peringatan_darurat;
create policy "peringatan_select_public"
    on sigapku.peringatan_darurat
    for select
    to anon, authenticated
    using (is_active = true);

drop policy if exists "peringatan_insert_authenticated" on sigapku.peringatan_darurat;
create policy "peringatan_insert_authenticated"
    on sigapku.peringatan_darurat
    for insert
    to authenticated
    with check (true);

drop policy if exists "peringatan_insert_anon_demo" on sigapku.peringatan_darurat;
create policy "peringatan_insert_anon_demo"
    on sigapku.peringatan_darurat
    for insert
    to anon
    with check (char_length(trim(judul)) >= 3 and char_length(trim(wilayah)) >= 2);

grant select, insert on sigapku.peringatan_darurat to anon, authenticated;
grant usage, select on sequence sigapku.peringatan_darurat_id_seq to anon, authenticated;

-- Seed data awal peringatan dini (hanya masuk jika tabel masih kosong)
insert into sigapku.peringatan_darurat (judul, deskripsi, tingkat, wilayah, sumber, langkah_aman, latitude, longitude)
select * from (values
    (
        'Peringatan Cuaca Ekstrem & Angin Kencang',
        'Potensi hujan dengan intensitas sedang hingga lebat disertai kilat/petir dan angin kencang pada sore hingga malam hari.',
        'Waspada',
        'Pekanbaru & Sekitarnya, Riau',
        'BMKG Stasiun Pekanbaru',
        '1. Hindari berteduh di bawah pohon besar, baliho, atau tiang listrik.|2. Cabut peralatan elektronik yang tidak diperlukan saat petir kuat.|3. Kurangi kecepatan berkendara saat jarak pandang menurun.|4. Pantau pembaruan cuaca resmi secara berkala.',
        0.507068,
        101.447779
    ),
    (
        'Siaga Kenaikan Debit Sungai & Potensi Genangan',
        'Curah hujan tinggi di wilayah hulu menyebabkan kenaikan muka air di beberapa titik dataran rendah dekat aliran sungai.',
        'Siaga',
        'Rumbai & Bantaran Sungai Siak, Pekanbaru',
        'BPBD Provinsi Riau',
        '1. Pindahkan dokumen penting dan barang elektronik ke tempat lebih tinggi.|2. Siapkan Tas Siaga Bencana dekat pintu keluar rumah.|3. Matikan aliran listrik rumah apabila air mulai masuk ke lantai.|4. Ikuti arahan evakuasi dari petugas BPBD setempat.',
        0.570720,
        101.425735
    ),
    (
        'Kewaspadaan Titik Panas & Kabut Asap Karhutla',
        'Terpantau peningkatan suhu permukaan dan potensi kabut asap tipis di beberapa wilayah lahan gambut.',
        'Awas',
        'Wilayah Gambut Riau (Pelalawan & Siak)',
        'BPBD & Manggala Agni',
        '1. Gunakan masker pelindung (N95/medis) saat beraktivitas di luar ruangan.|2. Tutup pintu dan jendela rapat-rapat untuk menjaga kualitas udara dalam rumah.|3. Perbanyak minum air putih dan siapkan obat pernapasan bagi penderita asma.|4. Laporkan segera jika melihat titik api melalui 113 atau menu Catatan Kejadian.',
        0.320400,
        101.856200
    ),
    (
        'Kesiapsiagaan Gempa Susulan Wilayah Sumatera',
        'Aktivitas seismik regional terpantau aktif. Pastikan jalur keluar bangunan tidak terhalang dan tas darurat mudah dijangkau.',
        'Waspada',
        'Pesisir Barat Sumatera & Riau',
        'Pusat Siaga SigapKu',
        '1. Terapkan langkah Drop, Cover, and Hold On saat merasakan guncangan.|2. Jauhi kaca, lemari tinggi, dan dinding yang retak.|3. Evakuasi ke ruang terbuka setelah guncangan berhenti.|4. Cek daftar gempa terkini secara berkala di menu Gempa BMKG.',
        -0.947083,
        100.417181
    )
) as seed(judul, deskripsi, tingkat, wilayah, sumber, langkah_aman, latitude, longitude)
where not exists (select 1 from sigapku.peringatan_darurat limit 1);

-- ============================================================================
-- 4. FITUR SUPABASE #3: SMART TAS SIAGA (sigapku.tas_siaga_items)
-- ============================================================================
create table if not exists sigapku.tas_siaga_items (
    id bigint generated always as identity primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    item_key text not null,
    nama text not null,
    keterangan text not null default '',
    kategori text not null,
    dicentang boolean not null default false,
    is_custom boolean not null default false,
    tanggal_kedaluwarsa text,
    updated_at timestamptz not null default now(),
    constraint tas_siaga_items_user_item_unique unique (user_id, item_key)
);

create index if not exists idx_tas_siaga_items_user_id
    on sigapku.tas_siaga_items (user_id);

alter table sigapku.tas_siaga_items enable row level security;

drop policy if exists "tas_siaga_select_own" on sigapku.tas_siaga_items;
create policy "tas_siaga_select_own"
    on sigapku.tas_siaga_items
    for select
    to authenticated
    using ((select auth.uid()) = user_id);

drop policy if exists "tas_siaga_insert_own" on sigapku.tas_siaga_items;
create policy "tas_siaga_insert_own"
    on sigapku.tas_siaga_items
    for insert
    to authenticated
    with check ((select auth.uid()) = user_id);

drop policy if exists "tas_siaga_update_own" on sigapku.tas_siaga_items;
create policy "tas_siaga_update_own"
    on sigapku.tas_siaga_items
    for update
    to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

drop policy if exists "tas_siaga_delete_own" on sigapku.tas_siaga_items;
create policy "tas_siaga_delete_own"
    on sigapku.tas_siaga_items
    for delete
    to authenticated
    using ((select auth.uid()) = user_id);

grant select, insert, update, delete on sigapku.tas_siaga_items to authenticated;
grant usage, select on sequence sigapku.tas_siaga_items_id_seq to authenticated;

-- ============================================================================
-- 5. PROFIL PENGGUNA & KARTU MEDIS DARURAT (sigapku.user_profiles)
-- ============================================================================
create table if not exists sigapku.user_profiles (
    user_id uuid primary key references auth.users(id) on delete cascade,
    nama_lengkap text not null default '',
    golongan_darah text not null default 'Belum Tahu',
    alergi text not null default '',
    riwayat_medis text not null default '',
    kontak_darurat_json text not null default '[]',
    updated_at timestamptz not null default now()
);

alter table sigapku.user_profiles enable row level security;

drop policy if exists "user_profiles_select_own" on sigapku.user_profiles;
create policy "user_profiles_select_own"
    on sigapku.user_profiles
    for select
    to authenticated
    using ((select auth.uid()) = user_id);

drop policy if exists "user_profiles_insert_own" on sigapku.user_profiles;
create policy "user_profiles_insert_own"
    on sigapku.user_profiles
    for insert
    to authenticated
    with check ((select auth.uid()) = user_id);

drop policy if exists "user_profiles_update_own" on sigapku.user_profiles;
create policy "user_profiles_update_own"
    on sigapku.user_profiles
    for update
    to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

grant select, insert, update on sigapku.user_profiles to authenticated;

-- ============================================================================
-- 6. Reload PostgREST schema cache agar tabel baru langsung aktif
-- ============================================================================
notify pgrst, 'reload schema';
