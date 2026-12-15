package view;

import bus.chemical.ChemicalBUS;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.Window;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import model.auth.AuthenticatedSession;
import model.chemical.ChemicalModels.Batch;
import model.chemical.ChemicalModels.Chemical;
import model.chemical.ChemicalModels.ExportDraft;
import view.component.MoneyFormat;
import view.component.UIStyle;

final class ChemicalExportDialog extends JDialog {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final ChemicalBUS bus;
    private final AuthenticatedSession session;
    private final Runnable saved;
    private final JComboBox<Chemical> chemical = new JComboBox<>();
    private final JComboBox<Batch> batch = new JComboBox<>();
    private final JTextField quantity = field("Nhập số lượng");
    private final JTextField unitCost = field("Không bắt buộc");
    private final JTextField recipient = field("Nhập nơi nhận");
    private final JTextArea note = new JTextArea();
    private final JLabel stock = value("Chưa cập nhật");
    private final JLabel expiry = value("Chưa cập nhật");
    private final JLabel unit = value("Chưa cập nhật");
    private final JLabel amount = value("0 VNĐ");
    private List<Chemical> chemicals = List.of();
    private List<Batch> batches = List.of();

    ChemicalExportDialog(Window owner, ChemicalBUS bus, AuthenticatedSession session, Runnable saved) {
        super(owner, "Xuất hóa chất", ModalityType.APPLICATION_MODAL);
        this.bus = bus; this.session = session; this.saved = saved;
        build();
        loadInventory();
    }

    private void build() {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(root());
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setMinimumSize(new Dimension(720, 560));
        setSize(Math.min(900, Math.max(720, screen.width - 120)), Math.min(700, Math.max(560, screen.height - 100)));
        setLocationRelativeTo(getOwner());
        DocumentListener listener = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updateAmount(); }
            @Override public void removeUpdate(DocumentEvent e) { updateAmount(); }
            @Override public void changedUpdate(DocumentEvent e) { updateAmount(); }
        };
        quantity.getDocument().addDocumentListener(listener); unitCost.getDocument().addDocumentListener(listener);
        chemical.addActionListener(e -> filterBatches()); batch.addActionListener(e -> updateInfo());
    }

    private JPanel root() {
        JPanel root = new JPanel(new BorderLayout()); root.setBackground(UIStyle.PAGE);
        root.add(header(), BorderLayout.NORTH);
        JPanel content = new JPanel(new GridBagLayout()); content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        addFullWidth(content, section("01. THÔNG TIN HÓA CHẤT", chemicalForm()), 0, false);
        addFullWidth(content, section("02. THÔNG TIN XUẤT KHO", exportForm()), 1, true);
        addFullWidth(content, section("03. THÔNG TIN BỔ SUNG", noteForm()), 2, true);
        JScrollPane scroll = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null); scroll.getViewport().setBackground(UIStyle.PAGE); scroll.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        root.add(scroll, BorderLayout.CENTER); root.add(footer(), BorderLayout.SOUTH); return root;
    }

    private void addFullWidth(JPanel parent, Component child, int row, boolean gap) {
        GridBagConstraints c = new GridBagConstraints(); c.gridx = 0; c.gridy = row; c.gridwidth = GridBagConstraints.REMAINDER;
        c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(gap ? 12 : 0, 0, 0, 0); parent.add(child, c);
    }

    private JPanel header() {
        JPanel p = new JPanel(new BorderLayout(12, 0)); p.setBackground(UIStyle.NAVY); p.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        JPanel labels = new JPanel(); labels.setOpaque(false); labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Xuất hóa chất"); title.setFont(UIStyle.TITLE_FONT); title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Ghi nhận thông tin xuất hóa chất và cập nhật tồn kho"); subtitle.setFont(UIStyle.BODY_FONT); subtitle.setForeground(new Color(205, 218, 232));
        labels.add(title); labels.add(Box.createVerticalStrut(3)); labels.add(subtitle); p.add(labels, BorderLayout.CENTER);
        JLabel icon = new JLabel("↑"); icon.setFont(new Font("Segoe UI Symbol", Font.BOLD, 26)); icon.setForeground(new Color(0x8FE5DF)); p.add(icon, BorderLayout.EAST); return p;
    }

    private JPanel chemicalForm() {
        JPanel form = new JPanel(new GridBagLayout()); form.setOpaque(false);
        addField(form, "Hóa chất *", chemical, 0, 0, 1); addField(form, "Số lô *", batch, 1, 0, 1);
        chemical.setPreferredSize(new Dimension(0, 38)); batch.setPreferredSize(new Dimension(0, 38));
        chemical.setRenderer(new DefaultListCellRenderer(){@Override public Component getListCellRendererComponent(javax.swing.JList<?> l,Object v,int i,boolean s,boolean f){return super.getListCellRendererComponent(l,v instanceof Chemical c?c.id()+" - "+c.name():"Đang tải...",i,s,f);}});
        batch.setRenderer(new DefaultListCellRenderer(){@Override public Component getListCellRendererComponent(javax.swing.JList<?> l,Object v,int i,boolean s,boolean f){return super.getListCellRendererComponent(l,v instanceof Batch b?b.batchNumber():"Chưa có lô tồn",i,s,f);}});
        JPanel cards = new JPanel(new GridLayout(1, 3, 8, 0)); cards.setOpaque(false);
        cards.add(infoCard("Tồn khả dụng", stock)); cards.add(infoCard("Hạn sử dụng", expiry)); cards.add(infoCard("Đơn vị tính", unit));
        GridBagConstraints c = new GridBagConstraints(); c.gridx=0;c.gridy=1;c.gridwidth=2;c.weightx=1;c.fill=GridBagConstraints.HORIZONTAL;c.insets=new Insets(2,0,0,0);form.add(cards,c); return form;
    }

    private JPanel exportForm() {
        JPanel form = new JPanel(new GridBagLayout()); form.setOpaque(false);
        addField(form,"Số lượng xuất *",quantity,0,0,1); addField(form,"Đơn giá (VNĐ)",unitCost,1,0,1); addField(form,"Nơi nhận",recipient,0,1,2);
        JPanel summary = new JPanel(new BorderLayout()); summary.setOpaque(false); JLabel label=new JLabel("Thành tiền dự kiến");label.setFont(UIStyle.LABEL_FONT);label.setForeground(UIStyle.TEXT);amount.setFont(new Font("Segoe UI",Font.BOLD,15));amount.setForeground(UIStyle.PRIMARY_DARK);summary.add(label,BorderLayout.WEST);summary.add(amount,BorderLayout.EAST);
        GridBagConstraints c=new GridBagConstraints();c.gridx=0;c.gridy=2;c.gridwidth=2;c.weightx=1;c.fill=GridBagConstraints.HORIZONTAL;c.insets=new Insets(2,0,0,0);form.add(summary,c);return form;
    }

    private JPanel noteForm() {
        JPanel p=new JPanel(new BorderLayout(0,6));p.setOpaque(false);JLabel label=new JLabel("Ghi chú");label.setFont(UIStyle.LABEL_FONT);label.setForeground(UIStyle.TEXT);note.setLineWrap(true);note.setWrapStyleWord(true);note.setFont(UIStyle.BODY_FONT);note.setBorder(BorderFactory.createEmptyBorder(8,10,8,10));JScrollPane scroll=new JScrollPane(note);scroll.setPreferredSize(new Dimension(0,92));scroll.setMinimumSize(new Dimension(0,80));scroll.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER));p.add(label,BorderLayout.NORTH);p.add(scroll,BorderLayout.CENTER);return p;
    }

    private JPanel section(String title, JPanel content) { JPanel p=new JPanel(new BorderLayout(0,12));p.setBackground(Color.WHITE);p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIStyle.BORDER),BorderFactory.createEmptyBorder(14,16,14,16)));JLabel h=new JLabel(title);h.setFont(new Font("Segoe UI",Font.BOLD,14));h.setForeground(UIStyle.PRIMARY_DARK);p.add(h,BorderLayout.NORTH);p.add(content,BorderLayout.CENTER);return p; }
    private void addField(JPanel parent,String labelText,Component field,int col,int row,int span){JPanel item=new JPanel(new BorderLayout(0,5));item.setOpaque(false);JLabel label=new JLabel(labelText);label.setFont(UIStyle.LABEL_FONT);label.setForeground(UIStyle.TEXT);item.add(label,BorderLayout.NORTH);item.add(field,BorderLayout.CENTER);GridBagConstraints c=new GridBagConstraints();c.gridx=col;c.gridy=row;c.gridwidth=span;c.weightx=span;c.fill=GridBagConstraints.HORIZONTAL;c.insets=new Insets(0,col==1?8:0,10,0);parent.add(item,c);}
    private JPanel infoCard(String title,JLabel value){JPanel p=new JPanel(new BorderLayout(0,3));p.setBackground(UIStyle.SUBTLE);p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIStyle.BORDER),BorderFactory.createEmptyBorder(7,9,7,9)));JLabel l=new JLabel(title);l.setFont(new Font("Segoe UI",Font.PLAIN,11));l.setForeground(UIStyle.MUTED);p.add(l,BorderLayout.NORTH);p.add(value,BorderLayout.CENTER);return p;}
    private JLabel value(String text){JLabel l=new JLabel(text);l.setFont(new Font("Segoe UI",Font.BOLD,12));l.setForeground(UIStyle.TEXT);return l;}

    private JPanel footer(){JPanel p=new JPanel(new BorderLayout(8,0));p.setBackground(Color.WHITE);p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1,0,0,0,UIStyle.BORDER),BorderFactory.createEmptyBorder(9,18,10,18)));JLabel hint=new JLabel("Tồn kho chỉ được cập nhật sau khi xác nhận.");hint.setForeground(UIStyle.MUTED);p.add(hint,BorderLayout.CENTER);JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));actions.setOpaque(false);JButton cancel=new JButton("Hủy"),confirm=new JButton("Xác nhận xuất kho");UIStyle.secondaryButton(cancel);UIStyle.primaryButton(confirm);UIStyle.compactButton(cancel,38);UIStyle.compactButton(confirm,38);cancel.addActionListener(e->dispose());confirm.addActionListener(e->save(confirm));actions.add(cancel);actions.add(confirm);p.add(actions,BorderLayout.EAST);return p;}

    private void loadInventory(){new SwingWorker<InventoryData,Void>(){@Override protected InventoryData doInBackground()throws Exception{return new InventoryData(bus.search(session,"","",0,100).rows(),bus.batches(session,"","",0,100).rows());}@Override protected void done(){try{InventoryData data=get();chemicals=data.chemicals();batches=data.batches();DefaultComboBoxModel<Chemical> m=new DefaultComboBoxModel<>();chemicals.forEach(m::addElement);chemical.setModel(m);filterBatches();}catch(InterruptedException e){Thread.currentThread().interrupt();UIStyle.showError(ChemicalExportDialog.this,"Không tải được dữ liệu tồn kho.");}catch(ExecutionException e){UIStyle.showError(ChemicalExportDialog.this,message(e.getCause()));}}}.execute();}
    private void filterBatches(){String id=chemical.getSelectedItem() instanceof Chemical c?c.id():null;DefaultComboBoxModel<Batch> m=new DefaultComboBoxModel<>();batches.stream().filter(b->id!=null&&id.equals(b.chemicalId())).forEach(m::addElement);batch.setModel(m);updateInfo();}
    private void updateInfo(){Batch b=batch.getSelectedItem() instanceof Batch x?x:null;Chemical c=chemical.getSelectedItem() instanceof Chemical x?x:null;stock.setText(b==null?"Chưa cập nhật":number(b.stock()));expiry.setText(b==null||b.expiryDate()==null?"Chưa cập nhật":b.expiryDate().format(DATE));unit.setText(c==null?"Chưa cập nhật":safe(c.unit()));}
    private void updateAmount(){try{BigDecimal q=new BigDecimal(quantity.getText().trim()),p=new BigDecimal(unitCost.getText().trim());amount.setText(MoneyFormat.format(q.multiply(p)));}catch(Exception e){amount.setText("0 VNĐ");}}
    private void save(JButton button){button.setEnabled(false);try{Chemical c=(Chemical)chemical.getSelectedItem();Batch b=(Batch)batch.getSelectedItem();if(c==null||b==null)throw new IllegalArgumentException("Hãy chọn hóa chất và số lô.");BigDecimal q=new BigDecimal(quantity.getText().trim());if(q.signum()<=0)throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");BigDecimal cost=unitCost.getText().isBlank()?BigDecimal.ZERO:new BigDecimal(unitCost.getText().trim());if(cost.signum()<0)throw new IllegalArgumentException("Đơn giá không được âm.");bus.createExport(session,new ExportDraft(c.id(),b.batchNumber(),q,cost,recipient.getText().trim(),note.getText().trim()));if(saved!=null)saved.run();dispose();}catch(Exception e){button.setEnabled(true);UIStyle.showError(this,message(e));}}
    private JTextField field(String placeholder){JTextField f=new JTextField();f.putClientProperty("JTextField.placeholderText",placeholder);UIStyle.field(f);f.setPreferredSize(new Dimension(0,38));f.setMinimumSize(new Dimension(0,38));return f;}
    private String number(BigDecimal n){return n==null?"0":n.stripTrailingZeros().toPlainString();}private String safe(String s){return s==null||s.isBlank()?"Chưa cập nhật":s;}private String message(Throwable e){return e==null||e.getMessage()==null?"Không thể xuất hóa chất.":e.getMessage();}
    private record InventoryData(List<Chemical> chemicals, List<Batch> batches) {}
}
