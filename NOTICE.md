# Pemberitahuan Hak Cipta dan Atribusi

**ASN Calc.** (`com.asnproject.asncalc`) — ASN Suite — ASN Project

## Hak cipta saya

Copyright (C) 2026 Alpi Sukrian Nasution (ASN Project), atas pengembangan baru dan modifikasi yang saya lakukan dalam proyek ini.

## Proyek asal: OpenCalc

Saya mengembangkan ASN Calc. sebagai *custom build* (karya turunan) dari **OpenCalc** (https://github.com/clementwzk/OpenCalc), berlisensi **GNU General Public License v3.0**. Menurut F-Droid, pembuat aslinya adalah Darkempire78 (https://github.com/Darkempire78/OpenCalc).

Komponen berikut berasal dari OpenCalc dan tetap tunduk pada hak cipta serta lisensi GPL-3.0 proyek tersebut:

| Komponen | Status |
|---|---|
| `MainActivity.kt` (logika penyuntingan ekspresi dan tombol) | Dari OpenCalc; tampilan hasil dimodifikasi |
| `calculator/` (`Calculator`, `CalculationFlags`, `parser/Expression`, `parser/NumberFormatter`) | Dari OpenCalc; dimodifikasi |
| `ExpressionUnitTest`, `NumberFormatterTest` | Mengikuti komponen yang diuji |

## Karya baru saya

- `ui/KeyPressFeedback` dan drawable tombol (umpan balik sentuh tanpa ripple)
- `ui/KeypadLayout`, `ui/TextFit`, `ui/SystemBars`, `ui/AsnSnack`, `ui/CaretEditText` (kursor bernapas)
- Judul "Kalkulator", tata letak dan padding layar, awalan "=" pada hasil sementara
- `ui/Motion` (masked reveal, pudar, durasi, dan pengaturan "hapus animasi")
- Sistem desain ASN Suite: warna tema gelap, dimensi, tema, gaya, gerak (prefiks `asn_`)
- Paket ikon aplikasi (`res/mipmap-*`, latar `#E4E4E7`) dan splash screen (`drawable/asn_splash*`)
- Identitas aplikasi (nama, application ID) dan dokumentasi

## Lisensi

Saya mendistribusikan seluruh karya turunan ini di bawah GPL-3.0 ([LICENSE](LICENSE)). Komponen pihak ketiga lain tercantum di [LICENSES.md](LICENSES.md).
