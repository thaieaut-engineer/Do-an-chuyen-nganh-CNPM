package view;

import bus.warehouse.WarehouseBUS;
import bus.warehouse.WarehouseException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import model.auth.AuthenticatedSession;
import model.warehouse.WarehouseModels.CreatedReceipt;
import model.warehouse.WarehouseModels.ImportDraft;
import model.warehouse.WarehouseModels.ImportLineDraft;
import model.warehouse.WarehouseModels.Medicine;
import model.warehouse.WarehouseModels.Page;
import view.component.MoneyFormat;
import view.component.UIStyle;

final class ImportDialog extends JDialog {
    private static final Logger LOGGER = Logger.getLogger(ImportDialog.class.getName());
    private final AuthenticatedSession session;
    private final WarehouseBUS warehouseBUS;
    private final Runnable onSaved;
    private final JTextField supplierField = new JTextField();
    private final JSpinner receiptDate = new JSpinner(new SpinnerDateModel());
    private final JTextArea noteField = new JTextArea(2, 30);
    private final JComboBox<MedicineChoice> medicineSelector = new JComboBox<>();
    private final JTextField batchNumberField = new JTextField();
    private final JSpinner manufactureDate = new JSpinner(new SpinnerDateModel());
    private final JSpinner expiryDate = new JSpinner(new SpinnerDateModel());
    private final JTextField quantityField = new JTextField();
    private final JTextField unitCostField = new JTextField();
    private final JTextField locationField = new JTextField();
    private final JLabel lineAmount = new JLabel("0 ₫");
    private final JLabel summary = new JLabel("0 dòng · 0 đơn vị · 0 ₫");
    private final JLabel message = new JLabel("Đang tải danh mục thuốc...");
    private final JButton addLineButton = new JButton("Thêm dòng thuốc");
    private final JButton clearLineButton = new JButton("Làm mới");
    private final JButton removeLineButton = new JButton("Xóa dòng");
    private final JButton editLineButton = new JButton("Sửa dòng");
    private final JButton saveButton = new JButton("Xác nhận phiếu nhập");
    private final DefaultTableModel lineModel = new DefaultTableModel(new Object[]{
            "Mã thuốc", "Tên thuốc", "Số lô", "Ngày SX", "Hạn SD", "Số lượng", "Đơn giá", "Thành tiền", "Vị trí"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable lineTable = new JTable(lineModel);
    private final List<ImportLineDraft> lines = new ArrayList<>();
    private final List<MedicineChoice> medicines = new ArrayList<>();
    private boolean saving;

    ImportDialog(java.awt.Window owner, AuthenticatedSession session, WarehouseBUS warehouseBUS, Runnable onSaved) {
        super(owner, "Tạo phiếu nhập thuốc", ModalityType.APPLICATION_MODAL);
        this.session = session;
        this.warehouseBUS = warehouseBUS;
        this.onSaved = onSaved;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        configureDates();
        setContentPane(createContent());
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setMinimumSize(new Dimension(780, 600));
        setSize(Math.min(1120, Math.max(780, screen.width - 80)), Math.min(760, Math.max(600, screen.height - 80)));
        setLocationRelativeTo(owner);
        getRootPane().setDefaultButton(saveButton);
        loadMedicines();
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UIStyle.PAGE);
        root.add(header(), BorderLayout.NORTH);
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(14, 18, 14, 18));
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(card("01. THÔNG TIN PHIẾU NHẬP", receiptFields()));
        content.add(Box.createVerticalStrut(10));
        content.add(card("02. THÔNG TIN LÔ THUỐC", batchFields()));
        content.add(Box.createVerticalStrut(10));
        content.add(card("03. DANH SÁCH THUỐC NHẬP", tablePanel()));
        JScrollPane scroll = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UIStyle.PAGE);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(7, 0));
        root.add(scroll, BorderLayout.CENTER);
        root.add(footer(), BorderLayout.SOUTH);
        return root;
    }

    private JPanel header() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIStyle.NAVY);
        header.setBorder(new EmptyBorder(12, 18, 10, 18));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Tạo phiếu nhập thuốc");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Ghi nhận lô thuốc mới và cập nhật số lượng tồn kho");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(205, 218, 232));
        labels.add(title);
        labels.add(Box.createVerticalStrut(4));
        labels.add(subtitle);
        header.add(labels, BorderLayout.CENTER);
        JLabel icon = new JLabel("▣");
        icon.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 24));
        icon.setForeground(new Color(0x8FE5DF));
        header.add(icon, BorderLayout.EAST);
        return header;
    }

    private JPanel receiptFields() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 8));
        wrapper.setOpaque(false);
        JPanel fields = new JPanel(new GridLayout(1, 2, 12, 0));
        fields.setOpaque(false);
        fields.add(field("Nhà cung cấp", supplierField, "Nhập tên nhà cung cấp..."));
        fields.add(field("Ngày nhập", receiptDate, null));
        wrapper.add(fields, BorderLayout.NORTH);
        noteField.setLineWrap(true);
        noteField.setWrapStyleWord(true);
        noteField.putClientProperty("JTextArea.placeholderText", "Nhập ghi chú phiếu nhập (không bắt buộc)...");
        UIStyle.textArea(noteField);
        JScrollPane noteScroll = new JScrollPane(noteField);
        noteScroll.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER));
        noteScroll.setPreferredSize(new Dimension(0, 62));
        wrapper.add(field("Ghi chú", noteScroll, null), BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel batchFields() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 8));
        wrapper.setOpaque(false);
        JPanel fields = new JPanel(new GridLayout(2, 4, 10, 8));
        fields.setOpaque(false);
        fields.add(field("Thuốc *", medicineSelector, null));
        fields.add(field("Số lô *", batchNumberField, "Nhập số lô..."));
        fields.add(field("Ngày sản xuất", manufactureDate, null));
        fields.add(field("Hạn sử dụng *", expiryDate, null));
        fields.add(field("Số lượng *", quantityField, "Số nguyên dương"));
        fields.add(field("Đơn giá nhập *", unitCostField, "VNĐ / đơn vị"));
        fields.add(field("Vị trí lưu trữ", locationField, "Ví dụ: Kệ A-01"));
        JPanel amount = field("Thành tiền", lineAmount, null);
        wrapper.add(fields, BorderLayout.NORTH);
        JPanel actions = new JPanel(new BorderLayout(8, 0));
        actions.setOpaque(false);
        actions.add(amount, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        styleSecondary(clearLineButton);
        styleSecondary(addLineButton);
        clearLineButton.addActionListener(e -> clearLineInputs());
        addLineButton.addActionListener(e -> addLine());
        buttons.add(clearLineButton);
        buttons.add(addLineButton);
        actions.add(buttons, BorderLayout.EAST);
        wrapper.add(actions, BorderLayout.SOUTH);
        quantityField.getDocument().addDocumentListener(new SimpleDocumentListener(this::updateLineAmount));
        unitCostField.getDocument().addDocumentListener(new SimpleDocumentListener(this::updateLineAmount));
        return wrapper;
    }

    private JPanel tablePanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        JLabel emptyHint = new JLabel("Chưa có thuốc trong phiếu. Hãy chọn thuốc và thêm dòng nhập.");
        emptyHint.setForeground(UIStyle.MUTED);
        actions.add(emptyHint, BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        styleSecondary(editLineButton);
        styleDanger(removeLineButton);
        editLineButton.setEnabled(false);
        removeLineButton.setEnabled(false);
        editLineButton.addActionListener(e -> editSelectedLine());
        removeLineButton.addActionListener(e -> removeLine());
        buttons.add(editLineButton);
        buttons.add(removeLineButton);
        actions.add(buttons, BorderLayout.EAST);
        panel.add(actions, BorderLayout.NORTH);
        UIStyle.table(lineTable);
        lineTable.setRowHeight(34);
        lineTable.setAutoCreateRowSorter(true);
        lineTable.setFillsViewportHeight(true);
        lineTable.getSelectionModel().addListSelectionListener(e -> updateLineActions());
        JScrollPane tableScroll = new JScrollPane(lineTable);
        tableScroll.setPreferredSize(new Dimension(0, 190));
        tableScroll.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER));
        panel.add(tableScroll, BorderLayout.CENTER);
        JPanel totals = new JPanel(new BorderLayout());
        totals.setOpaque(false);
        summary.setForeground(UIStyle.PRIMARY_DARK);
        summary.setFont(new Font("Segoe UI", Font.BOLD, 12));
        totals.add(summary, BorderLayout.EAST);
        panel.add(totals, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel footer() {
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UIStyle.BORDER),
                new EmptyBorder(9, 18, 10, 18)));
        message.setForeground(UIStyle.MUTED);
        footer.add(message, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton cancel = new JButton("Hủy");
        styleSecondary(cancel);
        UIStyle.primaryButton(saveButton);
        UIStyle.compactButton(saveButton);
        cancel.addActionListener(e -> dispose());
        saveButton.addActionListener(e -> save());
        actions.add(cancel);
        actions.add(saveButton);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private JPanel card(String title, java.awt.Component content) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIStyle.BORDER),
                new EmptyBorder(12, 14, 12, 14)));
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        heading.setForeground(UIStyle.PRIMARY_DARK);
        card.add(heading, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel field(String title, java.awt.Component component, String placeholder) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(new Font("Segoe UI", Font.BOLD, 11));
        label.setForeground(UIStyle.TEXT);
        panel.add(label, BorderLayout.NORTH);
        if (component instanceof JTextField text) {
            UIStyle.field(text);
            UIStyle.compactComponent(text, UIStyle.CONTROL_HEIGHT);
            if (placeholder != null) text.putClientProperty("JTextField.placeholderText", placeholder);
        } else if (component instanceof JComboBox<?> combo) {
            UIStyle.comboBox(combo);
            UIStyle.compactComponent(combo, UIStyle.CONTROL_HEIGHT);
        } else if (component instanceof JSpinner spinner) {
            UIStyle.dateSpinner(spinner, "dd/MM/yyyy");
            UIStyle.compactComponent(spinner, UIStyle.CONTROL_HEIGHT);
        }
        panel.add(component, BorderLayout.CENTER);
        return panel;
    }

    private void configureDates() {
        UIStyle.dateSpinner(receiptDate, "dd/MM/yyyy");
        UIStyle.dateSpinner(manufactureDate, "dd/MM/yyyy");
        UIStyle.dateSpinner(expiryDate, "dd/MM/yyyy");
        Date today = Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant());
        receiptDate.setValue(today);
        manufactureDate.setValue(today);
        expiryDate.setValue(today);
    }

    private void loadMedicines() {
        new SwingWorker<Page<Medicine>, Void>() {
            @Override protected Page<Medicine> doInBackground() throws WarehouseException {
                return warehouseBUS.searchMedicines(session, "", "DangSuDung", 0, 100);
            }
            @Override protected void done() {
                try {
                    medicines.clear();
                    medicines.addAll(get().rows().stream().map(MedicineChoice::new).toList());
                    medicineSelector.removeAllItems();
                    medicines.forEach(medicineSelector::addItem);
                    message.setText(medicines.isEmpty() ? "Chưa có thuốc đang sử dụng trong danh mục." : " ");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError(e);
                } catch (ExecutionException e) {
                    showError(e.getCause());
                }
            }
        }.execute();
    }

    private void addLine() {
        try {
            MedicineChoice selected = (MedicineChoice) medicineSelector.getSelectedItem();
            if (selected == null) throw new IllegalArgumentException("Vui lòng chọn thuốc trong danh mục.");
            String batch = batchNumberField.getText().trim();
            if (batch.isBlank()) throw new IllegalArgumentException("Số lô là bắt buộc.");
            LocalDate manufacture = dateValue(manufactureDate);
            LocalDate expiry = dateValue(expiryDate);
            if (expiry == null) throw new IllegalArgumentException("Vui lòng nhập hạn sử dụng.");
            if (manufacture != null && manufacture.isAfter(expiry)) {
                throw new IllegalArgumentException("Ngày sản xuất không được sau hạn sử dụng.");
            }
            BigDecimal quantity = new BigDecimal(quantityField.getText().trim());
            BigDecimal cost = new BigDecimal(unitCostField.getText().trim());
            if (quantity.signum() <= 0 || quantity.stripTrailingZeros().scale() > 0) {
                throw new IllegalArgumentException("Số lượng phải là số nguyên dương.");
            }
            if (cost.signum() < 0) throw new IllegalArgumentException("Đơn giá không được âm.");
            ImportLineDraft line = new ImportLineDraft(selected.medicine.id(), batch, manufacture, expiry, quantity, cost,
                    locationField.getText().trim());
            lines.add(line);
            renderLines();
            clearLineInputs();
            updateMessage("Đã thêm dòng. Chưa cập nhật tồn kho cho đến khi xác nhận phiếu.");
        } catch (NumberFormatException e) {
            showMessage("Hãy nhập số lượng và đơn giá hợp lệ.");
        } catch (IllegalArgumentException e) {
            showMessage(e.getMessage());
        }
    }

    private void renderLines() {
        lineModel.setRowCount(0);
        for (ImportLineDraft line : lines) {
            Medicine medicine = medicines.stream().map(MedicineChoice::medicine)
                    .filter(item -> item.id().equals(line.medicineId())).findFirst().orElse(null);
            lineModel.addRow(new Object[]{line.medicineId(), medicine == null ? "—" : medicine.name(), line.batchNumber(),
                    date(line.manufactureDate()), date(line.expiryDate()), number(line.quantity()), MoneyFormat.format(line.unitCost()),
                    MoneyFormat.format(line.quantity().multiply(line.unitCost()).setScale(2, RoundingMode.HALF_UP)),
                    line.location().isBlank() ? "—" : line.location()});
        }
        BigDecimal totalQuantity = lines.stream().map(ImportLineDraft::quantity).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal total = lines.stream().map(x -> x.quantity().multiply(x.unitCost())).reduce(BigDecimal.ZERO, BigDecimal::add);
        summary.setText(lines.size() + " dòng · " + number(totalQuantity) + " đơn vị · " + MoneyFormat.format(total));
        updateLineActions();
    }

    private void editSelectedLine() {
        int row = selectedModelRow();
        if (row < 0) return;
        ImportLineDraft line = lines.get(row);
        for (int i = 0; i < medicineSelector.getItemCount(); i++) {
            if (medicineSelector.getItemAt(i).medicine.id().equals(line.medicineId())) medicineSelector.setSelectedIndex(i);
        }
        batchNumberField.setText(line.batchNumber());
        setDate(manufactureDate, line.manufactureDate());
        setDate(expiryDate, line.expiryDate());
        quantityField.setText(number(line.quantity()));
        unitCostField.setText(number(line.unitCost()));
        locationField.setText(line.location());
        lines.remove(row);
        renderLines();
        batchNumberField.requestFocusInWindow();
    }

    private void removeLine() {
        int row = selectedModelRow();
        if (row >= 0) {
            lines.remove(row);
            renderLines();
            updateMessage("Đã xóa dòng khỏi phiếu tạm.");
        }
    }

    private void save() {
        if (saving) return;
        if (lines.isEmpty()) { showMessage("Phiếu nhập phải có ít nhất một dòng thuốc."); return; }
        saving = true;
        saveButton.setEnabled(false);
        updateMessage("Đang ghi phiếu nhập và cập nhật tồn kho...");
        ImportDraft draft = new ImportDraft(supplierField.getText().trim(), noteField.getText().trim(), lines);
        new SwingWorker<CreatedReceipt, Void>() {
            @Override protected CreatedReceipt doInBackground() throws WarehouseException { return warehouseBUS.createImport(session, draft); }
            @Override protected void done() {
                try {
                    CreatedReceipt receipt = get();
                    JOptionPane.showMessageDialog(ImportDialog.this, "Đã xác nhận phiếu nhập " + receipt.number() + ".",
                            "Nhập kho thành công", JOptionPane.INFORMATION_MESSAGE);
                    onSaved.run();
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); showError(e);
                } catch (ExecutionException e) { showError(e.getCause()); }
                finally { saving = false; saveButton.setEnabled(true); }
            }
        }.execute();
    }

    private void clearLineInputs() {
        batchNumberField.setText("");
        setDate(manufactureDate, LocalDate.now());
        setDate(expiryDate, LocalDate.now());
        quantityField.setText("");
        unitCostField.setText("");
        locationField.setText("");
        updateLineAmount();
        batchNumberField.requestFocusInWindow();
    }

    private void updateLineActions() {
        boolean enabled = selectedModelRow() >= 0;
        editLineButton.setEnabled(enabled && !saving);
        removeLineButton.setEnabled(enabled && !saving);
    }

    private int selectedModelRow() {
        int row = lineTable.getSelectedRow();
        return row < 0 ? -1 : lineTable.convertRowIndexToModel(row);
    }

    private void updateLineAmount() {
        try {
            BigDecimal q = new BigDecimal(quantityField.getText().trim());
            BigDecimal cost = new BigDecimal(unitCostField.getText().trim());
            lineAmount.setText(MoneyFormat.format(q.multiply(cost).setScale(2, RoundingMode.HALF_UP)));
        } catch (Exception e) { lineAmount.setText("0 ₫"); }
    }

    private LocalDate dateValue(JSpinner spinner) {
        return ((Date) spinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private void setDate(JSpinner spinner, LocalDate value) {
        spinner.setValue(Date.from(value.atStartOfDay(ZoneId.systemDefault()).toInstant()));
    }

    private String date(LocalDate value) { return value == null ? "—" : String.format("%02d/%02d/%04d", value.getDayOfMonth(), value.getMonthValue(), value.getYear()); }
    private String number(BigDecimal value) { return value == null ? "0" : value.stripTrailingZeros().toPlainString(); }
    private void styleSecondary(JButton button) { UIStyle.secondaryButton(button); UIStyle.compactButton(button); }
    private void styleDanger(JButton button) { UIStyle.dangerButton(button); UIStyle.compactButton(button); }
    private void showMessage(String text) { message.setForeground(new Color(0xB42318)); message.setText(text == null ? "Lỗi không xác định." : text); }
    private void updateMessage(String text) { message.setForeground(UIStyle.MUTED); message.setText(text == null || text.isBlank() ? " " : text); }
    private void showError(Throwable error) { LOGGER.log(Level.SEVERE, "Không thể tạo phiếu nhập thuốc.", error); showMessage(error == null ? "Lỗi không xác định." : error.getMessage()); }

    private record MedicineChoice(Medicine medicine) {
        @Override public String toString() { return medicine.id() + " — " + medicine.name(); }
    }
    private static final class SimpleDocumentListener implements javax.swing.event.DocumentListener {
        private final Runnable action;
        SimpleDocumentListener(Runnable action) { this.action = action; }
        public void insertUpdate(javax.swing.event.DocumentEvent e) { action.run(); }
        public void removeUpdate(javax.swing.event.DocumentEvent e) { action.run(); }
        public void changedUpdate(javax.swing.event.DocumentEvent e) { action.run(); }
    }
}
