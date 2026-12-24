<div align="center">

<img src="docs/icon.png" alt="Ikon ASN Calc." width="120" height="120">

# ASN Calc.

Kalkulator aritmetika dasar untuk Android yang menghitung langsung saat diketik, dengan tampilan gelap yang tenang.

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.0-7F52FF?logo=kotlin&logoColor=white)
![Min SDK](https://img.shields.io/badge/Min%20SDK-API%2026%2B-27272A)
![Versi](https://img.shields.io/badge/Versi-1.3.1%20Final-27272A)
![Lisensi](https://img.shields.io/badge/Lisensi-GPL--3.0-blue)

</div>

## Tentang Aplikasi

ASN Calc. adalah aplikasi satu layar untuk menghitung ekspresi aritmetika dengan cepat. Hasil sementara tampil di bawah ekspresi dengan awalan **=**, dan menekan **=** mengubah ekspresi menjadi hasil akhir. Seluruh perhitungan memakai `BigDecimal`, sehingga `0,1 + 0,2` menghasilkan `0,3` tanpa galat floating point.

Aplikasi ini ditujukan bagi pengguna yang menginginkan kalkulator ringan tanpa iklan. Aplikasi tidak meminta izin, tidak memakai jaringan, dan tidak menyimpan data. ASN Calc. adalah bagian dari **ASN Suite** dan merupakan *custom build* dari [OpenCalc](https://github.com/clementwzk/OpenCalc) (GPL-3.0); lihat [Lisensi](#lisensi).

## Fitur Utama

- ➕ **Operasi lengkap**: tambah, kurang, kali, bagi, persen, dan tanda kurung, dengan pratinjau hasil langsung.
- 🎯 **Persen kontekstual**: `100 + 10%` = `110`, sedangkan `100 × 10%` = `10`.
- 🧮 **Perkalian implisit dan kurung otomatis**: `2(3)` dan `(2)3` dikenali, `2×(3+2` = `10`.
- 🌍 **Format mengikuti locale**: pemisah ribuan dan tanda desimal mengikuti perangkat; kursor dapat dipindahkan tanpa merusak format angka.
- 👆 **Gestur praktis**: tekan lama tombol hapus untuk mengosongkan ekspresi, tekan lama hasil untuk menyalin.
- ⚠️ **Pesan galat jelas**: "Tidak dapat membagi dengan 0", "Format tidak valid", "Nilai terlalu besar".
- 🎨 **Tema gelap**: palet netral `#121214` `#1C1C1F` `#27272A` `#3A3A40` `#71717A` `#A1A1AA` `#E4E4E7` `#F4F4F5`; tombol dikelompokkan dalam tiga warna (angka dan koma, aritmetika dan hapus, sama dengan).
- 🔢 **Tata letak tombol**: baris terbawah berisi koma, `0`, hapus, dan sama dengan.
- ✨ **Animasi ringan dan lembut**: masked reveal saat aplikasi dibuka, kursor bernapas, warna dan sudut tombol berubah halus saat ditekan, serta hasil muncul dengan pudar. Semua gerakan mengikuti pengaturan "hapus animasi" sistem.
- 📱 **Adaptif**: edge-to-edge, splash screen beresolusi tinggi (vektor), ikon adaptif dengan lapisan monokrom, serta tata letak lanskap dan layar lebar (sw600dp, sw840dp).

Batasan perilaku: hasil dibulatkan ke 10 digit desimal (`HALF_EVEN`) dan nol di belakang koma dibuang; pembagian tak habis dihitung dengan presisi 40 digit; ekspresi maksimum 500 karakter; aktivitas diatur `showWhenLocked` sehingga dapat dibuka di atas layar kunci.

## Tech Stack & Arsitektur

| Kategori | Teknologi |
|---|---|
| Bahasa | Kotlin 2.0.0 (bytecode Java 8) |
| UI | View System (XML) dengan AppCompat, tema gelap; font Poppins untuk huruf dan JetBrains Mono untuk angka |
| Arsitektur | Satu `Activity`; logika perhitungan terpisah dari UI dan dapat diuji sebagai unit test JVM |
| Dependency Injection | Tidak dipakai |
| Networking & Local DB | Tidak dipakai |
| Asynchronous | Tidak dipakai; seluruh perhitungan sinkron |
| Pustaka | `androidx.core:core-ktx` 1.13.1, `androidx.activity:activity` 1.9.3, `androidx.appcompat:appcompat` 1.7.0 |
| Pengujian | JUnit 4.13.2 |
| Build | Android Gradle Plugin 8.8.0, Gradle 8.10.2, JDK 17, compileSdk dan targetSdk 35 |

Alur perhitungan:

```
MainActivity ──► NumberFormatter        pemisah ribuan pada tampilan
     └─────────► evaluate()
                   ├─ Expression        normalisasi: × ÷ → * /, perkalian implisit, persen, kurung otomatis
                   └─ Calculator        parser rekursif berbasis BigDecimal
                        └─ CalculationFlags   syntaxError / divisionByZero / overflow
```

## Memulai

### Prasyarat

- Android Studio Ladybug Feature Drop (2024.2.2) atau lebih baru
- JDK 17
- Android SDK dengan platform `android-35`

### Menjalankan proyek

1. Salin proyek ini ke komputer, lalu buka foldernya di Android Studio.
2. Tentukan lokasi SDK lewat variabel `ANDROID_HOME` atau berkas `local.properties` (diabaikan Git). Aplikasi tidak memerlukan API key.
   ```properties
   sdk.dir=/path/ke/Android/sdk
   ```
3. Sinkronkan Gradle, pilih perangkat atau emulator (Android 8.0 ke atas), lalu jalankan **Run**.

Lewat baris perintah:

```bash
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest   # uji unit
```

APK debug ditandatangani dengan debug keystore bawaan Android; keystore tidak disimpan di repositori. Workflow CI (`.github/workflows/build.yml`) berjalan pada *push* dan pemicu manual: menjalankan uji unit, membangun `assembleDebug`, lalu mengunggah artifact `asn-calc-debug-apk` (30 hari).

## Struktur Proyek

<details>
<summary>Lihat Struktur Proyek</summary>

```
.github/workflows/build.yml
app/src/main/java/com/asnproject/asncalc/
├── MainActivity.kt          tombol, penyuntingan ekspresi, hasil dan galat, salin ke papan klip
├── calculator/
│   ├── Calculator.kt        parser rekursif berbasis BigDecimal
│   ├── CalculationFlags.kt  penanda galat
│   └── parser/              Expression, NumberFormatter
└── ui/
    ├── CaretEditText.kt     kolom ekspresi dengan kursor bernapas
    ├── KeyPressFeedback.kt  transisi warna dan sudut saat tombol ditekan
    ├── KeypadLayout.kt      grid tombol dengan kolom tetap
    ├── Motion.kt            masked reveal, pudar, durasi, dan pengaturan "hapus animasi"
    ├── AsnSnack.kt          snackbar ringan untuk Android 12L ke bawah
    ├── SystemBars.kt        edge-to-edge dan inset system bar
    └── TextFit.kt           menyesuaikan ukuran teks agar muat satu baris
app/src/main/res/            layout, warna tema gelap, font Poppins dan JetBrains Mono, ikon, splash
app/src/test/                ExpressionUnitTest, NumberFormatterTest
docs/icon.png                ikon untuk README
gradle/libs.versions.toml    versi dependency
LICENSE  LICENSES.md  NOTICE.md  README.md
```

</details>

## Lisensi

GNU General Public License v3.0 ([LICENSE](LICENSE)).

- © 2026 Alpi Sukrian Nasution, ASN Project: pengembangan baru dan modifikasi.
- Komponen yang berasal dari OpenCalc tetap tunduk pada hak cipta pemilik aslinya ([NOTICE.md](NOTICE.md)).
- Lisensi komponen pihak ketiga: [LICENSES.md](LICENSES.md).

**Pengembang:** Alpi Sukrian Nasution, ASN Project · `com.asnproject.asncalc`
