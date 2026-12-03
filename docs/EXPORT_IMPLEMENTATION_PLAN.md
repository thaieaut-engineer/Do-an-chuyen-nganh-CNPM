# Kế hoạch triển khai In, PDF và Excel

## Hiện trạng

- Ứng dụng là Java 17, Swing, Maven và SQL Server JDBC.
- Mã nguồn đang tổ chức theo `model`, `dao`, `bus` và `view`; không dựng lại kiến trúc.
- Dự án chưa có module xuất PDF/Excel dùng chung. Một số thay đổi chưa commit của người dùng được giữ nguyên.

## Đã triển khai trong giai đoạn 1

- `ReportDocument`: mô hình dữ liệu báo cáo bất biến, dùng chung cho mọi kênh.
- `PdfExportService`: PDF A4, phân trang theo bảng, font Unicode từ hệ thống.
- `ExcelExportService`: `.xlsx`, kiểu số/ngày, AutoFilter, freeze header, tự điều chỉnh cột và chống Formula Injection.
- `PrintService`: adapter in bảng hoặc nội dung xem trước.
- `ExportPermissionService`: kiểm tra quyền ở tầng nghiệp vụ trước khi xuất.

## Giai đoạn tiếp theo

1. Tạo `ReportDataService` cho từng nhóm nghiệp vụ, lấy dữ liệu qua BUS/DAO hiện có.
2. Tích hợp toolbar In/PDF/Excel vào các màn hình theo quyền hiện tại.
3. Bổ sung audit log cho `PRINT_DOCUMENT`, `EXPORT_PDF`, `EXPORT_EXCEL`.
4. Viết test với dữ liệu ẩn danh và kiểm tra PDF/Excel thực tế.

Không đưa dữ liệu bệnh nhân thật, mật khẩu, token hay thông tin kết nối vào file xuất hoặc log.
