# AUDIT FITUR — AOSP LAUNCHER3 SELECTED ADOPTIONS

Berikut adalah 4 fitur terpilih dari *source code* AOSP Launcher3 (`panduanbiargakbikinbug/src/com/android/launcher3`) yang akan diadopsi ke dalam Silauncer:

1. **Dynamic Device Profile (`InvariantDeviceProfile.java`, `DeviceProfile.java`)**
   - **Deskripsi:** Sistem profil *grid* dan *layout* yang cerdas untuk mengatur ukuran ikon, teks, jumlah baris/kolom, dan padding secara responsif sesuai resolusi layar, orientasi (*portrait/landscape*), dan jenis perangkat (HP/Tablet/Foldable).
   - **Alasan Adopsi:** Memastikan tampilan grid dan elemen launcher tetap proporsional dan adaptif di berbagai ukuran layar dan rotasi perangkat tanpa hardcoded pixel.

2. **Drop Target Bar (`DropTargetBar.java`, `DeleteDropTarget.java`, `SecondaryDropTarget.java`)**
   - **Deskripsi:** Bar aksi di bagian atas layar yang muncul saat pengguna melakukan *drag* pada suatu ikon aplikasi, menyediakan target drop langsung seperti "Remove", "Uninstall", atau "App Info".
   - **Alasan Adopsi:** Memberikan mekanisme intuitif standar AOSP untuk mencopot (*uninstall*) atau menghapus ikon melalui interaksi *drag-and-drop* ke bagian atas layar.

3. **Notification Dots / Badge (`dot/`, `notification/`, `DotRenderer.java`)**
   - **Deskripsi:** Menampilkan indikator titik notifikasi (*notification dot*) di sudut ikon aplikasi apabila terdapat notifikasi aktif dari aplikasi tersebut, terhubung dengan `NotificationListenerService`.
   - **Alasan Adopsi:** Memberikan informasi visual langsung mengenai notifikasi baru tanpa harus menarik *notification shade*.

4. **Folder Aplikasi (`folder/`, `Folder.java`, `FolderIcon.java`)**
   - **Deskripsi:** Kemampuan mengelompokkan beberapa aplikasi ke dalam satu container folder di *Home Screen*, lengkap dengan animasi pembuka folder, grid internal, dan penamaan folder.
   - **Alasan Adopsi:** Memudahkan pengorganisasian aplikasi agar *Home Screen* tetap ringkas dan teratur.
