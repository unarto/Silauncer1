# AUDIT FITUR — AOSP LAUNCHER3 POTENTIAL ADOPTIONS

Berikut adalah daftar fitur dari *source code* AOSP Launcher3 (`panduanbiargakbikinbug/src/com/android/launcher3`) yang berpotensi untuk diadopsi ke dalam Silauncer:

1. **App Folders (`folder/`)**
   - **Deskripsi:** Kemampuan untuk menggabungkan beberapa aplikasi ke dalam satu folder di *Home Screen*.
   - **Alasan Adopsi:** Sangat esensial bagi pengguna yang memiliki banyak aplikasi agar *Home Screen* tetap rapi.

2. **App Widgets & Resizing (`widget/`, `AppWidgetResizeFrame.java`)**
   - **Deskripsi:** Dukungan penuh untuk *Android AppWidget* beserta mekanisme *drag-to-resize* untuk mengatur ukuran widget.
   - **Alasan Adopsi:** Fitur *core* dari *Android Launcher* standar yang sering dibutuhkan pengguna.

3. **Notification Dots / Badges (`dot/`, `notification/`)**
   - **Deskripsi:** Menampilkan titik notifikasi (*notification dot*) pada ikon aplikasi jika ada notifikasi masuk, yang terintegrasi dengan `NotificationListenerService`.
   - **Alasan Adopsi:** Meningkatkan *awareness* pengguna terhadap pesan/notifikasi baru tanpa harus membuka *status bar*.

4. **Fast Scroll di App Drawer (`FastScrollRecyclerView.java`, `allapps/`)**
   - **Deskripsi:** Fitur *fast scroller* dengan indikator alfabet (A-Z) untuk mempercepat pencarian aplikasi di *App Drawer*.
   - **Alasan Adopsi:** Memudahkan navigasi ketika aplikasi yang terinstal sangat banyak.

5. **Top Drop Target Bar (`DropTargetBar.java`, `DeleteDropTarget.java`)**
   - **Deskripsi:** Munculnya *bar* di bagian atas layar (seperti "Remove", "Uninstall", "App Info") saat pengguna melakukan *drag* pada suatu ikon.
   - **Alasan Adopsi:** Lebih intuitif bagi pengguna dibandingkan hanya mengandalkan menu *popup* untuk menghapus atau melihat info aplikasi.

6. **Hotseat (`Hotseat.java`)**
   - **Deskripsi:** *Dock* aplikasi statis di bagian bawah layar yang tetap terlihat walau pengguna berpindah halaman *Workspace*.
   - **Alasan Adopsi:** Memudahkan akses ke aplikasi utama seperti Telepon, Pesan, Browser, atau Kamera.

7. **Workspace Pagination & Indicators (`Workspace.java`, `PagedView.java`, `pageindicators/`)**
   - **Deskripsi:** Dukungan *multiple pages* pada *Home Screen* beserta titik indikator halaman (*page indicators*).
   - **Alasan Adopsi:** Memberikan ruang yang lebih lega dan struktur yang teratur jika aplikasi tidak muat di satu halaman layar.

8. **Dynamic Device Profile (`InvariantDeviceProfile.java`, `DeviceProfile.java`)**
   - **Deskripsi:** Mengubah *layout* (ukuran ikon, jumlah kolom/baris, jarak) secara dinamis sesuai resolusi layar, orientasi (*portrait/landscape*), dan jenis perangkat (HP/Tablet).
   - **Alasan Adopsi:** Membantu Silauncer menjadi lebih responsif (*adaptive*) terhadap berbagai *form-factor* perangkat (termasuk *foldables* dan *tablets*).

9. **Quick Search Bar (QSB) (`qsb/`, `search/`)**
   - **Deskripsi:** Integrasi *search bar* di bagian atas atau bawah layar untuk pencarian cepat *device/web*.
   - **Alasan Adopsi:** Mempercepat interaksi pencarian aplikasi atau informasi.
