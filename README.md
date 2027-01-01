# Multi Muse (Android Native APK)

Aplikasi manajemen multi-akun Muse.ai dengan isolasi **WebView Multi-Profile** dan **VPN Gate bawaan** (tanpa perlu install aplikasi VPN terpisah).

## Cara Build APK Gratis Tanpa PC (via GitHub Actions)
1. Buat repositori baru di GitHub (misalnya `multi-muse`).
2. Ekstrak seluruh isi file ZIP ini dan upload ke repositori GitHub tersebut.
3. Tambahkan submodule OpenVPN core (`ics-openvpn`) sebagai modul `:vpnLib` jika ingin mengaktifkan engine OpenVPN native:
   ```bash
   git submodule add https://github.com/schwabe/ics-openvpn.git vpnLib
   ```
4. Buka tab **Actions** di GitHub, jalankan workflow **Build Multi Muse APK**.
5. Setelah selesai (3–5 menit), unduh artefak **Multi-Muse-APK** (`app-debug.apk`) langsung ke HP Android dan install.
