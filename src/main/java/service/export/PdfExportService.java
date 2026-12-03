package service.export;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import model.report.ReportDocument;

/** Writes a paginated A4 PDF using the same report model as Excel. */
public final class PdfExportService {
    public Path export(ReportDocument report, Path target) throws ExportException {
        if (report == null || target == null) {
            throw new ExportException("Thiếu dữ liệu báo cáo hoặc đường dẫn xuất.", null);
        }
        Document document = new Document(PageSize.A4, 36, 36, 42, 36);
        try {
            Files.createDirectories(target.toAbsolutePath().getParent());
            PdfWriter.getInstance(document, Files.newOutputStream(target));
            document.open();
            BaseFont baseFont = vietnameseFont();
            Font regular = new Font(baseFont, 9, Font.NORMAL);
            Font heading = new Font(baseFont, 15, Font.BOLD);
            document.add(new Paragraph(report.title(), heading));
            document.add(new Paragraph("Người xuất: " + report.exportedBy(), regular));
            document.add(new Paragraph(" ", regular));
            PdfPTable table = new PdfPTable(Math.max(1, report.columns().size()));
            table.setWidthPercentage(100);
            table.setHeaderRows(1);
            for (String column : report.columns()) {
                PdfPCell cell = new PdfPCell(new Phrase(column, regular));
                cell.setBackgroundColor(new java.awt.Color(23, 40, 62));
                cell.setPadding(5);
                table.addCell(cell);
            }
            for (var row : report.rows()) {
                for (Object value : row) {
                    PdfPCell cell = new PdfPCell(new Phrase(value == null ? "" : value.toString(), regular));
                    cell.setPadding(4);
                    table.addCell(cell);
                }
            }
            document.add(table);
        } catch (IOException | DocumentException exception) {
            throw new ExportException("Không thể xuất PDF.", exception);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
        return target;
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
