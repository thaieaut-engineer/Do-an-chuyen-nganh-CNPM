package service.export;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.awt.Color;
import java.io.IOException;
import java.nio.file.*;
import java.time.format.DateTimeFormatter;
import model.billing.BillingModels.InvoiceRow;
import model.fee.FeeModels.Detail;
import model.fee.FeeModels.Line;

/** Xuất hóa đơn/bảng kê chi phí theo mẫu thanh toán của phòng khám. */
public final class InvoicePdfService {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color GREEN = new Color(34, 139, 42);
    private static final Color LIGHT_GREEN = new Color(235, 248, 235);

    public Path export(InvoiceRow invoice, Detail fee, Path target) throws ExportException {
        if (invoice == null || fee == null || target == null) throw new ExportException("Thiếu dữ liệu hóa đơn.", null);
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        try {
            Files.createDirectories(target.toAbsolutePath().getParent());
            PdfWriter.getInstance(document, Files.newOutputStream(target));
            document.open();
            BaseFont base = font();
            Font regular = new Font(base, 9, Font.NORMAL), bold = new Font(base, 9, Font.BOLD);
            Font title = new Font(base, 15, Font.BOLD), section = new Font(base, 10, Font.BOLD, GREEN);
            header(document, regular, bold);
            Paragraph heading = new Paragraph("BẢNG KÊ CHI PHÍ KHÁM BỆNH, CHỮA BỆNH", title);
            heading.setAlignment(Element.ALIGN_CENTER); heading.setSpacingBefore(10); heading.setSpacingAfter(8); document.add(heading);
            addSection(document, "I. THÔNG TIN HÓA ĐƠN VÀ BỆNH NHÂN", section);
            info(document, new String[][]{{"Mã hóa đơn", invoice.number()}, {"Mã phiếu phí", Long.toString(invoice.feeId())}, {"Mã bệnh nhân", invoice.patientId()}, {"Họ tên", invoice.patientName()}, {"Ngày lập", invoice.issuedAt().format(DATE)}, {"Mã lượt khám", Long.toString(fee.visitId())}}, regular, bold);
            addSection(document, "II. CHI PHÍ KHÁM, DỊCH VỤ VÀ THUỐC", section);
            PdfPTable table = new PdfPTable(6); table.setWidthPercentage(100); table.setWidths(new float[]{1.0f, 2.6f, .8f, 1.2f, 1.4f, .8f});
            for (String header : new String[]{"Loại", "Nội dung", "SL", "Đơn giá", "Thành tiền", "BHYT"}) cell(table, header, bold, Element.ALIGN_CENTER, LIGHT_GREEN);
            for (Line line : fee.lines()) { cell(table, value(line.type()), regular, Element.ALIGN_LEFT, Color.WHITE); cell(table, value(line.description()), regular, Element.ALIGN_LEFT, Color.WHITE); cell(table, quantity(line.quantity()), regular, Element.ALIGN_CENTER, Color.WHITE); cell(table, money(line.unitPrice()), regular, Element.ALIGN_RIGHT, Color.WHITE); cell(table, money(line.amount()), regular, Element.ALIGN_RIGHT, Color.WHITE); cell(table, line.covered() ? "Có" : "Không", regular, Element.ALIGN_CENTER, Color.WHITE); }
            document.add(table);
            addSection(document, "III. TỔNG HỢP THANH TOÁN", section);
            info(document, new String[][]{{"Tổng chi phí", money(invoice.total())}, {"Khấu trừ BHYT", money(invoice.insurance())}, {"Tổng tiền phải thanh toán", money(invoice.patientPay())}, {"Đã thanh toán", money(invoice.paid())}, {"Còn phải thu", money(invoice.remaining())}, {"Trạng thái", value(invoice.status())}}, regular, bold);
            PdfPTable sign = new PdfPTable(2); sign.setWidthPercentage(100); sign.setSpacingBefore(20); sign.setWidths(new float[]{1,1}); cell(sign,"",regular,Element.ALIGN_CENTER,Color.WHITE); cell(sign,"NGƯỜI LẬP / THU NGÂN",bold,Element.ALIGN_CENTER,Color.WHITE); cell(sign,"",regular,Element.ALIGN_CENTER,Color.WHITE); cell(sign,"(Ký, ghi rõ họ tên)",regular,Element.ALIGN_CENTER,Color.WHITE); document.add(sign);
        } catch (IOException | DocumentException e) { throw new ExportException("Không thể xuất hóa đơn PDF.", e); }
        finally { if (document.isOpen()) document.close(); }
        return target;
    }
    private void header(Document d, Font regular, Font bold) throws DocumentException { PdfPTable t=new PdfPTable(1);t.setWidthPercentage(100);cell(t,"PHÒNG KHÁM THU CÚC",bold,Element.ALIGN_LEFT,LIGHT_GREEN);cell(t,"Địa chỉ: Chưa cấu hình",regular,Element.ALIGN_LEFT,Color.WHITE);cell(t,"Số điện thoại: Chưa cấu hình",regular,Element.ALIGN_LEFT,Color.WHITE);d.add(t); }
    private void addSection(Document d,String text,Font f)throws DocumentException{Paragraph p=new Paragraph(text,f);p.setSpacingBefore(9);p.setSpacingAfter(5);d.add(p);}
    private void info(Document d,String[][] v,Font r,Font b)throws DocumentException{PdfPTable t=new PdfPTable(4);t.setWidthPercentage(100);t.setWidths(new float[]{1.5f,2.1f,1.5f,2.1f});for(int i=0;i<v.length;i+=2){String[] a=v[i],z=i+1<v.length?v[i+1]:new String[]{"",""};cell(t,a[0]+":",b,Element.ALIGN_LEFT,Color.WHITE);cell(t,value(a[1]),r,Element.ALIGN_LEFT,Color.WHITE);cell(t,z[0].isBlank()?"":z[0]+":",b,Element.ALIGN_LEFT,Color.WHITE);cell(t,value(z[1]),r,Element.ALIGN_LEFT,Color.WHITE);}d.add(t);}
    private void cell(PdfPTable t,String text,Font f,int align,Color bg){PdfPCell c=new PdfPCell(new Phrase(text,f));c.setHorizontalAlignment(align);c.setPadding(4);c.setBorder(Rectangle.BOTTOM);c.setBorderColor(new Color(210,220,210));c.setBackgroundColor(bg);t.addCell(c);}
    private String value(String s){return s==null||s.isBlank()?"Chưa có dữ liệu":s;}
    private String money(java.math.BigDecimal n){return n==null?"0 VNĐ":String.format(java.util.Locale.forLanguageTag("vi-VN"),"%,.0f VNĐ",n);}
    private String quantity(java.math.BigDecimal n){return n==null?"0":n.stripTrailingZeros().toPlainString();}
    private static BaseFont font() throws IOException{for(String s:new String[]{"C:/Windows/Fonts/arial.ttf","C:/Windows/Fonts/tahoma.ttf","/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"}){Path p=Paths.get(s);if(Files.isRegularFile(p))return BaseFont.createFont(p.toString(),BaseFont.IDENTITY_H,BaseFont.EMBEDDED);}throw new IOException("Không tìm thấy font Unicode.");}
}
