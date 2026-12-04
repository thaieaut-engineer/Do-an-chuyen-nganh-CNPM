package view;

import java.awt.*;
import java.awt.print.PrinterException;
import java.io.File;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.warehouse.WarehouseModels.*;
import service.export.*;
import view.component.MoneyFormat;
import view.component.UIStyle;

final class WarehouseReceiptDialog extends JDialog {
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final ReceiptDetail detail;
    WarehouseReceiptDialog(Window owner,ReceiptDetail detail){super(owner,"Chi tiết phiếu "+detail.receipt().number(),ModalityType.APPLICATION_MODAL);this.detail=detail;setDefaultCloseOperation(DISPOSE_ON_CLOSE);setContentPane(content());setSize(980,620);setLocationRelativeTo(null);}
    private JPanel content(){Receipt r=detail.receipt();JPanel root=new JPanel(new BorderLayout(0,10));root.setBackground(Color.WHITE);root.setBorder(BorderFactory.createEmptyBorder(15,17,14,17));JPanel header=new JPanel(new GridLayout(0,3,12,6));header.setOpaque(false);for(String s:new String[]{"Mã phiếu: "+r.number(),"Ngày: "+(r.date()==null?"—":DATE.format(r.date())),"Loại phiếu: "+("Nhap".equals(r.kind())?"Nhập kho":"Xuất kho"),"Người lập: "+safe(r.employeeName()),"Đối tác/người nhận: "+safe(r.counterparty()),"Trạng thái: "+safe(r.status()),"Số dòng thuốc: "+r.medicineLineCount(),"Dòng hóa chất: "+r.chemicalLineCount(),"Tổng tiền: "+money(r.total())})header.add(new JLabel(s));root.add(header,BorderLayout.NORTH);DefaultTableModel m=new DefaultTableModel(new Object[]{"Mã thuốc","Tên thuốc","Mã lô","Số lượng","Đơn giá","Thành tiền"},0){public boolean isCellEditable(int a,int b){return false;}};for(ReceiptLine l:detail.medicineLines())m.addRow(new Object[]{l.medicineId(),l.medicineName(),l.batchNumber(),number(l.quantity()),money(l.unitCost()),money(l.lineTotal())});JTable table=new JTable(m);UIStyle.table(table);table.setRowHeight(34);root.add(new JScrollPane(table),BorderLayout.CENTER);JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));actions.setOpaque(false);JButton pdf=new JButton("PDF"),print=new JButton("In"),close=new JButton("Đóng");UIStyle.dangerButton(pdf);UIStyle.lightInfoButton(print);UIStyle.secondaryButton(close);pdf.addActionListener(e->exportPdf());print.addActionListener(e->printReceipt());close.addActionListener(e->dispose());actions.add(pdf);actions.add(print);actions.add(close);root.add(actions,BorderLayout.SOUTH);return root;}
    private void exportPdf(){JFileChooser c=new JFileChooser();c.setSelectedFile(new File("phieu-kho-"+detail.receipt().number()+".pdf"));if(c.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;Path p=c.getSelectedFile().toPath();if(!p.toString().toLowerCase().endsWith(".pdf"))p=p.resolveSibling(p.getFileName()+".pdf");try{new WarehouseReceiptPdfService().export(detail,p);UIStyle.showSuccess(this,"Đã xuất PDF: "+p.getFileName());}catch(ExportException e){UIStyle.showError(this,"Không thể xuất PDF: "+e.getMessage());}}
    private void printReceipt(){JTextArea a=new JTextArea(text());a.setFont(new Font(Font.MONOSPACED,Font.PLAIN,10));try{new PrintService().print(a);}catch(PrinterException e){UIStyle.showError(this,"Không thể in phiếu kho: "+e.getMessage());}}
    private String text(){Receipt r=detail.receipt();StringBuilder s=new StringBuilder("PHIẾU ").append("Nhap".equals(r.kind())?"NHẬP KHO":"XUẤT KHO").append("\n==============================\nMã phiếu: ").append(r.number()).append("\nNgười lập: ").append(safe(r.employeeName())).append("\nTổng tiền: ").append(money(r.total())).append("\n\nCHI TIẾT\n");for(ReceiptLine l:detail.medicineLines())s.append("- ").append(l.medicineName()).append(" | Lô: ").append(l.batchNumber()).append(" | SL: ").append(number(l.quantity())).append(" | Đơn giá: ").append(money(l.unitCost())).append(" | Thành tiền: ").append(money(l.lineTotal())).append('\n');return s.toString();}
    private String money(java.math.BigDecimal n){return MoneyFormat.format(n);}
    private String number(java.math.BigDecimal n){return n==null?"0":n.stripTrailingZeros().toPlainString();}
    private String safe(String s){return s==null||s.isBlank()?"Chưa có dữ liệu":s;}
}
