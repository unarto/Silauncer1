# Progress Report

## SELESAI
- Memperbaiki bug pada fitur existing (IconLoader deduplication).
- Memperbaiki AppStateHolder untuk thread-safety dan caching yang efisien.
- Memperbaiki SettingsActivity agar tidak silent crash saat manual view rendering gagal, melainkan finish gracefully.
- Memperbaiki memory leak pada observer di AppAdapter dengan melepas listener saat di-detach.
- Mengatasi bug Long-Press Jitter & Drag Intercept di LauncherActivity & AppAdapter:
  - Mengubah cara deteksi long press sehingga kembali ditangani secara native oleh `AppAdapter` via `setOnLongClickListener`.
  - Memastikan `ItemTouchHelper` hanya mengurus pergeseran UI/Drag, tanpa mencuri (intercept) event sentuhan long-press bawaan.
- **Fase 1: Dynamic Device Profile & Preferences Integration** (`InvariantDeviceProfile`, `DeviceProfile`, `ProfileConfig`, `DisplayMetricsResolver`, `LauncherPreferences` synced).
- **Refactoring Cache/Memory (L1/L2)**:
  - Memory-safe `IconCache` dengan dynamic heap fraction & `sizeOf()` byte allocation.
  - Disk-backed `DiskIconCache` (PNG Level-2) & `IconLoader` with `Dispatchers.IO.limitedParallelism(4)` + bitmap pre-scaling.
- **Fase 2: Folder Aplikasi (SRP Strictly Compliant)**:
  - `FolderInfo.kt`: Pure domain state model untuk menyimpan dan memanipulasi item folder (add, remove, reorder, rename, listeners) tanpa UI logic.
  - `FolderIcon.kt`: Visual widget component yang menampilkan preview thumbnail grid mini 2x2 dari 4 item teratas beserta label folder berbasis `IconLoader` dan `DeviceProfile`.
  - `Folder.kt`: Overlay/Modal UI container saat folder dibuka dengan animasi buka/tutup halus, editing nama judul folder, dan grid aplikasi internal.
  - Ekstraksi seluruh dimensi dan warna folder ke `res/values/dimens.xml` dan `res/values/colors.xml` (bebas magic numbers).
- **Fase 3: Pembuatan Folder Otomatis saat Drag & Drop (Collision Detection & Dynamic Creation)**:
  - `FolderCollisionHelper.kt`: Helper terpisah dengan SRP murni untuk kalkulasi spasial jarak euclidean terhadap target sel dalam radius toleransi (`folder_creation_radius`), serta pengelolaan status visual hover animation.
  - `LauncherItem.kt`: Sealed class hierarchy (`LauncherItem.App`, `LauncherItem.Folder`) untuk abstraksi item di Workspace Grid.
  - `GridDragAndDropHandler.kt`: Intersepsi event drag, tracking koordinat kontinu pada `onChildDraw`, visual feedback hover scale saat melayang di atas ikon target, pencegahan premature reorder, dan eksekusi pembuatan/penggabungan folder saat drop.
  - `AppAdapter.kt`: Dukungan multi-viewType (`VIEW_TYPE_APP`, `VIEW_TYPE_FOLDER`), integrasi `createFolderAt` untuk penggabungan dua item aplikasi menjadi `FolderInfo` atau penambahan ke folder yang sudah ada.
  - Ekstraksi parameter toleransi dan animasi (`folder_creation_radius`, `folder_hover_scale`, `folder_hover_delay_ms`, `folder_hover_anim_duration_ms`) ke `dimens.xml`.
  - Unit tests verifikasi penuh: `FolderCollisionTest.kt` dan `FolderInfoTest.kt` passing.
- **Fase 4: Drag-Out dari Folder & Auto-Dissolve / Cleanup Folder**:
  - `Folder.kt`: Deteksi gestur long-press dan drag pada item di dalam modal folder, deteksi koordinat sentuhan saat melintasi batas kartu modal folder (`folder_drag_out_threshold`), otomatis menutup modal (*dismiss*) secara instan agar Workspace terlihat di bawahnya, dan memicu callback `onDragOut`.
  - `FolderInfo.kt`: Helper domain `shouldAutoDissolve()` dan `getSingleRemainingApp()` untuk identifikasi status pembubaran folder.
  - `AppAdapter.kt`: Fungsi `removeAppFromFolderAndPlaceOnWorkspace`, `dissolveFolderIfNecessary`, dan `insertAppAt` untuk mengeluarkan item ke grid workspace, membubarkan folder jika sisa item = 1 menjadi ikon aplikasi biasa, atau menghapus total jika sisa item = 0.
  - `GridDragAndDropHandler.kt` & `FolderCollisionHelper.kt`: Penanganan drop target pada workspace (`findNearestWorkspacePosition`) dan persistensi susunan custom app order ke `LauncherPreferences`.
  - Ekstraksi parameter threshold `folder_drag_out_threshold` di `dimens.xml`.
  - Pengujian unit `FolderDragOutAndDissolveTest.kt` terverifikasi sukses.

## SEDANG DIKERJAKAN
- (Tidak ada saat ini)

## TERTUNDA
- (Tidak ada saat ini)

## BELUM DIKERJAKAN
- (Tidak ada saat ini)

## DITEMUKAN
- OS gesture intercept default dari `ItemTouchHelper` sangat agresif, sudah dimatikan `isLongPressDragEnabled() = false` dan di-*trigger* manual.

## DIBATALKAN
- (Tidak ada)
