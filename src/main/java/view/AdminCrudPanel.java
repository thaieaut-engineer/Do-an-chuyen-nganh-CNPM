package view;

import bus.admin.AdminCrudBUS;
import bus.staff.StaffBUS;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.admin.AdminCrudModels.*;
import model.auth.AuthenticatedSession;
import model.staff.StaffModels.Option;
import model.staff.StaffModels.Staff;
import view.component.UIStyle;

final class AdminCrudPanel extends JPanel {
    private final AuthenticatedSession session; private final String module; private final AdminCrudBUS bus = new AdminCrudBUS();
    private final JTextField search = new JTextField(); private final DefaultTableModel model = new DefaultTableModel() { @Override public boolean isCellEditable(int r, int c) { return false; } }; private final JTable table = new JTable(model); private final JButton edit = new JButton("Chỉnh sửa"); private final JButton delete = new JButton("Xóa");
    AdminCrudPanel(AuthenticatedSession s, String m) { session = s; module = m; setLayout(new BorderLayout(0, 16)); setBackground(MainFrame.PAGE); setBorder(BorderFactory.createEmptyBorder(25, 28, 30, 28)); add(header(), BorderLayout.NORTH); add(body(), BorderLayout.CENTER); load(); }
    private JPanel header() { JPanel p = new JPanel(new BorderLayout()); p.setOpaque(false); JPanel labels = new JPanel(); labels.setOpaque(false); labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS)); JLabel title = new JLabel(module); title.setFont(new Font("Segoe UI", Font.BOLD, 25)); title.setForeground(MainFrame.TEXT); JLabel sub = new JLabel(description()); sub.setForeground(MainFrame.MUTED); labels.add(title); labels.add(Box.createVerticalStrut(5)); labels.add(sub); JButton add = new JButton("+ Thêm mới"); UIStyle.primaryButton(add); add.addActionListener(e -> open(null)); p.add(labels, BorderLayout.WEST); p.add(add, BorderLayout.EAST); return p; }
    private String description() { return switch (module) { case "Đánh giá nhân viên" -> "Tạo, cập nhật và quản lý kết quả đánh giá nhân sự."; case "Cấu hình hệ thống" -> "Quản lý tham số vận hành của phòng khám."; default -> "Soạn, cập nhật và quản lý thông báo trong hệ thống."; }; }
    private JPanel body() { JPanel card = new JPanel(new BorderLayout(0, 12)); card.setBackground(Color.WHITE); card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(MainFrame.BORDER), BorderFactory.createEmptyBorder(16, 16, 16, 16))); JPanel bar = new JPanel(new BorderLayout(8, 0)); bar.setOpaque(false); search.setPreferredSize(new Dimension(380, 36)); UIStyle.field(search); search.putClientProperty("JTextField.placeholderText", "Tìm kiếm dữ liệu..."); search.addActionListener(e -> load()); JPanel actions = new JPanel(); actions.setOpaque(false); UIStyle.secondaryButton(edit); UIStyle.dangerButton(delete); edit.setEnabled(false); delete.setEnabled(false); edit.addActionListener(e -> open(selected())); delete.addActionListener(e -> remove()); JButton refresh = new JButton("Làm mới"); UIStyle.secondaryButton(refresh); refresh.addActionListener(e -> load()); actions.add(edit); actions.add(delete); actions.add(refresh); bar.add(search, BorderLayout.CENTER); bar.add(actions, BorderLayout.EAST); UIStyle.table(table); table.setAutoCreateRowSorter(true); table.getSelectionModel().addListSelectionListener(e -> updateActions()); card.add(bar, BorderLayout.NORTH); card.add(new JScrollPane(table), BorderLayout.CENTER); return card; }
    private void load() { new SwingWorker<List<?>, Void>() { protected List<?> doInBackground() { return switch (module) { case "Đánh giá nhân viên" -> bus.evaluations(session, search.getText()); case "Cấu hình hệ thống" -> bus.configs(session, search.getText()); default -> bus.notifications(session, search.getText()); }; } protected void done() { try { List<?> rows = get(); model.setDataVector(new Object[0][columns().length], columns()); for (Object row : rows) addRow(row); updateActions(); } catch (Exception e) { UIStyle.showError(AdminCrudPanel.this, message(e)); } } }.execute(); }
    private String[] columns() { return switch (module) { case "Đánh giá nhân viên" -> new String[]{"Mã", "Nhân viên", "Kỳ", "Ngày", "Điểm", "Nhận xét"}; case "Cấu hình hệ thống" -> new String[]{"Mã cấu hình", "Giá trị", "Kiểu", "Mô tả"}; default -> new String[]{"Mã", "Tiêu đề", "Loại", "Trạng thái", "Kênh gửi"}; }; }
    private void addRow(Object value) { if (value instanceof Evaluation x) model.addRow(new Object[]{x.id(), x.employeeName(), x.period(), x.date(), x.score(), x.comment()}); else if (value instanceof Config x) model.addRow(new Object[]{x.id(), x.value(), x.type(), x.description()}); else if (value instanceof Notification x) model.addRow(new Object[]{x.id(), x.title(), x.type(), x.status(), x.channel()}); }
    private Object selected() { int r = table.getSelectedRow(); if (r < 0) return null; String key = String.valueOf(model.getValueAt(table.convertRowIndexToModel(r), 0)); try { if (module.equals("Đánh giá nhân viên")) { long id = Long.parseLong(key); return bus.evaluations(session, "").stream().filter(x -> x.id() == id).findFirst().orElse(null); } if (module.equals("Thông báo")) { long id = Long.parseLong(key); return bus.notifications(session, "").stream().filter(x -> x.id() == id).findFirst().orElse(null); } return bus.configs(session, "").stream().filter(x -> x.id().equals(key)).findFirst().orElse(null); } catch (Exception e) { return null; } }
    private void updateActions() { boolean on = table.getSelectedRow() >= 0; edit.setEnabled(on); delete.setEnabled(on); }
    private void open(Object existing) { try { if (module.equals("Đánh giá nhân viên")) { openEvaluation(existing instanceof Evaluation ? (Evaluation) existing : null); return; } if (module.equals("Cấu hình hệ thống")) { openConfig(existing instanceof Config ? (Config) existing : null); return; } openNotification(existing instanceof Notification ? (Notification) existing : null); } catch (Exception e) { UIStyle.showError(this, message(e)); } }

    private void openNotification(Notification old) {
        JTextField title = field(old == null ? "" : old.title());
        JTextField employee = field(old == null ? "" : safe(old.employeeId()));
        JTextField patient = field(old == null ? "" : safe(old.patientId()));
        JTextArea content = new JTextArea(old == null ? "" : safe(old.content()), 7, 34);
        UIStyle.textArea(content);
        content.setLineWrap(true);
        content.setWrapStyleWord(true);
        JScrollPane contentScroll = new JScrollPane(content);
        contentScroll.setPreferredSize(new Dimension(440, 160));
        contentScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        JComboBox<String> type = combo(new String[]{"LichHen", "NhacViec", "Kho", "ThanhToan", "ChamSoc", "HeThong"}, old == null ? "HeThong" : old.type());
        JComboBox<String> status = combo(new String[]{"Nhap", "DaGui", "DaDoc", "ThatBai"}, old == null ? "Nhap" : old.status());
        JComboBox<String> channel = combo(new String[]{"Ứng dụng", "Email", "SMS"}, old == null ? "Ứng dụng" : old.channel());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(MainFrame.BORDER), BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        int row = 0;
        row = section(form, row, "Nội dung thông báo");
        addField(form, row++, "Tiêu đề *", title, "Tối đa 180 ký tự, nên ngắn gọn và dễ nhận biết");
        addField(form, row++, "Nội dung *", contentScroll, "Thông tin chi tiết hiển thị cho người nhận");
        row = section(form, row, "Phân loại và gửi");
        addField(form, row++, "Loại thông báo", type, "Dùng để nhóm và lọc thông báo");
        addField(form, row++, "Trạng thái", status, "Nháp, đã gửi, đã đọc hoặc gửi thất bại");
        addField(form, row++, "Kênh gửi", channel, "Kênh dự kiến sử dụng");
        row = section(form, row, "Đối tượng liên quan");
        addField(form, row++, "Mã nhân viên", employee, "Để trống nếu là thông báo chung");
        addField(form, row++, "Mã bệnh nhân", patient, "Để trống nếu không gắn với bệnh nhân");

        Window owner = SwingUtilities.getWindowAncestor(this);
        String windowTitle = old == null ? "Tạo thông báo mới" : "Cập nhật thông báo";
        JDialog dialog = new JDialog(owner, windowTitle, Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(MainFrame.PAGE);
        root.setBorder(BorderFactory.createEmptyBorder(18, 20, 14, 20));
        JLabel heading = new JLabel(windowTitle);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 20));
        heading.setForeground(MainFrame.TEXT);
        JLabel note = new JLabel("Soạn nội dung, xác định đối tượng và trạng thái của thông báo.");
        note.setForeground(MainFrame.MUTED);
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(heading);
        header.add(Box.createVerticalStrut(4));
        header.add(note);

        JButton cancel = new JButton("Hủy");
        UIStyle.secondaryButton(cancel);
        cancel.addActionListener(event -> dialog.dispose());
        JButton save = new JButton(old == null ? "Tạo thông báo" : "Lưu thay đổi");
        UIStyle.primaryButton(save);
        save.addActionListener(event -> {
            try {
                bus.saveNotification(session, new NotificationDraft(old == null ? null : old.id(), employee.getText().trim(), patient.getText().trim(), title.getText().trim(), content.getText().trim(), String.valueOf(type.getSelectedItem()), String.valueOf(status.getSelectedItem()), String.valueOf(channel.getSelectedItem())));
                dialog.dispose();
                UIStyle.showSuccess(this, old == null ? "Đã tạo thông báo mới." : "Đã cập nhật thông báo.");
                load();
            } catch (Exception exception) { UIStyle.showError(this, message(exception)); }
        });
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        footer.add(cancel);
        footer.add(save);
        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setBorder(null);
        formScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.getVerticalScrollBar().setUnitIncrement(14);
        root.add(header, BorderLayout.NORTH);
        root.add(formScroll, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        dialog.setMinimumSize(new Dimension(700, 560));
        dialog.setSize(780, 650);
        dialog.setLocationRelativeTo(null);
        dialog.getRootPane().setDefaultButton(save);
        dialog.setVisible(true);
    }

    private static JComboBox<String> combo(String[] values, String selected) {
        JComboBox<String> box = new JComboBox<>(values);
        UIStyle.comboBox(box);
        if (selected != null && !selected.isBlank()) {
            boolean found = false;
            for (String value : values) if (value.equals(selected)) found = true;
            if (!found) box.addItem(selected);
            box.setSelectedItem(selected);
        }
        return box;
    }

    private void openConfig(Config old) {
        JTextField id = field(old == null ? "" : old.id());
        id.setEditable(old == null);
        JTextField value = field(old == null ? "" : safe(old.value()));
        String[] types = {"STRING", "INTEGER", "DECIMAL", "BOOLEAN", "DATE"};
        JComboBox<String> type = new JComboBox<>(types);
        UIStyle.comboBox(type);
        String currentType = old == null ? "STRING" : safe(old.type()).toUpperCase();
        boolean knownType = false;
        for (String item : types) if (item.equals(currentType)) knownType = true;
        if (!knownType && !currentType.isBlank()) type.addItem(currentType);
        type.setSelectedItem(currentType.isBlank() ? "STRING" : currentType);
        JTextArea description = new JTextArea(old == null ? "" : safe(old.description()), 6, 32);
        UIStyle.textArea(description);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        JScrollPane descriptionScroll = new JScrollPane(description);
        descriptionScroll.setPreferredSize(new Dimension(430, 135));
        descriptionScroll.setMinimumSize(new Dimension(300, 110));
        descriptionScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        descriptionScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(MainFrame.BORDER), BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        int row = 0;
        row = section(form, row, "Thông tin cấu hình");
        addField(form, row++, "Mã cấu hình *", id, "Định danh duy nhất, ví dụ: BHYT_TYLE_MACDINH");
        addField(form, row++, "Giá trị *", value, "Giá trị được áp dụng trong hệ thống");
        addField(form, row++, "Kiểu dữ liệu *", type, "Chọn đúng kiểu để hệ thống kiểm tra giá trị");
        addField(form, row++, "Mô tả", descriptionScroll, "Ghi rõ ý nghĩa và phạm vi sử dụng của tham số");

        Window owner = SwingUtilities.getWindowAncestor(this);
        String title = old == null ? "Thêm cấu hình hệ thống" : "Cập nhật cấu hình hệ thống";
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(MainFrame.PAGE);
        root.setBorder(BorderFactory.createEmptyBorder(18, 20, 14, 20));
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 20));
        heading.setForeground(MainFrame.TEXT);
        JLabel note = new JLabel("Quản lý các tham số vận hành dùng chung của phòng khám.");
        note.setForeground(MainFrame.MUTED);
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(heading);
        header.add(Box.createVerticalStrut(4));
        header.add(note);

        JButton cancel = new JButton("Hủy");
        UIStyle.secondaryButton(cancel);
        cancel.addActionListener(event -> dialog.dispose());
        JButton save = new JButton(old == null ? "Thêm cấu hình" : "Lưu thay đổi");
        UIStyle.primaryButton(save);
        save.addActionListener(event -> {
            try {
                bus.saveConfig(session, new Config(id.getText().trim(), value.getText().trim(), String.valueOf(type.getSelectedItem()), description.getText().trim()));
                dialog.dispose();
                UIStyle.showSuccess(this, old == null ? "Đã thêm cấu hình hệ thống." : "Đã cập nhật cấu hình hệ thống.");
                load();
            } catch (Exception exception) { UIStyle.showError(this, message(exception)); }
        });
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        footer.add(cancel);
        footer.add(save);
        root.add(header, BorderLayout.NORTH);
        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setBorder(null);
        formScroll.getVerticalScrollBar().setUnitIncrement(14);
        formScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        root.add(formScroll, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        dialog.setMinimumSize(new Dimension(650, 470));
        dialog.setSize(720, 520);
        dialog.setLocationRelativeTo(null);
        dialog.getRootPane().setDefaultButton(save);
        dialog.setVisible(true);
    }
    private void openEvaluation(Evaluation old) { List<Staff> staff = new StaffBUS().find(session, "", false); Option[] options = staff.stream().map(x -> new Option(x.id(), x.name())).toArray(Option[]::new); JComboBox<Option> employee = new JComboBox<>(options); UIStyle.comboBox(employee); selectEmployee(employee, old == null ? null : old.employeeId()); JTextField period = field(old == null ? "" : old.period()); JTextField date = field(old == null ? LocalDate.now().toString() : String.valueOf(old.date())); JSpinner score = new JSpinner(new SpinnerNumberModel(old == null || old.score() == null ? 0.0 : old.score().doubleValue(), 0.0, 10.0, 0.1)); UIStyle.spinner(score); JTextArea comment = new JTextArea(old == null ? "" : safe(old.comment()), 6, 30); UIStyle.textArea(comment); comment.setLineWrap(true); comment.setWrapStyleWord(true);
        JPanel form = new JPanel(new GridBagLayout()); form.setBackground(Color.WHITE); form.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(MainFrame.BORDER), BorderFactory.createEmptyBorder(16, 18, 18, 18))); int row = 0; row = section(form, row, "Thông tin đánh giá"); addField(form, row++, "Nhân viên *", employee, "Chọn nhân viên được đánh giá"); addField(form, row++, "Kỳ đánh giá *", period, "Ví dụ: 2026-Q4"); addField(form, row++, "Ngày đánh giá *", date, "Định dạng: yyyy-MM-dd"); addField(form, row++, "Điểm đánh giá", score, "Thang điểm từ 0 đến 10"); addField(form, row++, "Nhận xét", new JScrollPane(comment), "Nhập nhận xét cụ thể về kết quả làm việc");
        Window owner = SwingUtilities.getWindowAncestor(this); JDialog dialog = new JDialog(owner, old == null ? "Thêm đánh giá nhân viên" : "Cập nhật đánh giá nhân viên", Dialog.ModalityType.APPLICATION_MODAL); JPanel root = new JPanel(new BorderLayout(0, 12)); root.setBackground(MainFrame.PAGE); root.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18)); JLabel heading = new JLabel(old == null ? "Tạo đánh giá nhân viên" : "Cập nhật đánh giá nhân viên"); heading.setFont(new Font("Segoe UI", Font.BOLD, 20)); heading.setForeground(MainFrame.TEXT); JPanel top = new JPanel(new BorderLayout()); top.setOpaque(false); top.add(heading, BorderLayout.WEST); JScrollPane scroll = new JScrollPane(form); scroll.setBorder(null); scroll.getViewport().setBackground(Color.WHITE); scroll.getVerticalScrollBar().setUnitIncrement(14); JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); footer.setOpaque(false); JButton close = new JButton("Hủy"); UIStyle.secondaryButton(close); close.addActionListener(e -> dialog.dispose()); JButton save = new JButton(old == null ? "Thêm đánh giá" : "Lưu thay đổi"); UIStyle.primaryButton(save); save.addActionListener(e -> { try { Option selectedEmployee = (Option) employee.getSelectedItem(); if (selectedEmployee == null) throw new IllegalArgumentException("Vui lòng chọn nhân viên được đánh giá."); BigDecimal value = new BigDecimal(String.valueOf(score.getValue())); bus.saveEvaluation(session, new EvaluationDraft(old == null ? null : old.id(), selectedEmployee.id(), period.getText().trim(), LocalDate.parse(date.getText().trim()), value, comment.getText().trim())); dialog.dispose(); UIStyle.showSuccess(this, "Đã lưu đánh giá nhân viên."); load(); } catch (Exception ex) { UIStyle.showError(this, message(ex)); } }); footer.add(close); footer.add(save); root.add(top, BorderLayout.NORTH); root.add(scroll, BorderLayout.CENTER); root.add(footer, BorderLayout.SOUTH); dialog.setContentPane(root); dialog.setMinimumSize(new Dimension(620, 500)); dialog.setSize(700, 610); dialog.setLocationRelativeTo(owner); dialog.getRootPane().setDefaultButton(save); dialog.setVisible(true); }
    private JPanel form(String[] labels, JTextField[] fields) { JPanel p = new JPanel(new GridLayout(0, 2, 8, 8)); for (int i = 0; i < labels.length; i++) { p.add(new JLabel(labels[i])); UIStyle.field(fields[i]); p.add(fields[i]); } return p; }
    private boolean ok(JPanel p, String title) { return UIStyle.showFormDialog(this, p, "Thêm/chỉnh sửa " + title, new Dimension(520, 360)) == JOptionPane.OK_OPTION; }
    private void remove() { Object x = selected(); if (x == null || JOptionPane.showConfirmDialog(this, "Bạn có chắc muốn xóa bản ghi này?", "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return; try { if (x instanceof Evaluation e) bus.deleteEvaluation(session, e.id()); else if (x instanceof Config c) bus.deleteConfig(session, c.id()); else if (x instanceof Notification n) bus.deleteNotification(session, n.id()); load(); } catch (Exception e) { UIStyle.showError(this, message(e)); } }
    private static JTextField field(String value) { JTextField f = new JTextField(value == null || "null".equals(value) ? "" : value); UIStyle.field(f); return f; }
    private static int section(JPanel p, int row, String title) { JLabel l = new JLabel(title); l.setFont(new Font("Segoe UI", Font.BOLD, 14)); l.setForeground(UIStyle.PRIMARY_DARK); GridBagConstraints c = base(row); c.gridx = 0; c.gridwidth = 2; c.insets = new Insets(row == 0 ? 0 : 18, 0, 8, 0); p.add(l, c); return row + 1; }
    private static void addField(JPanel p, int row, String label, Component component, String hint) { GridBagConstraints lc = base(row); lc.gridx = 0; lc.weightx = 0; lc.fill = GridBagConstraints.NONE; lc.anchor = GridBagConstraints.NORTHWEST; lc.insets = new Insets(5, 0, 5, 18); p.add(new JLabel(label), lc); JPanel value = new JPanel(new BorderLayout(0, 3)); value.setOpaque(false); value.add(component, BorderLayout.CENTER); if (hint != null) { JLabel help = new JLabel(hint); help.setFont(new Font("Segoe UI", Font.PLAIN, 11)); help.setForeground(MainFrame.MUTED); value.add(help, BorderLayout.SOUTH); } GridBagConstraints vc = base(row); vc.gridx = 1; vc.weightx = 1; vc.fill = GridBagConstraints.HORIZONTAL; vc.insets = new Insets(2, 0, 5, 0); p.add(value, vc); }
    private static GridBagConstraints base(int row) { GridBagConstraints c = new GridBagConstraints(); c.gridy = row; return c; }
    private static void selectEmployee(JComboBox<Option> box, String id) { if (id == null) return; for (int i = 0; i < box.getItemCount(); i++) if (id.equals(box.getItemAt(i).id())) { box.setSelectedIndex(i); return; } }
    private static String safe(String x) { return x == null ? "" : x; } private static String message(Exception e) { Throwable c = e.getCause() == null ? e : e.getCause(); return c.getMessage() == null ? "Không thể thực hiện thao tác." : c.getMessage(); }
}
