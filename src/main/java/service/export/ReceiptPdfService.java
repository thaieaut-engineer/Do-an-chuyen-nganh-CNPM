package service.export;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.awt.Color;
import java.io.IOException;
import java.nio.file.*;
import java.time.format.DateTimeFormatter;
import model.billing.BillingModels.PaymentReceipt;

public final class ReceiptPdfService {
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    public Path export(PaymentReceipt r,Path target)throws ExportException{if(r==null||target==null)throw new ExportException("Thiếu dữ liệu biên lai.",null);Document d=new Document(PageSize.A5, thirty(),thirty(),thirty(),thirty());try{Files.createDirectories(target.toAbsolutePath().getParent());PdfWriter.getInstance(d,Files.newOutputStream(target));d.open();BaseFont bf=font();Font regular=new Font(bf,10),bold=new Font(bf,10,Font.BOLD),title=new Font(bf,16,Font.BOLD);Paragraph h=new Paragraph("PHÒNG KHÁM THU CÚC",bold);h.setAlignment(Element.ALIGN_CENTER);d.add(h);Paragraph sub=new Paragraph("Địa chỉ: Chưa cấu hình\nSố điện thoại: Chưa cấu hình",regular);sub.setAlignment(Element.ALIGN_CENTER);d.add(sub);Paragraph t=new Paragraph("BIÊN LAI THU TIỀN",title);t.setAlignment(Element.ALIGN_CENTER);t.setSpacingBefore(14);d.add(t);Paragraph note=new Paragraph("(Dùng cho bệnh viện để thu viện phí)",regular);note.setAlignment(Element.ALIGN_CENTER);d.add(note);table(d,new String[][]{{"Mã giao dịch",Long.toString(r.transactionId()),"Mã hóa đơn",r.invoiceNumber()},{"Bệnh nhân",r.patientName(),"Mã bệnh nhân",r.patientId()},{"Số tiền đã thanh toán",money(r.amount()),"Phương thức",r.paymentMethod()},{"Thời gian thanh toán",r.paidAt().format(DATE),"Mã tham chiếu",safe(r.reference())},{"Thu ngân",safe(r.cashierName()),"Ghi chú",safe(r.note())}},regular,bold);Paragraph amount=new Paragraph("Tổng số tiền thu: "+money(r.amount()),bold);amount.setSpacingBefore(16);d.add(amount);PdfPTable sign=new PdfPTable(2);sign.setWidthPercentage(100);sign.setSpacingBefore(30);cell(sign,"Người nộp tiền\n\n(Ký, họ tên)",regular,Element.ALIGN_CENTER);cell(sign,"Người thu tiền\n\n(Ký, họ tên)",regular,Element.ALIGN_CENTER);d.add(sign);}catch(IOException|DocumentException e){throw new ExportException("Không thể xuất biên lai PDF.",e);}finally{if(d.isOpen())d.close();}return target;}
    private void table(Document d,String[][] rows,Font r,Font b)throws DocumentException{PdfPTable t=new PdfPTable(4);t.setWidthPercentage(100);t.setWidths(new float[]{1.4f,2.2f,1.4f,2.2f});for(String[] row:rows){cell(t,row[0],b,Element.ALIGN_LEFT);cell(t,safe(row[1]),r,Element.ALIGN_LEFT);cell(t,row[2],b,Element.ALIGN_LEFT);cell(t,safe(row[3]),r,Element.ALIGN_LEFT);}d.add(t);}
    private void cell(PdfPTable t,String s,Font f,int a){PdfPCell c=new PdfPCell(new Phrase(s,f));c.setPadding(6);c.setHorizontalAlignment(a);c.setBorderColor(new Color(190,190,190));t.addCell(c);}
    private String money(java.math.BigDecimal n){return String.format(java.util.Locale.forLanguageTag("vi-VN"),"%,.0f VNĐ",n==null?java.math.BigDecimal.ZERO:n);}
    private String safe(String s){return s==null||s.isBlank()?"Chưa có dữ liệu":s;}
    private int thirty(){return 30;}
    private static BaseFont font()throws IOException{for(String s:new String[]{"C:/Windows/Fonts/arial.ttf","C:/Windows/Fonts/tahoma.ttf","/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"}){Path p=Paths.get(s);if(Files.isRegularFile(p))return BaseFont.createFont(p.toString(),BaseFont.IDENTITY_H,BaseFont.EMBEDDED);}throw new IOException("Không tìm thấy font Unicode.");}
}
