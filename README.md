# Karaoke NPH

Du an ung dung Karaoke NPH, xay dung voi ma nguon co the chinh sua va phat trien lau dai.

## Nguyen tac

- APK nguoi dung cung cap la tai lieu tham chieu chinh; xac dinh bang SHA-256 trong `docs/CANONICAL_REFERENCE_APK.md`. Ten file co `1.4.3-kitkat` nhung manifest ben trong khai bao version `1.5.0` / versionCode `115`.
- Khong tai su dung thu vien, ma nguon hoac cau hinh tu cac du an cu.
- Luu ban trich xuat APK goc rieng de doi chieu; khong ghi de hay sua APK goc.
- Phan tich va tai tao ma DEX thanh ma nguon co the bao tri; APK khong chua day du ma nguon goc, ten bien va chu thich co the khong khoi phuc duoc.
- Uu tien Android 4.4 (KitKat) / API 19 va ARMv7.
- Hai muc tieu TV Box ngang hang: Rockchip RK3128 va Allwinner H3. Ho so Sunchip ST193 duoc ghi rieng theo ket qua kiem tra thuc te; chua khang dinh ST193 dung SoC H3.

## Ke hoach

1. Kiem ke va phan tich dung APK tham chieu theo SHA-256, khong chi dua vao ten file.
2. Xac dinh giao thuc ket noi, phat video, hang cho va giao dien remote.
3. Xay dung ma nguon doc lap, co tai lieu va cau hinh ro rang.
4. Kiem thu tren Android 4.4 truoc khi mo rong.

## Trang thai

Dang tai tao ma nguon Karaoke tu APK tham chieu. Phan Java core da co kiem thu. APK Device Check 0.1.0 da cai va chay tren Sunchip ST193 (Android 4.4.2 / API 19 / ARMv7); ho so phan cung duoc luu tai `docs/DEVICE_PROFILE_SUNCHIP_ST193.md`. Chua co APK Karaoke day du moi duoc build; phat video, HDMI va D-pad tren ST193 van can kiem thu.
