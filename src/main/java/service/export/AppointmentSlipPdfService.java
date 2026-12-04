package service.export;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.awt.Color;
import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import model.appointment.LichHen;

public final class AppointmentSlipPdfService {
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    public Path export(LichHen a,Path target)throws ExportException{if(a==null||target==null)throw new ExportException("Thiếu dữ liệu lịch hẹn.",null);Document d=new Document(PageSize.A4,54,54,46,46);try{Files.createDirectories(target.toAbsolutePath().getParent());PdfWriter.getInstance(d,Files.newOutputStream(target));d.open();BaseFont bf=font();Font regular=new Font(bf,11),bold=new Font(bf,11,Font.BOLD),title=new Font(bf,17,Font.BOLD);PdfPTable head=new PdfPTable(2);head.setWidthPercentage(100);head.setWidths(new float[]{1,1});cell(head,"PHÒNG KHÁM THU CÚC\nĐịa chỉ: Chưa cấu hình\nĐiện thoại: Chưa cấu hình",bold,Element.ALIGN_LEFT);cell(head,"CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM\nĐộc lập - Tự do - Hạnh phúc\n\nNgày "+LocalDate.now().format(DATE),bold,Element.ALIGN_CENTER);d.add(head);Paragraph t=new Paragraph("GIẤY HẸN KHÁM BỆNH",title);t.setAlignment(Element.ALIGN_CENTER);t.setSpacingBefore(22);t.setSpacingAfter(18);d.add(t);table(d,new String[][]{{"Họ và tên bệnh nhân",safe(a.tenBenhNhan())},{"Mã bệnh nhân",safe(a.maBenhNhan())},{"Số điện thoại",safe(a.soDienThoaiBenhNhan())},{"Ngày giờ hẹn",a.thoiGianHen()==null?"Chưa xác định":a.thoiGianHen().format(TIME)},{"Phòng khám / chuyên khoa",safe(a.tenChuyenKhoa())},{"Bác sĩ phụ trách",safe(a.tenBacSi())},{"Mã lịch hẹn",Long.toString(a.maLichHen())}},regular,bold);Paragraph label=new Paragraph("NỘI DUNG LƯU Ý",bold);label.setSpacingBefore(18);d.add(label);Paragraph note=new Paragraph(safe(a.ghiChu()),regular);note.setLeading(18);note.setSpacingBefore(6);d.add(note);Paragraph remind=new Paragraph("Vui lòng đến trước giờ hẹn 15 phút và mang theo giấy tờ tùy thân, thẻ bảo hiểm y tế (nếu có).",regular);remind.setSpacingBefore(24);d.add(remind);PdfPTable sign=new PdfPTable(2);sign.setWidthPercentage(100);sign.setSpacingBefore(45);cell(sign,"Người lập phiếu\n\n(Ký, ghi rõ họ tên)",regular,Element.ALIGN_CENTER);cell(sign,"Bác sĩ phụ trách\n\n(Ký, ghi rõ họ tên)",regular,Element.ALIGN_CENTER);d.add(sign);}catch(IOException|DocumentException e){throw new ExportException("Không thể xuất phiếu hẹn khám PDF.",e);}finally{if(d.isOpen())d.close();}return target;}
    private void table(Document d,String[][] rows,Font r,Font b)throws DocumentException{PdfPTable t=new PdfPTable(2);t.setWidthPercentage(100);t.setWidths(new float[]{2.1f,4.8f});for(String[] row:rows){cell(t,row[0],b,Element.ALIGN_LEFT);cell(t,row[1],r,Element.ALIGN_LEFT);}d.add(t);}
    private void cell(PdfPTable t,String s,Font f,int align){PdfPCell c=new PdfPCell(new Phrase(s,f));c.setPadding(7);c.setHorizontalAlignment(align);c.setBorder(Rectangle.BOTTOM);c.setBorderColor(new Color(180,180,180));t.addCell(c);}
    private String safe(String s){return s==null||s.isBlank()?"Chưa có dữ liệu":s;}
    private static BaseFont font()throws IOException{for(String s:new String[]{"C:/Windows/Fonts/arial.ttf","C:/Windows/Fonts/tahoma.ttf","/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"}){Path p=Paths.get(s);if(Files.isRegularFile(p))return BaseFont.createFont(p.toString(),BaseFont.IDENTITY_H,BaseFont.EMBEDDED);}throw new IOException("Không tìm thấy font Unicode.");}
}
