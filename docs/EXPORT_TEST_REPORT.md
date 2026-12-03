# Báo cáo kiểm thử giai đoạn 1

| Mã | Kết quả | Ghi chú |
|---|---|---|
| TC02 | Chưa chạy | Cần Maven và dependency Apache POI |
| TC04 | Đã kiểm tra mã nguồn | `PrintService` dùng `JTable.print` |
| TC05 | Đã triển khai | Xuất toàn bộ kết quả theo bộ lọc bệnh nhân |
| TC07 | Đã triển khai | PDF dùng font Unicode hệ thống |
| TC11 | Đã triển khai | Kiểm tra quyền `BN_XEM` trước thao tác |
| TC24 | Đã triển khai | Excel giữ kiểu số/ngày trong exporter |
| TC26 | Đã triển khai | Chặn giá trị văn bản bắt đầu bằng `=`, `+`, `-`, `@` |

## Môi trường

- Java 17: có sẵn.
- Maven: chưa có trong PATH, nên chưa chạy được build đầy đủ.
- SQL Server: chưa kết nối trong phiên kiểm tra này.
