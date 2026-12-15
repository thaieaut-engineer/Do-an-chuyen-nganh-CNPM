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
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.Window;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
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
import model.chemical.ChemicalModels.Chemical;
import model.chemical.ChemicalModels.ImportDraft;
import model.chemical.ChemicalModels.ImportLine;
import view.component.MoneyFormat;
import view.component.UIStyle;

final class ChemicalImportDialog extends JDialog {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final ChemicalBUS bus;
    private final AuthenticatedSession session;
    private final Runnable saved;
    private final JComboBox<Chemical> chemical = new JComboBox<>();
    private final JTextField batch = field("Nhập số lô");
    private final JTextField manufacture = field("dd/MM/yyyy");
    private final JTextField expiry = field("dd/MM/yyyy");
    private final JTextField quantity = field("Nhập số lượng");
    private final JTextField unitCost = field("Nhập đơn giá");
    private final JTextField supplier = field("Nhập nhà cung cấp");
    private final JTextField location = field("Nhập vị trí lưu kho");
    private final JTextArea note = new JTextArea();
    private final JLabel amount = new JLabel("0 VNĐ");
    private final JLabel loading = new JLabel("Đang tải danh mục hóa chất...");
    private final DateTimeFormatter backendDate = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    ChemicalImportDialog(Window owner, ChemicalBUS bus, AuthenticatedSession session, Runnable saved) {
        super(owner, "Nhập hóa chất", ModalityType.APPLICATION_MODAL);
        this.bus = bus;
        this.session = session;
        this.saved = saved;
        build();
        loadChemicals();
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
        quantity.getDocument().addDocumentListener(listener);
        unitCost.getDocument().addDocumentListener(listener);
    }

    private JPanel root() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UIStyle.PAGE);
        root.add(header(), BorderLayout.NORTH);
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        addFullWidth(content, section("01. THÔNG TIN LÔ HÓA CHẤT", batchForm()), 0, false);
        addFullWidth(content, section("02. THÔNG TIN NHẬP KHO", importForm()), 1, true);
        addFullWidth(content, section("03. THÔNG TIN BỔ SUNG", noteForm()), 2, true);
        JScrollPane scroll = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UIStyle.PAGE);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        root.add(scroll, BorderLayout.CENTER);
        root.add(footer(), BorderLayout.SOUTH);
        return root;
    }

    private void addFullWidth(JPanel parent, Component child, int row, boolean gap) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = row; c.gridwidth = GridBagConstraints.REMAINDER;
        c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(gap ? 12 : 0, 0, 0, 0);
        parent.add(child, c);
    }

    private JPanel header() {
        JPanel panel = new JPanel(new BorderLayout(12, 0));
        panel.setBackground(UIStyle.NAVY);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Nhập hóa chất");
        title.setFont(UIStyle.TITLE_FONT);
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Ghi nhận thông tin lô hóa chất và cập nhật tồn kho");
        subtitle.setFont(UIStyle.BODY_FONT);
        subtitle.setForeground(new Color(205, 218, 232));
        labels.add(title); labels.add(Box.createVerticalStrut(3)); labels.add(subtitle);
        panel.add(labels, BorderLayout.CENTER);
        JLabel icon = new JLabel("↓");
        icon.setFont(new Font("Segoe UI Symbol", Font.BOLD, 26));
        icon.setForeground(new Color(0x8FE5DF));
        panel.add(icon, BorderLayout.EAST);
        return panel;
    }

    private JPanel batchForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        addField(form, "Hóa chất *", chemical, 0, 0, 1);
        addField(form, "Số lô *", batch, 1, 0, 1);
        addField(form, "Ngày sản xuất", manufacture, 0, 1, 1);
        addField(form, "Hạn sử dụng *", expiry, 1, 1, 1);
        chemical.setPreferredSize(new Dimension(0, 38));
        chemical.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                    int index, boolean selected, boolean focused) {
                String text = value instanceof Chemical c ? c.id() + " - " + c.name() : loading.getText();
                return super.getListCellRendererComponent(list, text, index, selected, focused);
            }
        });
        return form;
    }

    private JPanel importForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        addField(form, "Số lượng nhập *", quantity, 0, 0, 1);
        addField(form, "Đơn giá nhập (VNĐ) *", unitCost, 1, 0, 1);
        addField(form, "Nhà cung cấp", supplier, 0, 1, 1);
        addField(form, "Vị trí lưu kho", location, 1, 1, 1);
        JPanel summary = new JPanel(new BorderLayout());
        summary.setOpaque(false);
        JLabel label = new JLabel("Thành tiền dự kiến");
        label.setFont(UIStyle.LABEL_FONT);
        label.setForeground(UIStyle.TEXT);
        amount.setFont(new Font("Segoe UI", Font.BOLD, 15));
        amount.setForeground(UIStyle.PRIMARY_DARK);
        summary.add(label, BorderLayout.WEST);
        summary.add(amount, BorderLayout.EAST);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 2; c.gridwidth = 2; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(2, 0, 0, 0);
        form.add(summary, c);
        return form;
    }

    private JPanel noteForm() {
        JPanel form = new JPanel(new BorderLayout(0, 6));
        form.setOpaque(false);
        JLabel label = new JLabel("Ghi chú");
        label.setFont(UIStyle.LABEL_FONT);
        label.setForeground(UIStyle.TEXT);
        note.setLineWrap(true); note.setWrapStyleWord(true); note.setFont(UIStyle.BODY_FONT);
        note.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JScrollPane scroll = new JScrollPane(note);
        scroll.setPreferredSize(new Dimension(0, 92));
        scroll.setMinimumSize(new Dimension(0, 80));
        scroll.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER));
        form.add(label, BorderLayout.NORTH); form.add(scroll, BorderLayout.CENTER);
        return form;
    }

    private JPanel section(String title, JPanel content) {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIStyle.BORDER),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 14));
        heading.setForeground(UIStyle.PRIMARY_DARK);
        panel.add(heading, BorderLayout.NORTH); panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private void addField(JPanel parent, String labelText, Component field, int column, int row, int span) {
        JPanel item = new JPanel(new BorderLayout(0, 5));
        item.setOpaque(false);
        JLabel label = new JLabel(labelText);
        label.setFont(UIStyle.LABEL_FONT); label.setForeground(UIStyle.TEXT);
        item.add(label, BorderLayout.NORTH); item.add(field, BorderLayout.CENTER);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = column; c.gridy = row; c.gridwidth = span; c.weightx = span; c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, column == 1 ? 8 : 0, 10, 0);
        parent.add(item, c);
    }

    private JPanel footer() {
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UIStyle.BORDER),
                BorderFactory.createEmptyBorder(9, 18, 10, 18)));
        JLabel hint = new JLabel("Tồn kho chỉ được cập nhật sau khi xác nhận.");
        hint.setForeground(UIStyle.MUTED); footer.add(hint, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); actions.setOpaque(false);
        JButton cancel = new JButton("Hủy");
        JButton confirm = new JButton("Xác nhận nhập kho");
        UIStyle.secondaryButton(cancel); UIStyle.primaryButton(confirm);
        UIStyle.compactButton(cancel, 38); UIStyle.compactButton(confirm, 38);
        cancel.addActionListener(e -> dispose()); confirm.addActionListener(e -> save(confirm));
        actions.add(cancel); actions.add(confirm); footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private void loadChemicals() {
        new SwingWorker<List<Chemical>, Void>() {
            @Override protected List<Chemical> doInBackground() throws Exception {
                return bus.search(session, "", "", 0, 100).rows();
            }
            @Override protected void done() {
                try {
                    DefaultComboBoxModel<Chemical> model = new DefaultComboBoxModel<>();
                    get().forEach(model::addElement);
                    chemical.setModel(model);
                    loading.setText(model.getSize() == 0 ? "Chưa có hóa chất" : "");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    loading.setText("Không tải được danh mục hóa chất");
                } catch (ExecutionException e) {
                    loading.setText("Không tải được danh mục hóa chất");
                    UIStyle.showError(ChemicalImportDialog.this, message(e.getCause()));
                }
            }
        }.execute();
    }

    private void updateAmount() {
        try {
            BigDecimal q = new BigDecimal(quantity.getText().trim());
            BigDecimal p = new BigDecimal(unitCost.getText().trim());
            amount.setText(MoneyFormat.format(q.multiply(p)));
        } catch (Exception ignored) {
            amount.setText("0 VNĐ");
        }
    }

    private void save(JButton button) {
        button.setEnabled(false);
        try {
            Chemical selected = (Chemical) chemical.getSelectedItem();
            if (selected == null) throw new IllegalArgumentException("Hãy chọn hóa chất.");
            LocalDate mfg = parseDate(manufacture.getText(), false);
            LocalDate exp = parseDate(expiry.getText(), true);
            if (mfg != null && mfg.isAfter(exp)) throw new IllegalArgumentException("Ngày sản xuất không được sau hạn sử dụng.");
            BigDecimal q = new BigDecimal(quantity.getText().trim());
            BigDecimal cost = new BigDecimal(unitCost.getText().trim());
            CreatedValues values = new CreatedValues(q, cost);
            bus.createImport(session, new ImportDraft(supplier.getText().trim(), note.getText().trim(),
                    List.of(new ImportLine(selected.id(), batch.getText().trim(), mfg, exp, values.quantity, values.unitCost,
                            location.getText().trim()))));
            if (saved != null) saved.run();
            dispose();
        } catch (Exception e) {
            button.setEnabled(true);
            UIStyle.showError(this, message(e));
        }
    }

    private LocalDate parseDate(String value, boolean required) {
        if (value == null || value.isBlank()) {
            if (required) throw new IllegalArgumentException("Hạn sử dụng là bắt buộc.");
            return null;
        }
        try { return LocalDate.parse(value.trim(), DATE); }
        catch (DateTimeParseException e) { throw new IllegalArgumentException("Ngày phải theo định dạng dd/MM/yyyy."); }
    }

    private JTextField field(String placeholder) {
        JTextField field = new JTextField();
        field.putClientProperty("JTextField.placeholderText", placeholder);
        UIStyle.field(field);
        field.setPreferredSize(new Dimension(0, 38));
        field.setMinimumSize(new Dimension(0, 38));
        return field;
    }

    private String message(Throwable error) {
        return error == null || error.getMessage() == null ? "Không thể nhập hóa chất." : error.getMessage();
    }

    private static final class CreatedValues {
        private final BigDecimal quantity;
        private final BigDecimal unitCost;
        private CreatedValues(BigDecimal quantity, BigDecimal unitCost) {
            if (quantity.signum() <= 0) throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
            if (unitCost.signum() < 0) throw new IllegalArgumentException("Đơn giá không được âm.");
            this.quantity = quantity; this.unitCost = unitCost;
        }
    }
}
