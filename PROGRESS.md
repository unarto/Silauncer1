# PROGRESS

## SEDANG DIKERJAKAN
- (Tidak ada)

## TERTUNDA
- (Tidak ada)

## DITEMUKAN
- (Tidak ada masalah tambahan yang ditemukan)

## SELESAI
- [x] Implementasi `WorkspaceTouchListener.kt` mengacu penuh pada AOSP `WorkspaceTouchListener.java`:
  - Long Press State Machine (`STATE_CANCELLED`, `STATE_REQUESTED`, `STATE_PENDING_PARENT_INFORM`, `STATE_COMPLETED`).
  - Guard & Isolation Touch Control (Touch slop threshold = 2 * scaledTouchSlop, Floating View/Folder guard `canHandleLongPress()`, dan Edge Inset guard `edgeMarginPx`).
  - Disallow Intercept & Event Cancellation (`requestDisallowInterceptTouchEvent(true)` & sintesis `ACTION_CANCEL` event untuk mengisolasi gesture).
- [x] Unit test `WorkspaceTouchListenerTest.kt` lolos 100% (`gradle :app:testDebugUnitTest`) dan `compile_applet` sukses.
- [x] Pelajari kode AOSP di `panduanbiargakbikinbug/` (`Folder.java` dan `Workspace.java`).
- [x] Perbaikan Bug Drag-Out dari Folder ke Workspace (`Folder.kt`):
  - Deteksi pergerakan sentuhan (`ACTION_MOVE`) melebihi batas area `HitRect` / `cardContainer` folder.
  - Memanggil `onDragExit()` untuk menyembunyikan modal visual overlay Folder (`cardContainer` & `scrimView` -> `View.INVISIBLE`) tanpa menghentikan atau membatalkan gesture/drag tracking.
  - Mentransfer penanganan drop ke `Workspace` / `GridDragAndDropHandler` pada event `ACTION_UP` di lokasi lepas jari pengguna.
  - Menghitung lokasi grid terdekat di Workspace, memindahkan item, dan menyimpan susunan ke penyimpanan lokal (MMKV/Database).
  - Menjalankan logika Auto-Dissolve Folder: jika sisa item folder == 1, leburkan folder menjadi AppIcon tunggal; jika sisa 0 item, hapus wadah folder dari Workspace.
- [x] Unit test `FolderDragOutAndDissolveTest.kt` dan `WorkspaceTouchListenerTest.kt` pass 100%. Build `compile_applet` sukses.
- Implementasi custom Drag & Drop launcher dengan behavior popup/drag yang benar telah selesai.
- [x] Integrasi `PackageManagerHelper` (mengadopsi alur Launcher3) ke dalam `GridDragAndDropHandler` untuk memicu halaman App Info bawaan OS.
- [x] Implementasi fitur Long Press App Icon -> Popup Dynamic Shortcuts menggunakan `LauncherApps.getShortcuts`.
- [x] Implementasi seluruh direktori touch (`com.silauncer.cepat.touch`) yang dikonversi dari AOSP Launcher3 (`com.android.launcher3.touch`) ke Kotlin dengan penerapan Single Responsibility Principle (SRP) secara ketat:
  - **DETECTOR LAYER**: `BaseSwipeDetector.kt`, `SingleAxisSwipeDetector.kt`, `BothAxesSwipeDetector.kt`.
  - **CONTROLLER LAYER**: `AbstractStateChangeTouchController.kt`, `AllAppsSwipeController.kt`, `NavToHomeScreenTouchController.kt`.
  - **CLICK & SELECTION LAYER**: `ItemClickHandler.kt`, `AppShortcutLaunchHandler.kt`, `FolderClickHandler.kt`, `ItemLongClickListener.kt`.
  - **ORIENTATION & PAGED VIEW LAYER**: `PagedOrientationHandler.kt`, `PortraitPagedViewHandler.kt`, `SplitScreenLayoutCalculator.kt`, `TaskMenuAndBannerManager.kt`.
  - **LISTENER & DISPATCHER LAYER**: `WorkspaceTouchListener.kt`, `TouchDispatcher.kt`.
  - Terverifikasi build `compile_applet` sukses 100% tanpa error.
- [x] Mengubah `applicationId` di `app/build.gradle.kts` dari `com.silauncer.uvsgzo` menjadi `com.silauncer.cepat`. Build `compile_applet` terverifikasi sukses.

