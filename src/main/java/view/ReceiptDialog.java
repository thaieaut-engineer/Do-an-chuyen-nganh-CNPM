package view;

import java.awt.*;
import java.awt.print.PrinterException;
import java.io.File;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import model.billing.BillingModels.PaymentReceipt;
import service.export.*;
import view.component.UIStyle;

final class ReceiptDialog extends JDialog {
    private final PaymentReceipt receipt;
    ReceiptDialog(Window owner,PaymentReceipt receipt){super(owner,"Biên lai thu tiền",ModalityType.APPLICATION_MODAL);this.receipt=receipt;setDefaultCloseOperation(DISPOSE_ON_CLOSE);setContentPane(content());setSize(650,470);setLocationRelativeTo(null);}
    private JPanel content(){JPanel root=new JPanel(new BorderLayout(0,14));root.setBackground(Color.WHITE);root.setBorder(BorderFactory.createEmptyBorder(20,24,16,24));JLabel title=new JLabel("BIÊN LAI THU TIỀN",SwingConstants.CENTER);title.setFont(new Font("Segoe UI",Font.BOLD,22));title.setForeground(MainFrame.TEXT);root.add(title,BorderLayout.NORTH);JPanel info=new JPanel(new GridLayout(0,2,12,12));info.setBackground(new Color(0xF5F8FA));info.setBorder(BorderFactory.createEmptyBorder(18,18,18,18));add(info,"Mã giao dịch",Long.toString(receipt.transactionId()));add(info,"Mã hóa đơn",receipt.invoiceNumber());add(info,"Bệnh nhân",receipt.patientName()+" ("+receipt.patientId()+")");add(info,"Số tiền đã thanh toán",money(receipt.amount()));add(info,"Phương thức thanh toán",receipt.paymentMethod());add(info,"Thời gian thanh toán",receipt.paidAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));add(info,"Thông tin thu ngân",receipt.cashierName()+" ("+receipt.cashierId()+")");add(info,"Mã tham chiếu",safe(receipt.reference()));root.add(info,BorderLayout.CENTER);JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));actions.setOpaque(false);JButton pdf=new JButton("PDF"),print=new JButton("In"),close=new JButton("Đóng");UIStyle.dangerButton(pdf);UIStyle.lightInfoButton(print);UIStyle.secondaryButton(close);pdf.addActionListener(e->exportPdf());print.addActionListener(e->printReceipt());close.addActionListener(e->dispose());actions.add(pdf);actions.add(print);actions.add(close);root.add(actions,BorderLayout.SOUTH);return root;}
    private void add(JPanel p,String label,String value){p.add(new JLabel("<html><b>"+label+"</b><br>"+safe(value)+"</html>"));}
    private void exportPdf(){JFileChooser c=new JFileChooser();c.setSelectedFile(new File("bien-lai-"+receipt.transactionId()+".pdf"));if(c.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;Path p=c.getSelectedFile().toPath();if(!p.toString().toLowerCase().endsWith(".pdf"))p=p.resolveSibling(p.getFileName()+".pdf");try{new ReceiptPdfService().export(receipt,p);UIStyle.showSuccess(this,"Đã xuất PDF: "+p.getFileName());}catch(ExportException e){UIStyle.showError(this,e.getMessage());}}
    private void printReceipt(){JTextArea a=new JTextArea(text());a.setFont(new Font(Font.MONOSPACED,Font.PLAIN,10));try{new PrintService().print(a);}catch(PrinterException e){UIStyle.showError(this,"Không thể in biên lai: "+e.getMessage());}}
    private String text(){return "BIÊN LAI THU TIỀN\n==============================\nMã giao dịch: "+receipt.transactionId()+"\nMã hóa đơn: "+receipt.invoiceNumber()+"\nBệnh nhân: "+receipt.patientName()+" ("+receipt.patientId()+")\nSố tiền đã thanh toán: "+money(receipt.amount())+"\nPhương thức thanh toán: "+receipt.paymentMethod()+"\nThời gian thanh toán: "+receipt.paidAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))+"\nThông tin thu ngân: "+receipt.cashierName()+" ("+receipt.cashierId()+")\n";}
    private String money(java.math.BigDecimal n){return view.component.MoneyFormat.format(n);}
    private String safe(String s){return s==null||s.isBlank()?"Chưa có dữ liệu":s;}
}
