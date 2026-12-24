# Xem TV — App Android native

App xem TV trên điện thoại Android, viết bằng **Kotlin** với **AndroidX Media3 ExoPlayer** (phát stream HLS `.m3u8`). Giao diện tiếng Việt, một Activity duy nhất, dễ đọc và dễ sửa.

## Tính năng

- Danh sách kênh theo **danh mục** (Tất cả / Yêu thích / Việt Nam — trang chính thức / Tin tức / Thể thao / Thử nghiệm / kênh của bạn) và **tìm kiếm** theo tên.
- Kênh **Việt Nam** mở trang xem trực tuyến **chính thức của nhà đài** bằng trình duyệt (nhấn vào kênh có dấu ↗); kênh quốc tế phát **ngay trong app** bằng HLS.
- Chạm vào kênh để phát; nút **⛶ Toàn màn hình** xoay ngang và ẩn danh sách (nhấn nút quay lại để thoát).
- **Yêu thích** ⭐ được lưu lại sau khi đóng app.
- **➕ Thêm kênh**: tự thêm tên kênh + link stream HLS của bạn.
- **📥 Nhập M3U**: dán link playlist `.m3u` của bạn, app tự đọc các dòng `#EXTINF` (kèm `group-title`) và thêm kênh vào danh sách.
- Nhấn giữ kênh tự thêm để xoá.
- Báo lỗi bằng tiếng Việt khi kênh không phát được.

## Kênh có sẵn

### Việt Nam — mở trang chính thức của nhà đài ↗

Các đài Việt Nam hiện chưa công bố link HLS trực tiếp công khai, không cần đăng nhập, để phát trong app của bên thứ ba. Vì vậy app đưa sẵn lối tắt tới trang xem trực tuyến/trang chủ chính thức của từng nhà đài (đã kiểm tra trang phản hồi HTTP 200 ngày 24/12/2026); nhấn vào kênh sẽ mở trang đó bằng trình duyệt trên điện thoại:

| Kênh | Nhà đài | Trang chính thức |
|---|---|---|
| VTV1, VTV2, VTV3, VTV4, VTV5, VTV7, VTV8, VTV9 | Đài Truyền hình Việt Nam (VTV) | vtv.vn/truyen-hinh-truc-tuyen |
| VTVgo | Đài Truyền hình Việt Nam (VTV Digital) | vtvgo.vn |
| HTV | Đài Phát thanh và Truyền hình TP.HCM | htv.vn |
| THVL | Báo và Phát thanh, Truyền hình Vĩnh Long | thvl.vn |
| QPVN | Truyền hình Quốc phòng Việt Nam | qpvn.vn |
| VNews | Truyền hình Thông tấn (TTXVN) | vnews.gov.vn |
| Đài Hà Nội | Báo và Phát thanh Truyền hình Hà Nội | hanoionline.vn |
| Đài Đà Nẵng | Báo và Phát thanh, Truyền hình Đà Nẵng | dnrt.vn |
| Đài Cần Thơ | Báo và Phát thanh, Truyền hình Cần Thơ | canthotv.vn |

### Quốc tế — phát HLS ngay trong app

Chỉ gồm các stream công khai, miễn phí của chính nhà đài / nguồn công khai (đã kiểm tra phản hồi HTTP 200 + nội dung m3u8):

| Kênh | Danh mục | Nguồn |
|---|---|---|
| DW English | Tin tức | Deutsche Welle |
| France 24 English | Tin tức | France 24 (feed PBS) |
| Al Jazeera English | Tin tức | Al Jazeera Media Network |
| NHK World-Japan | Tin tức | NHK (masterpl.hls.nhkworld.jp) |
| Red Bull TV | Thể thao | Red Bull |
| Kênh thử nghiệm Mux | Thử nghiệm | Mux (stream test công khai) |
| Kênh thử nghiệm Apple | Thử nghiệm | Apple (stream test HLS công khai) |

> Lưu ý: link stream/trang của nhà đài có thể thay đổi, bị chặn theo khu vực hoặc ngừng hoạt động bất cứ lúc nào; một số trang nhà đài có thể yêu cầu đăng nhập hoặc cài ứng dụng riêng của đài (ví dụ VTVgo, THVLi). App không chứa kênh truyền hình trả phí hay playlist tổng hợp không rõ bản quyền. Nếu bạn có link/playlist hợp lệ của riêng mình (ví dụ từ nhà cung cấp dịch vụ của bạn), hãy dùng **Thêm kênh** hoặc **Nhập M3U** ngay trong app — playlist riêng tư có mật khẩu thì chỉ nhập trên điện thoại của bạn, đừng đưa vào repo public.

## Cài APK lên điện thoại Android

1. Tải file `XemTV.apk` về điện thoại.
2. Mở file APK. Nếu máy hỏi, hãy cho phép **cài đặt ứng dụng từ nguồn không xác định** cho trình duyệt/trình quản lý file bạn đang dùng (Cài đặt → Ứng dụng → Quyền truy cập đặc biệt → Cài đặt ứng dụng không xác định). Tên menu có thể hơi khác tùy hãng máy.
3. Nhấn **Cài đặt**, xong mở app **Xem TV**. Cần kết nối Internet để xem.

APK đi kèm là bản **debug** (ký bằng khoá debug), phù hợp để cài dùng cá nhân/thử nghiệm, không phải bản phát hành trên Google Play.

## Mở và build bằng Android Studio

1. Mở Android Studio → **Open** → chọn thư mục dự án này (`android-tv-app`).
2. Chờ Gradle đồng bộ (cần Internet lần đầu để tải thư viện). Yêu cầu: JDK 17, Android SDK 34.
3. Cắm điện thoại (bật USB debugging) hoặc tạo máy ảo, nhấn **Run ▶**.
4. Build APK từ dòng lệnh: `./gradlew assembleDebug` → file APK nằm ở `app/build/outputs/apk/debug/app-debug.apk`.

Thông tin kỹ thuật: package `com.muse.tvapp`, minSdk 24 (Android 7.0+), targetSdk/compileSdk 34, Gradle 8.7, Android Gradle Plugin 8.5.2, Kotlin 1.9.24, Media3 1.3.1.

## Thêm kênh / playlist của bạn

- **Thêm một kênh**: nhấn **➕ Thêm kênh**, nhập tên, link stream HLS (`.m3u8`, bắt đầu bằng `http://` hoặc `https://`) và danh mục tuỳ chọn.
- **Nhập cả playlist**: nhấn **📥 Nhập M3U**, dán link file `.m3u` của bạn. Ví dụ định dạng được hỗ trợ:

```m3u
#EXTM3U
#EXTINF:-1 group-title="Tin tức",Kênh ví dụ
https://example.com/live/stream.m3u8
```

Kênh tự thêm và kênh yêu thích được lưu trên máy (SharedPreferences), không gửi đi đâu cả.

## Lưu ý khi clone từ GitHub

Repo GitHub không chứa file nhị phân `gradle/wrapper/gradle-wrapper.jar` và file `XemTV.apk`. Sau khi clone, hãy tạo lại Gradle wrapper trước khi build bằng dòng lệnh:

```bash
gradle wrapper --gradle-version 8.7
./gradlew assembleDebug
```

Hoặc mở dự án bằng Android Studio và để IDE đồng bộ/tạo wrapper. File APK cài sẵn có thể được đính kèm ở mục **Releases** của repo.

## Build tự động bằng GitHub Actions

Mỗi lần đẩy code lên nhánh `main`, GitHub Actions (`.github/workflows/build-apk.yml`) sẽ tự build APK debug, lưu thành artifact của lần chạy và đính kèm vào mục **Releases** với tag `latest`. Bạn cũng có thể chạy thủ công trong tab **Actions → Build APK → Run workflow**.
