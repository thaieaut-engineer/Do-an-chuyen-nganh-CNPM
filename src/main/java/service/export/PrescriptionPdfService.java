package service.export;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Phrase;
import com.lowagie.text.Paragraph;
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
import model.prescription.PrescriptionDetail;
import model.prescription.PrescriptionLineDetail;

/** Xuất đơn thuốc theo bố cục mẫu đơn thuốc nhiều dòng. */
public final class PrescriptionPdfService {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color GREEN = new Color(34, 139, 42);
    private static final Color LIGHT_GREEN = new Color(235, 248, 235);

    public Path export(PrescriptionDetail detail, Path target) throws ExportException {
        if (detail == null || target == null) {
            throw new ExportException("Thiếu dữ liệu đơn thuốc hoặc đường dẫn xuất.", null);
        }
        Document document = new Document(PageSize.A4, 42, 42, 36, 36);
        try {
            Files.createDirectories(target.toAbsolutePath().getParent());
            PdfWriter.getInstance(document, Files.newOutputStream(target));
            document.open();
            BaseFont baseFont = vietnameseFont();
            Font regular = new Font(baseFont, 10, Font.NORMAL);
            Font small = new Font(baseFont, 8, Font.NORMAL);
            Font bold = new Font(baseFont, 10, Font.BOLD);
            Font section = new Font(baseFont, 11, Font.BOLD, GREEN);
            Font title = new Font(baseFont, 16, Font.BOLD);

            addHeader(document, regular, bold);
            Paragraph heading = new Paragraph("ĐƠN THUỐC", title);
            heading.setAlignment(Element.ALIGN_CENTER);
            heading.setSpacingBefore(12);
            heading.setSpacingAfter(4);
            document.add(heading);
            Paragraph note = new Paragraph("(Kê đơn thuốc cho người bệnh)", small);
            note.setAlignment(Element.ALIGN_CENTER);
            note.setSpacingAfter(10);
            document.add(note);

            addSection(document, "1. THÔNG TIN BỆNH NHÂN", section);
            addInfo(document, new String[][]{
                {"Mã đơn thuốc", Long.toString(detail.maDonThuoc())},
                {"Mã lượt khám", Long.toString(detail.maLuotKham())},
                {"Họ và tên", value(detail.tenBenhNhan())},
                {"Mã bệnh nhân", value(detail.maBenhNhan())},
                {"Ngày sinh", date(detail.ngaySinh())},
                {"Giới tính", value(detail.gioiTinh())},
                {"Số điện thoại", value(detail.soDienThoai())},
                {"Ngày kê đơn", dateTime(detail.ngayKe())}
            }, regular, bold);

            addSection(document, "2. THUỐC ĐIỀU TRỊ", section);
            PdfPTable medicines = new PdfPTable(6);
            medicines.setWidthPercentage(100);
            medicines.setWidths(new float[]{0.45f, 1.45f, 2.0f, 0.75f, 1.2f, 2.0f});
            String[] headers = {"STT", "Tên thuốc", "Hoạt chất / hàm lượng",
                "SL", "Liều dùng", "Hướng dẫn sử dụng"};
            for (String header : headers) {
                cell(medicines, header, bold, Element.ALIGN_CENTER, LIGHT_GREEN);
            }
            int index = 1;
            for (PrescriptionLineDetail line : detail.lines()) {
                cell(medicines, Integer.toString(index++), regular, Element.ALIGN_CENTER, Color.WHITE);
                cell(medicines, value(line.tenThuoc()), regular, Element.ALIGN_LEFT, Color.WHITE);
                cell(medicines, join(line.hoatChat(), line.hamLuong()), small,
                        Element.ALIGN_LEFT, Color.WHITE);
                cell(medicines, value(line.soLuong() == null ? null : line.soLuong().toString())
                        + " " + value(line.donViTinh()), regular, Element.ALIGN_CENTER, Color.WHITE);
                cell(medicines, join(line.lieuDung(), line.tanSuat()), small,
                        Element.ALIGN_LEFT, Color.WHITE);
                cell(medicines, join(line.duongDung(), line.huongDan()), small,
                        Element.ALIGN_LEFT, Color.WHITE);
            }
            if (detail.lines().isEmpty()) {
                PdfPCell empty = new PdfPCell(new Phrase("Chưa có thuốc trong đơn", regular));
                empty.setColspan(6);
                empty.setPadding(6);
                medicines.addCell(empty);
            }
            document.add(medicines);

            addSection(document, "3. CHẨN ĐOÁN / LỜI DẶN", section);
            addField(document, "Lời dặn", detail.loiDan(), regular, bold);
            addField(document, "Trạng thái đơn", detail.trangThai(), regular, bold);

            PdfPTable doctor = new PdfPTable(2);
            doctor.setWidthPercentage(100);
            doctor.setSpacingBefore(18);
            doctor.setWidths(new float[]{1, 1});
            cell(doctor, "", regular, Element.ALIGN_CENTER, Color.WHITE);
            cell(doctor, "BÁC SĨ KÊ ĐƠN", bold, Element.ALIGN_CENTER, Color.WHITE);
            cell(doctor, "", regular, Element.ALIGN_CENTER, Color.WHITE);
            cell(doctor, "(Ký, ghi rõ họ tên)", small, Element.ALIGN_CENTER, Color.WHITE);
            cell(doctor, "", regular, Element.ALIGN_CENTER, Color.WHITE);
            cell(doctor, "\n\n" + value(detail.tenBacSi()), regular,
                    Element.ALIGN_CENTER, Color.WHITE);
            document.add(doctor);
        } catch (IOException | DocumentException exception) {
            throw new ExportException("Không thể xuất đơn thuốc PDF.", exception);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
        return target;
    }

    private void addHeader(Document document, Font regular, Font bold) throws DocumentException {
        PdfPTable header = new PdfPTable(1);
        header.setWidthPercentage(100);
        cell(header, "PHÒNG KHÁM THU CÚC", bold, Element.ALIGN_LEFT, LIGHT_GREEN);
        cell(header, "Địa chỉ: Chưa cấu hình", regular, Element.ALIGN_LEFT, Color.WHITE);
        cell(header, "Số điện thoại: Chưa cấu hình", regular, Element.ALIGN_LEFT, Color.WHITE);
        document.add(header);
    }

    private void addSection(Document document, String text, Font font) throws DocumentException {
        Paragraph section = new Paragraph(text, font);
        section.setSpacingBefore(10);
        section.setSpacingAfter(5);
        document.add(section);
    }

    private void addInfo(Document document, String[][] values, Font regular, Font bold)
            throws DocumentException {
        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1.35f, 2.15f, 1.35f, 2.15f});
        for (int index = 0; index < values.length; index += 2) {
            String[] first = values[index];
            String[] second = index + 1 < values.length ? values[index + 1] : new String[]{"", ""};
            cell(table, first[0] + ":", bold, Element.ALIGN_LEFT, Color.WHITE);
            cell(table, first[1], regular, Element.ALIGN_LEFT, Color.WHITE);
            cell(table, second[0].isBlank() ? "" : second[0] + ":", bold,
                    Element.ALIGN_LEFT, Color.WHITE);
            cell(table, second[1], regular, Element.ALIGN_LEFT, Color.WHITE);
        }
        document.add(table);
    }

    private void addField(Document document, String label, String value, Font regular, Font bold)
            throws DocumentException {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1.7f, 4.3f});
        cell(table, label + ":", bold, Element.ALIGN_LEFT, Color.WHITE);
        cell(table, value(value), regular, Element.ALIGN_LEFT, Color.WHITE);
        document.add(table);
    }

    private void cell(PdfPTable table, String text, Font font, int alignment, Color background) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(alignment);
        cell.setPadding(4);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(new Color(210, 220, 210));
        cell.setBackgroundColor(background);
        table.addCell(cell);
    }

    private String join(String first, String second) {
        if (first == null || first.isBlank()) return value(second);
        if (second == null || second.isBlank()) return first;
        return first + " - " + second;
    }

    private String value(String text) {
        return text == null || text.isBlank() ? "Chưa ghi nhận" : text;
    }

    private String date(LocalDate value) {
        return value == null ? "Chưa ghi nhận" : DATE.format(value);
    }

    private String dateTime(LocalDateTime value) {
        return value == null ? "Chưa ghi nhận" : DATE_TIME.format(value);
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
