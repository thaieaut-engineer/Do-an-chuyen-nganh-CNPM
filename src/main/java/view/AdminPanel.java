package view;

import bus.admin.AdminBUS;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Component;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.JTextField;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import java.awt.GridLayout;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import model.auth.AuthenticatedSession;
import model.auth.Quyen;
import model.auth.VaiTro;
import view.component.UIStyle;

final class AdminPanel extends JPanel {
    private final AuthenticatedSession session;
    private final String module;
    private final AdminBUS adminBUS = new AdminBUS();
    private final JTextField search = new JTextField();
    private final JLabel count = new JLabel(" ");
    private final JLabel message = new JLabel(" ");
    private final JPanel tableHost = new JPanel(new BorderLayout());
    private final JButton managePermissions = new JButton("Quản lý quyền");
    private final JButton addRole = new JButton("Thêm vai trò");
    private final JButton editRole = new JButton("Sửa vai trò");
    private final JButton deactivateRole = new JButton("Ngừng hoạt động");
    private final JButton refresh = new JButton("Làm mới");

    AdminPanel(AuthenticatedSession session, String module) {
        this.session = session;
        this.module = module;
        setLayout(new BorderLayout(0, 16));
        setBackground(MainFrame.PAGE);
        setBorder(BorderFactory.createEmptyBorder(25, 28, 30, 28));
        add(createHeader(), BorderLayout.NORTH);
        add(createBody(), BorderLayout.CENTER);
        load();
    }

    private JPanel createHeader() {
        JPanel panel = new JPanel(new BorderLayout(16, 0));
        panel.setOpaque(false);

        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(module);
        title.setFont(new Font("Segoe UI", Font.BOLD, 25));
        title.setForeground(MainFrame.TEXT);
        JLabel description = new JLabel(description());
        description.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        description.setForeground(MainFrame.MUTED);
        labels.add(title);
        labels.add(javax.swing.Box.createVerticalStrut(5));
        labels.add(description);

        UIStyle.secondaryButton(refresh);
        refresh.addActionListener(event -> load());
        panel.add(labels, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        UIStyle.primaryButton(addRole);
        UIStyle.secondaryButton(editRole);
        UIStyle.dangerButton(deactivateRole);
        addRole.setVisible("Phân quyền".equals(module) && session.hasPermission("TAIKHOAN_QUANLY"));
        editRole.setVisible(addRole.isVisible());
        deactivateRole.setVisible(addRole.isVisible());
        editRole.setEnabled(false);
        deactivateRole.setEnabled(false);
        addRole.addActionListener(event -> openRoleEditor(null));
        editRole.addActionListener(event -> openRoleEditor(selectedRoleId()));
        deactivateRole.addActionListener(event -> deactivateSelectedRole());
        UIStyle.primaryButton(managePermissions);
        managePermissions.setVisible("Phân quyền".equals(module) && session.hasPermission("TAIKHOAN_QUANLY"));
        managePermissions.setEnabled(false);
        managePermissions.addActionListener(event -> openPermissionEditor());
        actions.add(addRole);
        actions.add(editRole);
        actions.add(deactivateRole);
        actions.add(managePermissions);
        actions.add(refresh);
        panel.add(actions, BorderLayout.EAST);
        return panel;
    }

    private String description() {
        return switch (module) {
            case "Phân quyền" -> "Tra cứu vai trò và các quyền đang được cấp.";
            case "Thiết bị" -> "Theo dõi thiết bị, vị trí và tình trạng vận hành.";
            case "Đánh giá nhân viên" -> "Tra cứu kết quả đánh giá theo nhân viên và kỳ đánh giá.";
            case "Cấu hình hệ thống" -> "Tra cứu các tham số cấu hình đang áp dụng.";
            case "Nhật ký hệ thống" -> "Theo dõi lịch sử thao tác và sự kiện bảo mật.";
            case "Thông báo" -> "Theo dõi thông báo đã tạo, trạng thái và kênh gửi.";
            default -> "Tổng hợp các chỉ số vận hành của phòng khám.";
        };
    }

    private JPanel createBody() {
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setBackground(Color.WHITE);
        body.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));

        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setOpaque(false);
        search.setPreferredSize(new Dimension(420, 36));
        UIStyle.field(search);
        search.putClientProperty("JTextField.placeholderText", "Tìm kiếm dữ liệu...");
        search.addActionListener(event -> load());
        count.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        count.setForeground(MainFrame.MUTED);
        toolbar.add(search, BorderLayout.CENTER);
        toolbar.add(count, BorderLayout.EAST);

        message.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        message.setForeground(MainFrame.MUTED);
        tableHost.setBackground(Color.WHITE);
        body.add(toolbar, BorderLayout.NORTH);
        body.add(tableHost, BorderLayout.CENTER);
        body.add(message, BorderLayout.SOUTH);
        return body;
    }

    private void load() {
        if (!refresh.isEnabled()) {
            return;
        }
        refresh.setEnabled(false);
        message.setText("Đang tải dữ liệu...");
        new SwingWorker<dao.admin.AdminDAO.Result, Void>() {
            @Override
            protected dao.admin.AdminDAO.Result doInBackground() {
                return adminBUS.search(session, module, search.getText());
            }

            @Override
            protected void done() {
                try {
                    dao.admin.AdminDAO.Result result = get();
                    DefaultTableModel model = new DefaultTableModel(result.columns(), 0) {
                        @Override
                        public boolean isCellEditable(int row, int column) {
                            return false;
                        }
                    };
                    String filter = search.getText() == null ? "" : search.getText().trim().toLowerCase();
                    for (Object[] row : result.rows()) {
                        if ("Báo cáo".equals(module) && !filter.isBlank()
                                && java.util.Arrays.stream(row).noneMatch(value -> value != null
                                && value.toString().toLowerCase().contains(filter))) {
                            continue;
                        }
                        model.addRow(row);
                    }
                    JTable table = new JTable(model);
                    UIStyle.table(table);
                    table.setAutoCreateRowSorter(true);
                    configureTable(table, result.columns());
                    if ("Phân quyền".equals(module)) {
                        table.getSelectionModel().addListSelectionListener(event -> {
                            boolean selected = table.getSelectedRow() >= 0;
                            managePermissions.setEnabled(selected);
                            editRole.setEnabled(selected);
                            deactivateRole.setEnabled(selected);
                        });
                    }
                    tableHost.removeAll();
                    tableHost.add(new JScrollPane(table), BorderLayout.CENTER);
                    count.setText(result.rows().size() + " bản ghi");
                    message.setText("Dữ liệu đã được cập nhật.");
                    tableHost.revalidate();
                    tableHost.repaint();
                } catch (Exception exception) {
                    Throwable cause = exception.getCause() == null
                            ? exception : exception.getCause();
                    message.setText("Không thể tải dữ liệu.");
                    UIStyle.showError(AdminPanel.this,
                            cause.getMessage() == null
                                    ? "Không thể tải dữ liệu quản trị."
                                    : cause.getMessage());
                } finally {
                    refresh.setEnabled(true);
                }
            }
        }.execute();
    }

    private void openPermissionEditor() {
        Component component = tableHost.getComponentCount() == 0 ? null : tableHost.getComponent(0);
        if (!(component instanceof JScrollPane scroll) || !(scroll.getViewport().getView() instanceof JTable table) || table.getSelectedRow() < 0) return;
        int row = table.convertRowIndexToModel(table.getSelectedRow());
        String roleId = String.valueOf(table.getModel().getValueAt(row, 0));
        String roleName = String.valueOf(table.getModel().getValueAt(row, 1));
        try {
            List<Quyen> permissions = adminBUS.allPermissions(session);
            Set<String> assigned = adminBUS.rolePermissions(session, roleId);
            Map<String, JCheckBox> checks = new LinkedHashMap<>();
            Map<String, JPanel> groups = new LinkedHashMap<>();
            for (Quyen permission : permissions) {
                String group = permission.getNhomChucNang() == null || permission.getNhomChucNang().isBlank() ? "Khác" : permission.getNhomChucNang();
                JPanel groupPanel = groups.computeIfAbsent(group, key -> {
                    JPanel panel = new JPanel();
                    panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
                    panel.setBackground(Color.WHITE);
                    panel.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(MainFrame.BORDER),
                            BorderFactory.createEmptyBorder(0, 12, 10, 12)));
                    JLabel label = new JLabel(key.toUpperCase());
                    label.setAlignmentX(Component.LEFT_ALIGNMENT);
                    label.setFont(new Font("Segoe UI", Font.BOLD, 12));
                    label.setForeground(UIStyle.PRIMARY_DARK);
                    label.setOpaque(true);
                    label.setBackground(new Color(239, 246, 255));
                    label.setBorder(BorderFactory.createEmptyBorder(9, 10, 9, 10));
                    panel.add(label);
                    panel.add(Box.createVerticalStrut(5));
                    return panel;
                });
                JCheckBox check = new JCheckBox(permission.getTenQuyen(), assigned.contains(permission.getMaQuyen()));
                check.setAlignmentX(Component.LEFT_ALIGNMENT);
                check.setToolTipText(permission.getMoTa() == null || permission.getMoTa().isBlank()
                        ? permission.getMaQuyen() : permission.getMoTa());
                check.setBackground(Color.WHITE);
                check.setForeground(MainFrame.TEXT);
                check.setFocusPainted(false);
                check.setBorder(BorderFactory.createEmptyBorder(5, 6, 5, 6));
                check.setText(permission.getTenQuyen() + "  •  " + permission.getMaQuyen());
                groupPanel.add(check);
                checks.put(permission.getMaQuyen(), check);
            }
            JPanel list = new JPanel();
            list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
            list.setBackground(MainFrame.PAGE);
            groups.values().forEach(group -> { list.add(group); list.add(Box.createVerticalStrut(10)); });
            JScrollPane permissionScroll = new JScrollPane(list);
            permissionScroll.setBorder(BorderFactory.createLineBorder(MainFrame.BORDER));
            permissionScroll.getVerticalScrollBar().setUnitIncrement(14);

            JLabel heading = new JLabel("Phân quyền cho " + roleName);
            heading.setFont(new Font("Segoe UI", Font.BOLD, 20));
            heading.setForeground(MainFrame.TEXT);
            JLabel roleCode = new JLabel(roleId);
            roleCode.setForeground(UIStyle.PRIMARY_DARK);
            roleCode.setFont(new Font("Segoe UI", Font.BOLD, 12));
            JLabel note = new JLabel("Bật hoặc tắt các chức năng mà vai trò được phép sử dụng.");
            note.setForeground(MainFrame.MUTED);
            JLabel countLabel = new JLabel();
            countLabel.setForeground(MainFrame.MUTED);
            Runnable updateCount = () -> countLabel.setText(checks.values().stream().filter(JCheckBox::isSelected).count() + " / " + checks.size() + " quyền đang được chọn");
            checks.values().forEach(check -> check.addItemListener(event -> updateCount.run()));
            updateCount.run();

            JPanel titleBlock = new JPanel();
            titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
            titleBlock.setOpaque(false);
            titleBlock.add(heading);
            titleBlock.add(Box.createVerticalStrut(3));
            titleBlock.add(roleCode);
            titleBlock.add(Box.createVerticalStrut(4));
            titleBlock.add(note);

            JButton selectAll = new JButton("Chọn tất cả");
            JButton clearAll = new JButton("Bỏ chọn tất cả");
            UIStyle.secondaryButton(selectAll);
            UIStyle.secondaryButton(clearAll);
            selectAll.addActionListener(event -> { checks.values().forEach(check -> check.setSelected(true)); updateCount.run(); });
            clearAll.addActionListener(event -> { checks.values().forEach(check -> check.setSelected(false)); updateCount.run(); });
            JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            tools.setOpaque(false);
            tools.add(selectAll);
            tools.add(clearAll);
            tools.add(countLabel);
            JPanel top = new JPanel(new BorderLayout(8, 0));
            top.setOpaque(false);
            top.add(titleBlock, BorderLayout.CENTER);
            top.add(tools, BorderLayout.SOUTH);

            JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Quản lý quyền vai trò", Dialog.ModalityType.APPLICATION_MODAL);
            JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            footer.setOpaque(false);
            JButton cancel = new JButton("Hủy");
            UIStyle.secondaryButton(cancel);
            cancel.addActionListener(event -> dialog.dispose());
            JButton save = new JButton("Lưu thay đổi");
            UIStyle.primaryButton(save);
            save.addActionListener(event -> {
                Set<String> selected = new LinkedHashSet<>();
                checks.forEach((code, check) -> { if (check.isSelected()) selected.add(code); });
                try { adminBUS.replaceRolePermissions(session, roleId, selected); dialog.dispose(); UIStyle.showSuccess(this, "Đã cập nhật phân quyền cho vai trò."); load(); }
                catch (Exception exception) { UIStyle.showError(this, message(exception)); }
            });
            footer.add(cancel);
            footer.add(save);
            JPanel root = new JPanel(new BorderLayout(0, 12));
            root.setBackground(MainFrame.PAGE);
            root.setBorder(BorderFactory.createEmptyBorder(18, 20, 14, 20));
            root.add(top, BorderLayout.NORTH);
            root.add(permissionScroll, BorderLayout.CENTER);
            root.add(footer, BorderLayout.SOUTH);
            dialog.setContentPane(root);
            dialog.setMinimumSize(new Dimension(680, 520));
            dialog.setSize(780, 680);
            dialog.setLocationRelativeTo(null);
            dialog.getRootPane().setDefaultButton(save);
            dialog.setVisible(true);
        } catch (Exception exception) { UIStyle.showError(this, message(exception)); }
    }

    private static String message(Exception exception) { Throwable cause = exception.getCause() == null ? exception : exception.getCause(); return cause.getMessage() == null ? "Không thể thực hiện thao tác." : cause.getMessage(); }

    private String selectedRoleId() {
        Component component = tableHost.getComponentCount() == 0 ? null : tableHost.getComponent(0);
        if (!(component instanceof JScrollPane scroll) || !(scroll.getViewport().getView() instanceof JTable table) || table.getSelectedRow() < 0) return null;
        return String.valueOf(table.getModel().getValueAt(table.convertRowIndexToModel(table.getSelectedRow()), 0));
    }

    private void openRoleEditor(String roleId) {
        try {
            VaiTro old = roleId == null ? null : adminBUS.role(session, roleId);
            JTextField id = new JTextField(old == null ? "" : old.getMaVaiTro());
            id.setEditable(old == null);
            UIStyle.field(id);
            JTextField name = new JTextField(old == null ? "" : old.getTenVaiTro());
            UIStyle.field(name);
            JComboBox<String> status = new JComboBox<>(new String[]{"HoatDong", "NgungHoatDong"});
            UIStyle.comboBox(status);
            if (old != null) status.setSelectedItem(old.getTrangThai());
            JTextArea description = new JTextArea(old == null ? "" : old.getMoTa(), 5, 28);
            UIStyle.textArea(description);
            description.setLineWrap(true);
            description.setWrapStyleWord(true);

            String title = old == null ? "Thêm vai trò mới" : "Cập nhật vai trò";
            JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), title, Dialog.ModalityType.APPLICATION_MODAL);
            JPanel root = new JPanel(new BorderLayout(0, 14));
            root.setBackground(MainFrame.PAGE);
            root.setBorder(BorderFactory.createEmptyBorder(18, 20, 14, 20));
            JLabel heading = new JLabel(title);
            heading.setFont(new Font("Segoe UI", Font.BOLD, 20));
            heading.setForeground(MainFrame.TEXT);
            JLabel note = new JLabel("Thiết lập thông tin và trạng thái sử dụng của vai trò.");
            note.setForeground(MainFrame.MUTED);
            JPanel header = new JPanel();
            header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
            header.setOpaque(false);
            header.add(heading);
            header.add(Box.createVerticalStrut(4));
            header.add(note);

            JPanel card = new JPanel(new GridLayout(0, 2, 12, 12));
            card.setBackground(Color.WHITE);
            card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(MainFrame.BORDER), BorderFactory.createEmptyBorder(16, 16, 16, 16)));
            card.add(new JLabel("Mã vai trò *"));
            card.add(id);
            card.add(new JLabel("Tên vai trò *"));
            card.add(name);
            card.add(new JLabel("Trạng thái"));
            card.add(status);
            card.add(new JLabel("Mô tả"));
            JScrollPane descriptionScroll = new JScrollPane(description);
            descriptionScroll.setPreferredSize(new Dimension(300, 110));
            card.add(descriptionScroll);

            JButton cancel = new JButton("Hủy");
            UIStyle.secondaryButton(cancel);
            cancel.addActionListener(event -> dialog.dispose());
            JButton save = new JButton(old == null ? "Thêm vai trò" : "Lưu thay đổi");
            UIStyle.primaryButton(save);
            save.addActionListener(event -> {
                try {
                    adminBUS.saveRole(session, new VaiTro(id.getText().trim(), name.getText().trim(), String.valueOf(status.getSelectedItem()), description.getText().trim()));
                    dialog.dispose();
                    UIStyle.showSuccess(this, old == null ? "Đã thêm vai trò mới." : "Đã cập nhật vai trò.");
                    load();
                } catch (Exception exception) { UIStyle.showError(this, message(exception)); }
            });
            JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            footer.setOpaque(false);
            footer.add(cancel);
            footer.add(save);
            root.add(header, BorderLayout.NORTH);
            root.add(card, BorderLayout.CENTER);
            root.add(footer, BorderLayout.SOUTH);
            dialog.setContentPane(root);
            dialog.setMinimumSize(new Dimension(620, 430));
            dialog.setSize(680, 480);
            dialog.setLocationRelativeTo(null);
            dialog.getRootPane().setDefaultButton(save);
            dialog.setVisible(true);
        } catch (Exception exception) { UIStyle.showError(this, message(exception)); }
    }

    private void deactivateSelectedRole() {
        String roleId = selectedRoleId(); if (roleId == null) return;
        if (JOptionPane.showConfirmDialog(this, "Ngừng hoạt động vai trò này?", "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try { adminBUS.deactivateRole(session, roleId); UIStyle.showSuccess(this, "Đã ngừng hoạt động vai trò."); load(); } catch (Exception exception) { UIStyle.showError(this, message(exception)); }
    }

    private void configureTable(JTable table, String[] columns) {
        table.setRowHeight("Phân quyền".equals(module) ? 54 : 40);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        if ("Báo cáo".equals(module)) {
            configureReportTable(table);
            return;
        }
        if ("Nhật ký hệ thống".equals(module)) {
            configureAuditTable(table);
            return;
        }
        if (!"Phân quyền".equals(module)) return;

        if (table.getColumnModel().getColumnCount() >= 4) {
            table.getColumnModel().getColumn(0).setMinWidth(150);
            table.getColumnModel().getColumn(0).setPreferredWidth(165);
            table.getColumnModel().getColumn(1).setMinWidth(220);
            table.getColumnModel().getColumn(1).setPreferredWidth(240);
            table.getColumnModel().getColumn(2).setMinWidth(165);
            table.getColumnModel().getColumn(2).setPreferredWidth(175);
            table.getColumnModel().getColumn(3).setMinWidth(700);
            table.getColumnModel().getColumn(3).setPreferredWidth(760);
            table.getColumnModel().getColumn(2).setCellRenderer(new StatusCellRenderer());
            table.getColumnModel().getColumn(3).setCellRenderer(new PermissionCellRenderer());
            for (int row = 0; row < table.getRowCount(); row++) {
                Object value = table.getValueAt(row, 3);
                int lines = value == null ? 1 : Math.max(1, value.toString().split(", ").length);
                table.setRowHeight(row, Math.min(190, Math.max(46, 22 + lines * 22)));
            }
        }
    }

    private void configureAuditTable(JTable table) {
        table.setRowHeight(44);
        int[] widths = {105, 175, 135, 145, 145, 155, 430};
        for (int i = 0; i < widths.length && i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setMinWidth(widths[i]);
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        if (table.getColumnModel().getColumnCount() > 3) {
            table.getColumnModel().getColumn(3).setCellRenderer(new AuditActionCellRenderer());
        }
        if (table.getColumnModel().getColumnCount() > 4) {
            table.getColumnModel().getColumn(4).setCellRenderer(new AuditObjectCellRenderer());
        }
        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setResizable(true);
        }
    }

    private void configureReportTable(JTable table) {
        table.setRowHeight(52);
        int[] widths = {330, 160, 360};
        for (int i = 0; i < widths.length && i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setMinWidth(widths[i]);
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        if (table.getColumnModel().getColumnCount() > 0) {
            table.getColumnModel().getColumn(0).setCellRenderer(new ReportMetricCellRenderer());
        }
        if (table.getColumnModel().getColumnCount() > 1) {
            table.getColumnModel().getColumn(1).setCellRenderer(new ReportValueCellRenderer());
        }
        if (table.getColumnModel().getColumnCount() > 2) {
            table.getColumnModel().getColumn(2).setCellRenderer(new ReportNoteCellRenderer());
        }
    }

    private static final class StatusCellRenderer extends DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setOpaque(true);
            String text = value == null ? "" : value.toString();
            label.setText(statusLabel(text));
            label.setForeground(selected ? Color.WHITE : new Color(21, 128, 61));
            label.setBackground(selected ? MainFrame.TEAL : new Color(220, 252, 231));
            label.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            return label;
        }

        private static String statusLabel(String value) {
            return switch (value) {
                case "HoatDong" -> "Đang hoạt động";
                case "NgungHoatDong" -> "Ngừng hoạt động";
                default -> value;
            };
        }
    }

    private static final class PermissionCellRenderer extends DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            String text = value == null ? "Chưa cấp quyền" : value.toString();
            String html = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace(", ", "<br>• ");
            label.setText("<html><div style='width:520px;padding:4px 0'>• " + html + "</div></html>");
            label.setToolTipText(text);
            label.setVerticalAlignment(SwingConstants.CENTER);
            label.setOpaque(true);
            label.setBackground(selected ? MainFrame.TEAL : Color.WHITE);
            label.setForeground(selected ? Color.WHITE : MainFrame.TEXT);
            label.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
            return label;
        }
    }

    private static final class AuditActionCellRenderer extends DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            String text = value == null ? "" : value.toString();
            label.setText(formatAction(text));
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setOpaque(true);
            label.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
            if (selected) {
                label.setBackground(MainFrame.TEAL);
                label.setForeground(Color.WHITE);
            } else if (text.contains("XOA") || text.contains("HUY")) {
                label.setBackground(new Color(254, 226, 226));
                label.setForeground(new Color(185, 28, 28));
            } else if (text.contains("THEM") || text.contains("TAO")) {
                label.setBackground(new Color(220, 252, 231));
                label.setForeground(new Color(21, 128, 61));
            } else {
                label.setBackground(new Color(239, 246, 255));
                label.setForeground(new Color(30, 64, 175));
            }
            return label;
        }

        private static String formatAction(String value) {
            return switch (value) {
                case "DANG_NHAP" -> "Đăng nhập";
                case "DANG_XUAT" -> "Đăng xuất";
                case "THEM" -> "Thêm mới";
                case "SUA" -> "Cập nhật";
                case "XOA" -> "Xóa";
                case "HUY" -> "Hủy";
                default -> value.replace('_', ' ');
            };
        }
    }

    private static final class AuditObjectCellRenderer extends DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            label.setText(value == null ? "—" : value.toString().replace('_', ' '));
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setToolTipText(value == null ? null : value.toString());
            label.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
            return label;
        }
    }

    private static final class ReportMetricCellRenderer extends DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            label.setFont(label.getFont().deriveFont(Font.BOLD));
            label.setForeground(selected ? Color.WHITE : MainFrame.TEXT);
            label.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
            label.setToolTipText(value == null ? null : value.toString());
            return label;
        }
    }

    private static final class ReportValueCellRenderer extends DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            label.setHorizontalAlignment(SwingConstants.RIGHT);
            label.setFont(label.getFont().deriveFont(Font.BOLD, 15f));
            label.setForeground(selected ? Color.WHITE : UIStyle.PRIMARY_DARK);
            label.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 18));
            return label;
        }
    }

    private static final class ReportNoteCellRenderer extends DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            label.setForeground(selected ? Color.WHITE : MainFrame.MUTED);
            label.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
            return label;
        }
    }
}
