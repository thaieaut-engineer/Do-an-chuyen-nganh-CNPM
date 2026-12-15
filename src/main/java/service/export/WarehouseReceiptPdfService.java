package service.export;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.awt.Color;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import model.warehouse.WarehouseModels.*;

public final class WarehouseReceiptPdfService {
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    public Path export(ReceiptDetail detail,Path target)throws ExportException{
        if(detail==null||target==null)throw new ExportException("Thiếu dữ liệu phiếu kho.",null);
        Receipt r=detail.receipt(); Document d=new Document(PageSize.A4,36,36,36,36);
        try{Files.createDirectories(target.toAbsolutePath().getParent());PdfWriter.getInstance(d,Files.newOutputStream(target));d.open();
            BaseFont bf=font();Font n=new Font(bf,9),b=new Font(bf,9,Font.BOLD),t=new Font(bf,15,Font.BOLD);
            d.add(new Paragraph("ĐƠN VỊ: PHÒNG KHÁM THU CÚC\nBộ phận: Kho",b));
            Paragraph h=new Paragraph("PHIẾU "+("Nhap".equals(r.kind())?"NHẬP KHO":"XUẤT KHO"),t);h.setAlignment(Element.ALIGN_CENTER);h.setSpacingBefore(12);d.add(h);
            Paragraph date=new Paragraph("Ngày: "+(r.date()==null?"Chưa xác định":r.date().format(DATE))+"\nSố: "+r.number(),n);date.setAlignment(Element.ALIGN_CENTER);d.add(date);info(d,r,n,b);medicineTable(d,detail,n,b);chemicalTable(d,detail,n,b);
            Paragraph total=new Paragraph("Tổng giá trị ghi nhận: "+money(r.total()),b);total.setAlignment(Element.ALIGN_RIGHT);total.setSpacingBefore(10);d.add(total);
            PdfPTable sign=new PdfPTable(4);sign.setWidthPercentage(100);sign.setSpacingBefore(35);for(String s:new String[]{"Người nhận hàng\n(Ký, họ tên)","Thủ kho\n(Ký, họ tên)","Kế toán trưởng\n(Ký, họ tên)","Giám đốc\n(Ký, họ tên)"})cell(sign,s,n,Element.ALIGN_CENTER,Color.WHITE);d.add(sign);
        }catch(IOException|DocumentException e){throw new ExportException("Không thể xuất phiếu kho PDF.",e);}finally{if(d.isOpen())d.close();}return target;
    }
    private void medicineTable(Document d,ReceiptDetail detail,Font n,Font b)throws DocumentException{PdfPTable t=new PdfPTable(7);t.setWidthPercentage(100);t.setWidths(new float[]{.5f,1.3f,2.5f,.9f,1f,1.2f,1.3f});for(String h:new String[]{"STT","Mã thuốc","Tên thuốc","Số lô","SL","Đơn giá","Thành tiền"})cell(t,h,b,Element.ALIGN_CENTER,new Color(235,245,240));int i=1;for(ReceiptLine l:detail.medicineLines()){cell(t,Integer.toString(i++),n,Element.ALIGN_CENTER,Color.WHITE);cell(t,safe(l.medicineId()),n,Element.ALIGN_LEFT,Color.WHITE);cell(t,safe(l.medicineName()),n,Element.ALIGN_LEFT,Color.WHITE);cell(t,safe(l.batchNumber()),n,Element.ALIGN_LEFT,Color.WHITE);cell(t,number(l.quantity()),n,Element.ALIGN_RIGHT,Color.WHITE);cell(t,money(l.unitCost()),n,Element.ALIGN_RIGHT,Color.WHITE);cell(t,money(l.lineTotal()),n,Element.ALIGN_RIGHT,Color.WHITE);}d.add(new Paragraph("CHI TIẾT THUỐC",b));d.add(t);}
    private void chemicalTable(Document d,ReceiptDetail detail,Font n,Font b)throws DocumentException{if(detail.chemicalLines().isEmpty())return;PdfPTable t=new PdfPTable(7);t.setWidthPercentage(100);t.setWidths(new float[]{.5f,1.3f,2.5f,1.2f,1f,1.2f,1.3f});for(String h:new String[]{"STT","Mã hóa chất","Tên hóa chất","Số lô","SL","Đơn giá","Thành tiền"})cell(t,h,b,Element.ALIGN_CENTER,new Color(235,245,240));int i=1;for(ChemicalReceiptLine l:detail.chemicalLines()){cell(t,Integer.toString(i++),n,Element.ALIGN_CENTER,Color.WHITE);cell(t,safe(l.chemicalId()),n,Element.ALIGN_LEFT,Color.WHITE);cell(t,safe(l.chemicalName()),n,Element.ALIGN_LEFT,Color.WHITE);cell(t,safe(l.batchNumber()),n,Element.ALIGN_LEFT,Color.WHITE);cell(t,number(l.quantity()),n,Element.ALIGN_RIGHT,Color.WHITE);cell(t,money(l.unitCost()),n,Element.ALIGN_RIGHT,Color.WHITE);cell(t,money(l.lineTotal()),n,Element.ALIGN_RIGHT,Color.WHITE);}d.add(new Paragraph("CHI TIẾT HÓA CHẤT",b));d.add(t);}
    private void info(Document d,Receipt r,Font n,Font b)throws DocumentException{PdfPTable t=new PdfPTable(2);t.setWidthPercentage(100);for(String[] x:new String[][]{{"Mã phiếu",r.number()},{"Ngày lập",r.date()==null?"Chưa xác định":r.date().format(DATE)},{"Người lập phiếu",safe(r.employeeName())},{"Nhà cung cấp/người nhận",safe(r.counterparty())},{"Trạng thái",status(r.status())}}){cell(t,x[0],b,Element.ALIGN_LEFT,Color.WHITE);cell(t,x[1],n,Element.ALIGN_LEFT,Color.WHITE);}d.add(t);}
    private void cell(PdfPTable t,String s,Font f,int a,Color bg){PdfPCell c=new PdfPCell(new Phrase(s,f));c.setPadding(5);c.setHorizontalAlignment(a);c.setBackgroundColor(bg);c.setBorderColor(new Color(190,200,190));t.addCell(c);}
    private String status(String s){if(s==null)return "Chưa cập nhật";return switch(s){case "DaXacNhan"->"Đã xác nhận";case "ChoXacNhan","Nhap"->"Chờ xác nhận";case "DaHuy"->"Đã hủy";default->s;};}
    private String money(BigDecimal n){return String.format(Locale.forLanguageTag("vi-VN"),"%,.0f VNĐ",n==null?BigDecimal.ZERO:n);}
    private String number(BigDecimal n){return n==null?"0":n.stripTrailingZeros().toPlainString();}
    private String safe(String s){return s==null||s.isBlank()?"Chưa có dữ liệu":s;}
    private static BaseFont font()throws IOException,DocumentException{for(String s:new String[]{"C:/Windows/Fonts/arial.ttf","C:/Windows/Fonts/tahoma.ttf","/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"}){Path p=Paths.get(s);if(Files.isRegularFile(p))return BaseFont.createFont(p.toString(),BaseFont.IDENTITY_H,BaseFont.EMBEDDED);}throw new IOException("Không tìm thấy font Unicode.");}
}
