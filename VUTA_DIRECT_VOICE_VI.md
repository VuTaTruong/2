# VUTA Direct Voice – bản thử nghiệm

## Có trong mã nguồn
- Giữ tab Bộ đàm và nút Kết nối Wi-Fi Direct.
- Sau khi ghép nối, mở kênh TCP trực tiếp giữa hai máy; không cần Internet hay SIM.
- Gọi thoại: gọi, chuông mặc định khi nhận yêu cầu, nhận/từ chối, kết thúc; âm thanh PCM hai chiều.
- PTT: bật bộ đàm, nhấn giữ để nói, thả để dừng micro. Máy bên kia tự chuyển sang chế độ PTT.
- Xin quyền micro khi sử dụng. Giữ nguyên logo và các tab khác.

## Thử trên hai máy Android
1. Build và cài cùng bản lên hai máy hỗ trợ Wi-Fi Direct. Bật Wi-Fi, mở tab Bộ đàm trên cả hai máy.
2. Cấp quyền thiết bị lân cận (Android 13+) hoặc vị trí (bản cũ), bật dịch vụ vị trí nếu hệ thống yêu cầu.
3. Tìm điện thoại, nhấn Kết nối và xác nhận lời mời hệ thống nếu có. Chờ trạng thái đã nối kênh thoại.
4. Nhấn Gọi thoại, máy kia nhấn Nhận cuộc gọi và cấp quyền micro. Để thử PTT, kết thúc cuộc gọi rồi bật bộ đàm và nhấn giữ nút nói.
5. Giữ cả hai máy ở tab Bộ đàm trong lúc thử. Nếu mất kết nối, ngắt nhóm Wi-Fi Direct trong cài đặt hệ thống nếu cần rồi ghép lại.

## Giới hạn
Bản thử nghiệm một cặp máy, chạy khi màn hình Bộ đàm đang mở. Chưa có dịch vụ gọi nền, thông báo khi ứng dụng đóng, gọi nhóm, kiểm soát tiếng vọng nâng cao hoặc kiểm thử độ trễ/tầm xa. Âm thanh PCM chưa nén; hiệu năng phụ thuộc Wi-Fi và thiết bị. Chuông phụ thuộc chế độ âm thanh hệ thống. Chưa build APK hoặc thử trên thiết bị thật trong môi trường này; cần Android Studio/SDK để xác nhận biên dịch và thử thực tế.
