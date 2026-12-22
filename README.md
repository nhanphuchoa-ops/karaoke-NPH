# Karaoke NPH

Du an Karaoke NPH duoc phat trien tiep tren chinh APK goc nguoi dung cung cap. Khong thay the bang mot ung dung karaoke viet lai tu dau.

## Nen tang chinh thuc

- File goc: `VXM-Karaoke-1.4.3-kitkat_01(1).apk`
- SHA-256: `ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`
- Package: `com.vxm.karaoke`
- Manifest: versionName `1.5.0`, versionCode `115`, minSdk `19`, targetSdk `34`
- APK goc duoc giu bat bien; moi ban sua doi phai co artifact rieng va bang thay doi ro rang.

**Khong duoc dung APK `VXM-Karaoke-1.4.3-kitkat.apk` o thu muc goc repository lam ban thay the.** SHA-256 cua file repository la `a43ab3c97e3bfb97ce292a988f2d943a14122951dde1e3c3e6621d740d0fe72b`; primary `classes.dex` va AndroidManifest khac file goc nguoi dung cung cap.

## Nguyen tac phat trien

1. Phan tich va chinh sua tren dung binary goc co SHA-256 o tren.
2. Uu tien patch nho, bo sung chuc nang, giu package va luong hoat dong goc.
3. Khong bo chuc nang goc: YouTube search, player, queue, phone remote, tone/pitch, scoring/reactions, D-pad TV UI, va cac luong ket noi.
4. Chi sua giao dien, thao tac dang ky/thanh toan, dia chi IP, ban phim, thoi gian an overlay, chat luong phat va HDMI theo yeu cau cu the cua nguoi dung.
5. Moi thay doi phai co kiem tra tuong ung va co the doi chieu voi APK goc.
6. Khong tao them app karaoke doc lap lam nhanh phat trien chinh. Thu nghiem Device Check chi la cong cu chan doan phan cung.
7. Khong tuy tien thay doi hoac xoa kiem tra chu ky; phai giai quyet co chu dich vi app co certificate check khi khoi dong.

## Muc tieu thiet bi

- Android 4.4 / API 19, ARMv7, ABI `armeabi-v7a`.
- Rockchip RK3128.
- Allwinner H3.
- Sunchip ST193 da duoc kiem tra: Android 4.4.2 / API 19, ARMv7, hardware string `sun8i`. Chua du du lieu de ket luan chip chinh xac la H3.

Ho so ST193: [docs/DEVICE_PROFILE_SUNCHIP_ST193.md](docs/DEVICE_PROFILE_SUNCHIP_ST193.md).

## Trang thai

- APK goc da duoc xac dinh bang SHA-256 va manifest.
- DEX inventory cua dung APK goc da xac nhan 3,183 class definitions, TV UI `LW0/G;`, queue model `LW0/t;`, va MainActivity.
- Phone remote server va cac endpoint goc da duoc ghi tai [docs/REMOTE_PROTOCOL.md](docs/REMOTE_PROTOCOL.md).
- Core Java (phan parse YouTube va queue) da co bo test doc lap; se duoc tich hop vao ban goc co kiem soat, khong phai thay the APK.
- Device Check da chay tren ST193.
- Da tao ban patch nho tu dung APK goc: timer an overlay 120 giay va xu ly nhanh certificate verifier de test-ban ky lai co the khoi dong. Artifact va canh bao cai dat duoc ghi tai `docs/PATCH_01_ORIGINAL_2MIN_OVERLAY.md`. Chua cai/kiem thu ban patch nay tren ST193; can test thuc te truoc khi coi la dat.
- Da tao Patch 02 tren ban test goc: cham nua man hinh ben trai mo bang tim/chon bai; cham nua man hinh ben phai mo danh sach bai da chon/hang cho. Patch dung lai `LW0/G;.k(Z)` va `MainActivity.s()` cua giao dien goc, giu timer 2 phut va cung chu ky voi ban patch truoc. Artifact va chi tiet kiem tra: `docs/PATCH_02_TOUCH_SCREEN_PANELS.md`. Build da qua kiem tra DEX/ZIP/JAR, nhung thao tac cham tren ST193 van cho user test.
- Karaoke prototype doc lap 0.1/0.2 chi la thu nghiem ky thuat, khong phai nen tang chinh. Workflow build prototype da duoc go bo.

## Quy trinh tiep theo

1. Decompile dung APK goc, dac biet primary `classes.dex`; khong su dung decompile cua file repository khac SHA.
2. Doi chieu bytecode voi DEX inventory va xac nhan class/method se sua.
3. Tao patch Smali/JADX co pham vi nho tren APK goc.
4. Build, apksigner/zipalign va kiem tra minSdk/ABI.
5. Kiem tra certificate verifier, cai dat song song hoac cap nhat co chu dich, roi thu tren ST193.
6. Tiep tuc kiem thu RK3128 va H3 rieng biet.

Chi gui APK khi da build va kiem tra duoc file artifact. Khong tuyen bo chuc nang nao hoat dong neu chua duoc thu tren thiet bi thuc te.


## Patch 02 corrective build

- The first touch-panel test APK was found to contain incorrectly encoded Dalvik instructions in `MainActivity.dispatchTouchEvent`; this could cause Dalvik verification failure during app startup on Android 4.4.
- A corrective build now uses valid Dalvik instructions and keeps the original search/keyboard panel on the left and selected-song queue on the right.
- The detailed corrective build record is [docs/PATCH_02_BYTECODE_FIX.md](docs/PATCH_02_BYTECODE_FIX.md).
- The corrective test APK uses a newly generated test signing certificate because the prior temporary private test key was unavailable in the current build environment. It cannot update-install over the first Patch 02 copy; remove that test copy before installing the corrective build. Keep the original APK backed up.
