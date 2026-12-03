package service.export;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import model.report.ReportDocument;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Writes typed data to a formatted .xlsx workbook. */
public final class ExcelExportService {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public Path export(ReportDocument report, Path target) throws ExportException {
        if (report == null || target == null) {
            throw new ExportException("Thiếu dữ liệu báo cáo hoặc đường dẫn xuất.", null);
        }
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Dữ liệu");
            CellStyle titleStyle = style(workbook, true, IndexedColors.DARK_BLUE.getIndex());
            CellStyle headerStyle = style(workbook, true, IndexedColors.TEAL.getIndex());
            CellStyle dateStyle = workbook.createCellStyle();
            dateStyle.setDataFormat(workbook.createDataFormat().getFormat("dd/MM/yyyy"));
            CellStyle dateTimeStyle = workbook.createCellStyle();
            dateTimeStyle.setDataFormat(workbook.createDataFormat().getFormat("dd/MM/yyyy HH:mm"));
            CellStyle numberStyle = workbook.createCellStyle();
            numberStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));

            Row title = sheet.createRow(0);
            Cell titleCell = title.createCell(0);
            titleCell.setCellValue(report.title());
            titleCell.setCellStyle(titleStyle);
            if (!report.columns().isEmpty()) {
                sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(
                        0, 0, 0, report.columns().size() - 1));
            }
            Row meta = sheet.createRow(1);
            meta.createCell(0).setCellValue("Người xuất: " + report.exportedBy());
            meta.createCell(1).setCellValue("Thời gian: " + DATE_TIME.format(report.exportedAt()));

            Row header = sheet.createRow(3);
            for (int i = 0; i < report.columns().size(); i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(report.columns().get(i));
                cell.setCellStyle(headerStyle);
            }
            int rowIndex = 4;
            for (List<Object> values : report.rows()) {
                Row row = sheet.createRow(rowIndex++);
                for (int column = 0; column < values.size(); column++) {
                    writeValue(row.createCell(column), values.get(column), dateStyle, dateTimeStyle, numberStyle);
                }
            }
            header.setHeightInPoints(24);
            sheet.createFreezePane(0, 4);
            if (!report.columns().isEmpty()) {
                sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(
                        3, Math.max(3, rowIndex - 1), 0, report.columns().size() - 1));
            }
            for (int i = 0; i < report.columns().size(); i++) {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(255 * 256, sheet.getColumnWidth(i) + 512));
            }
            Files.createDirectories(target.toAbsolutePath().getParent());
            try (OutputStream output = Files.newOutputStream(target)) {
                workbook.write(output);
            }
            return target;
        } catch (IOException | RuntimeException exception) {
            throw new ExportException("Không thể xuất Excel.", exception);
        }
    }

    private static CellStyle style(Workbook workbook, boolean bold, short color) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(bold);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(color);
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private static void writeValue(Cell cell, Object value, CellStyle date, CellStyle dateTime, CellStyle number) {
        if (value == null) {
            cell.setBlank();
        } else if (value instanceof LocalDate valueDate) {
            cell.setCellValue(DATE.format(valueDate));
            cell.setCellStyle(date);
        } else if (value instanceof LocalDateTime valueDateTime) {
            cell.setCellValue(DATE_TIME.format(valueDateTime));
            cell.setCellStyle(dateTime);
        } else if (value instanceof Number valueNumber) {
            cell.setCellValue(valueNumber.doubleValue());
            cell.setCellStyle(number);
        } else {
            String text = value.toString();
            cell.setCellValue((text.startsWith("=") || text.startsWith("+")
                    || text.startsWith("-") || text.startsWith("@")) ? "'" + text : text);
        }
    }
}
