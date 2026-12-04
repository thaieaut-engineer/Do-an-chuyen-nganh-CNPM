package service.export;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import model.medicalrecord.MedicalRecordDetail;

/** Xuất phiếu khám theo mẫu biểu nhiều mục, thay vì dạng bảng dữ liệu chung. */
public final class MedicalRecordPdfService {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color GREEN = new Color(34, 139, 42);
    private static final Color LIGHT_GREEN = new Color(235, 248, 235);

    public Path export(MedicalRecordDetail record, Path target) throws ExportException {
        if (record == null || target == null) {
            throw new ExportException("Thiếu dữ liệu phiếu khám hoặc đường dẫn xuất.", null);
        }
        Document document = new Document(PageSize.A4, 42, 66, 36, 40);
        try {
            Files.createDirectories(target.toAbsolutePath().getParent());
            PdfWriter.getInstance(document, Files.newOutputStream(target));
            document.open();
            BaseFont baseFont = vietnameseFont();
            Font regular = new Font(baseFont, 10, Font.NORMAL);
            Font small = new Font(baseFont, 9, Font.NORMAL);
            Font bold = new Font(baseFont, 10, Font.BOLD);
            Font section = new Font(baseFont, 11, Font.BOLD, GREEN);
            Font title = new Font(baseFont, 16, Font.BOLD);

            addClinicHeader(document, regular, bold);
            Paragraph documentTitle = new Paragraph("PHIẾU KHÁM BỆNH", title);
            documentTitle.setAlignment(Element.ALIGN_CENTER);
            documentTitle.setSpacingBefore(12);
            documentTitle.setSpacingAfter(10);
            document.add(documentTitle);

            addSection(document, "1. THÔNG TIN BỆNH NHÂN", section);
            addTwoColumnInfo(document, new String[][]{
                {"Họ và tên", value(record.tenBenhNhan())},
                {"Ngày sinh", date(record.ngaySinh())},
                {"Giới tính", value(record.gioiTinh())},
                {"Mã bệnh nhân", value(record.maBenhNhan())},
                {"Số điện thoại", value(record.soDienThoai())},
                {"Địa chỉ", value(record.diaChi())}
            }, regular, bold);

            addSection(document, "2. NGUYÊN NHÂN KHÁM", section);
            addField(document, "Lý do khám", record.lyDoKham(), regular, bold);
            addField(document, "Thời gian tiếp nhận", dateTime(record.thoiGianTiepNhan()),
                    regular, bold);
            addField(document, "Triệu chứng chính", record.trieuChung(), regular, bold);

            addSection(document, "3. TIỀN SỬ BỆNH LÝ", section);
            addField(document, "Tiền sử bệnh lý bản thân", "Chưa ghi nhận", regular, bold);
            addField(document, "Tiền sử bệnh lý gia đình", "Chưa ghi nhận", regular, bold);
            addField(document, "Các loại thuốc đang sử dụng", "Chưa ghi nhận", regular, bold);

            addSection(document, "4. KHÁM LÂM SÀNG", section);
            addField(document, "Dấu hiệu sinh tồn", record.dauHieuSinhTon(), regular, bold);
            addField(document, "Kết quả khám các cơ quan", record.ketQuaLamSang(), regular, bold);

            addSection(document, "5. CHẨN ĐOÁN VÀ KẾT LUẬN", section);
            addField(document, "Chẩn đoán", record.chanDoan(), regular, bold);
            addField(document, "Kết luận khám bệnh / hướng điều trị",
                    record.huongDieuTri(), regular, bold);

            addSection(document, "6. THÔNG TIN BÁC SĨ", section);
            addTwoColumnInfo(document, new String[][]{
                {"Mã nhân viên", value(record.maNhanVien())},
                {"Bác sĩ", value(record.tenBacSi())},
                {"Chuyên khoa", value(record.tenChuyenKhoa())},
                {"Ngày lập phiếu", dateTime(record.thoiGianLap())},
                {"Ngày ký", dateTime(record.thoiGianKy())},
                {"Trạng thái", statusLabel(record.trangThaiPhieu())}
            }, regular, bold);

            PdfPTable signature = new PdfPTable(2);
            signature.setWidthPercentage(100);
            signature.setSpacingBefore(18);
            signature.setWidths(new float[]{1, 1});
            addCell(signature, "", regular, Element.ALIGN_CENTER, Color.WHITE);
            addCell(signature, "BÁC SĨ KHÁM BỆNH", bold, Element.ALIGN_CENTER, Color.WHITE);
            addCell(signature, "", regular, Element.ALIGN_CENTER, Color.WHITE);
            addCell(signature, "(Ký, ghi rõ họ tên)", small, Element.ALIGN_CENTER, Color.WHITE);
            addCell(signature, "", regular, Element.ALIGN_CENTER, Color.WHITE);
            addCell(signature, "\n\n" + value(record.tenBacSi()), regular,
                    Element.ALIGN_CENTER, Color.WHITE);
            document.add(signature);
        } catch (IOException | DocumentException exception) {
            throw new ExportException("Không thể xuất phiếu khám PDF.", exception);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
        return target;
    }

    private void addClinicHeader(Document document, Font regular, Font bold)
            throws DocumentException {
        PdfPTable header = new PdfPTable(1);
        header.setWidthPercentage(100);
        addCell(header, "PHÒNG KHÁM THU CÚC", bold, Element.ALIGN_LEFT, LIGHT_GREEN);
        addCell(header, "Địa chỉ: Chưa cấu hình", regular, Element.ALIGN_LEFT, Color.WHITE);
        addCell(header, "Số điện thoại: Chưa cấu hình", regular, Element.ALIGN_LEFT, Color.WHITE);
        document.add(header);
    }

    private void addSection(Document document, String text, Font font) throws DocumentException {
        Paragraph paragraph = new Paragraph(text, font);
        paragraph.setSpacingBefore(10);
        paragraph.setSpacingAfter(5);
        document.add(paragraph);
    }

    private void addField(Document document, String label, String text, Font regular, Font bold)
            throws DocumentException {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1.7f, 4.3f});
        addCell(table, label + ":", bold, Element.ALIGN_LEFT, Color.WHITE);
        addCell(table, value(text), regular, Element.ALIGN_LEFT, Color.WHITE);
        document.add(table);
    }

    private void addTwoColumnInfo(Document document, String[][] values, Font regular, Font bold)
            throws DocumentException {
        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1.35f, 2.15f, 1.35f, 2.15f});
        for (int index = 0; index < values.length; index += 2) {
            String[] first = values[index];
            String[] second = index + 1 < values.length ? values[index + 1] : new String[]{"", ""};
            addCell(table, first[0] + ":", bold, Element.ALIGN_LEFT, Color.WHITE);
            addCell(table, first[1], regular, Element.ALIGN_LEFT, Color.WHITE);
            addCell(table, second[0].isBlank() ? "" : second[0] + ":", bold,
                    Element.ALIGN_LEFT, Color.WHITE);
            addCell(table, second[1], regular, Element.ALIGN_LEFT, Color.WHITE);
        }
        document.add(table);
    }

    private void addCell(PdfPTable table, String text, Font font, int alignment, Color background) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(alignment);
        cell.setPadding(4);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(new Color(210, 220, 210));
        cell.setBackgroundColor(background);
        table.addCell(cell);
    }

    private String value(String text) {
        return text == null || text.isBlank() ? "Chưa ghi nhận" : text;
    }

    private String date(LocalDate date) {
        return date == null ? "Chưa ghi nhận" : DATE.format(date);
    }

    private String dateTime(LocalDateTime dateTime) {
        return dateTime == null ? "Chưa ghi nhận" : DATE_TIME.format(dateTime);
    }

    private String statusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "Nhap" -> "Nháp";
            case "HoanTat" -> "Hoàn tất";
            case "DaKy" -> "Đã ký";
            case "DaKhoa" -> "Đã khóa";
            default -> value(status);
        };
    }

    private static BaseFont vietnameseFont() throws IOException {
        String[] candidates = {
            "C:/Windows/Fonts/arial.ttf",
            "C:/Windows/Fonts/tahoma.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
        };
        for (String candidate : candidates) {
            Path path = Paths.get(candidate);
            if (Files.isRegularFile(path)) {
                return BaseFont.createFont(path.toString(), BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
            }
        }
        throw new IOException("Không tìm thấy font Unicode để xuất PDF.");
    }
}
