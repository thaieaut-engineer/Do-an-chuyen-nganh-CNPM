package view.component;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/** Bộ quy chuẩn hiển thị dùng chung cho các màn hình của hệ thống. */
public final class UIStyle {
    /** Shared design tokens. Keep these values in one place so every module renders consistently. */
    public static final Color NAVY = new Color(0x192B43);
    public static final Color PRIMARY = new Color(0x00A9A5);
    public static final Color PRIMARY_DARK = new Color(0x008C89);
    public static final Color PAGE = new Color(0xF3F6F9);
    public static final Color SUCCESS = new Color(0x16845B);
    public static final Color WARNING = new Color(0xD97706);
    public static final Color DANGER = new Color(0xCF4055);
    public static final Color INFO = new Color(0x2F73C8);
    public static final Color PURPLE = new Color(0x7654B8);
    public static final Color SURFACE = new Color(0xFFFFFF);
    public static final Color SUBTLE = new Color(0xF8FAFC);
    public static final Color BORDER = new Color(0xDCE3EA);
    public static final Color TEXT = NAVY;
    public static final Color MUTED = new Color(0x778495);
    public static final Font BODY_FONT = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font LABEL_FONT = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 20);
    public static final int CONTROL_HEIGHT = 38;
    public static final int TABLE_ROW_HEIGHT = 38;
    public static final int TABLE_HEADER_HEIGHT = 42;
    public static final int CORNER_RADIUS = 8;
    public static final int GAP = 8;

    private UIStyle() {
    }

    public static void applyGlobalDefaults() {
        javax.swing.UIManager.put("defaultFont", BODY_FONT);
        javax.swing.UIManager.put("Label.font", BODY_FONT);
        javax.swing.UIManager.put("Button.font", LABEL_FONT);
        javax.swing.UIManager.put("TextField.font", BODY_FONT);
        javax.swing.UIManager.put("PasswordField.font", BODY_FONT);
        javax.swing.UIManager.put("TextArea.font", BODY_FONT);
        javax.swing.UIManager.put("ComboBox.font", BODY_FONT);
        javax.swing.UIManager.put("Spinner.font", BODY_FONT);
        javax.swing.UIManager.put("Table.font", BODY_FONT);
        javax.swing.UIManager.put("TableHeader.font", LABEL_FONT);
        javax.swing.UIManager.put("Table.rowHeight", TABLE_ROW_HEIGHT);
        javax.swing.UIManager.put("Table.showGrid", false);
        javax.swing.UIManager.put("ScrollBar.width", 11);
        javax.swing.UIManager.put("Component.arc", CORNER_RADIUS);
        javax.swing.UIManager.put("Button.arc", CORNER_RADIUS);
        javax.swing.UIManager.put("TextComponent.arc", CORNER_RADIUS);
        javax.swing.UIManager.put("TextField.margin", new Insets(8, 11, 8, 11));
        javax.swing.UIManager.put("PasswordField.margin", new Insets(8, 11, 8, 11));
        javax.swing.UIManager.put("ComboBox.padding", new Insets(6, 10, 6, 10));
        javax.swing.UIManager.put("Spinner.padding", new Insets(6, 10, 6, 10));
        javax.swing.UIManager.put("Component.focusColor", PRIMARY);
        javax.swing.UIManager.put("Component.focusedBorderColor", PRIMARY);
        javax.swing.UIManager.put("Button.hoverBackground", new Color(0xDDF5F2));
        javax.swing.UIManager.put("Button.pressedBackground", new Color(0xBEEBE7));
        javax.swing.UIManager.put("TextField.placeholderForeground", new Color(0xA0ACB8));
        javax.swing.UIManager.put("Table.alternateRowColor", new Color(0xFBFCFD));
        javax.swing.UIManager.put("TableHeader.bottomSeparatorColor", BORDER);
        javax.swing.UIManager.put("TableHeader.separatorColor", BORDER);
        javax.swing.UIManager.put("ScrollBar.track", new Color(0xF4F7F9));
        javax.swing.UIManager.put("ScrollBar.thumb", new Color(0xC7D2DC));
        javax.swing.UIManager.put("ScrollBar.hoverThumbColor", new Color(0xAEBBC7));
        javax.swing.UIManager.put("ScrollBar.pressedThumbColor", PRIMARY);
        javax.swing.UIManager.put("ToolTip.background", TEXT);
        javax.swing.UIManager.put("ToolTip.foreground", Color.WHITE);
        javax.swing.UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(6, 9, 6, 9));
        javax.swing.UIManager.put("Table.focusCellHighlightBorder", BorderFactory.createEmptyBorder());
        javax.swing.UIManager.put("OptionPane.background", SURFACE);
        javax.swing.UIManager.put("OptionPane.messageForeground", TEXT);
        javax.swing.UIManager.put("OptionPane.messageFont", BODY_FONT);
        javax.swing.UIManager.put("OptionPane.buttonFont", LABEL_FONT);
        javax.swing.UIManager.put("OptionPane.minimumSize", new java.awt.Dimension(420, 150));
        javax.swing.UIManager.put("OptionPane.buttonPadding", 12);
        javax.swing.UIManager.put("Panel.background", SURFACE);
        javax.swing.UIManager.put("TabbedPane.selectedBackground", SURFACE);
        javax.swing.UIManager.put("TabbedPane.underlineColor", PRIMARY);
        javax.swing.UIManager.put("TabbedPane.showTabSeparators", false);
        javax.swing.UIManager.put("TabbedPane.tabHeight", CONTROL_HEIGHT);
        javax.swing.UIManager.put("TabbedPane.tabInsets", new Insets(0, 16, 0, 16));
        javax.swing.UIManager.put("TitlePane.unifiedBackground", SURFACE);
        javax.swing.UIManager.put("TitlePane.centerTitle", false);
    }

    public static void primaryButton(JButton button) {
        button.setFont(LABEL_FONT);
        button.setForeground(Color.WHITE);
        button.setBackground(PRIMARY);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setMargin(new Insets(7, 14, 7, 14));
        button.putClientProperty("JButton.buttonType", "roundRect");
        button.putClientProperty("FlatLaf.style", "focusWidth: 0; hoverBackground: #14B8B3; pressedBackground: #008C89");
        decorateButton(button, Color.WHITE);
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    }

    public static void secondaryButton(JButton button) {
        button.setFont(LABEL_FONT);
        button.setForeground(TEXT);
        button.setBackground(SURFACE);
        button.setOpaque(true);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(7, 12, 7, 12)));
        button.setFocusPainted(false);
        button.putClientProperty("JButton.buttonType", "roundRect");
        button.putClientProperty("FlatLaf.style", "focusWidth: 0; hoverBackground: #F1F8F8");
        decorateButton(button, TEXT);
        applySecondaryTone(button);
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    }

    /** Applies a DPI-aware compact size after the button text and icon are set. */
    public static void compactButton(JButton button) {
        compactButton(button, CONTROL_HEIGHT);
    }

    public static void compactButton(JButton button, int height) {
        Insets margin = button.getMargin();
        Insets insets = button.getInsets();
        int textWidth = button.getText() == null ? 0
                : button.getFontMetrics(button.getFont()).stringWidth(button.getText());
        int iconWidth = button.getIcon() == null ? 0 : button.getIcon().getIconWidth();
        int gap = textWidth > 0 && iconWidth > 0 ? button.getIconTextGap() : 0;
        int width = textWidth + iconWidth + gap
                + margin.left + margin.right + insets.left + insets.right;
        width = Math.max(width, button.getPreferredSize().width);
        button.setPreferredSize(new java.awt.Dimension(width, height));
        // Do not freeze the width: parent layouts must be able to shrink or grow the button.
        button.setMinimumSize(new java.awt.Dimension(0, height));
        button.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, height));
    }

    /** Applies a predictable height without forcing a component to zero width. */
    public static void compactComponent(JComponent component, int height) {
        java.awt.Dimension preferred = component.getPreferredSize();
        int width = Math.max(0, preferred == null ? 0 : preferred.width);
        component.setPreferredSize(new java.awt.Dimension(width, height));
        component.setMinimumSize(new java.awt.Dimension(0, height));
        component.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, height));
    }

    /** Configures a date spinner from the editor's actual font metrics. */
    public static void dateSpinner(JSpinner spinner, String pattern) {
        JSpinner.DateEditor editor = new JSpinner.DateEditor(spinner, pattern);
        spinner.setEditor(editor);
        javax.swing.JFormattedTextField field = editor.getTextField();
        field.setColumns(Math.max(10, pattern.length()));
        field.setHorizontalAlignment(JTextField.CENTER);
        field.setFont(BODY_FONT);
        spinner(spinner);
        int textWidth = field.getFontMetrics(field.getFont()).stringWidth(pattern);
        int width = Math.max(118, textWidth + 48);
        spinner.setPreferredSize(new java.awt.Dimension(width, CONTROL_HEIGHT));
        spinner.setMinimumSize(new java.awt.Dimension(0, CONTROL_HEIGHT));
        spinner.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, CONTROL_HEIGHT));
    }

    public static void dangerButton(JButton button) {
        primaryButton(button);
        button.setBackground(DANGER);
        button.putClientProperty("FlatLaf.style",
                "focusWidth: 0; hoverBackground: #E05263; pressedBackground: #AF3040");
    }

    public static void successButton(JButton button) {
        primaryButton(button);
        button.setBackground(SUCCESS);
        button.putClientProperty("FlatLaf.style",
                "focusWidth: 0; hoverBackground: #1E9B6C; pressedBackground: #11734D");
    }

    public static void warningButton(JButton button) {
        primaryButton(button);
        button.setBackground(WARNING);
        button.putClientProperty("FlatLaf.style",
                "focusWidth: 0; hoverBackground: #D99617; pressedBackground: #966100");
    }

    public static void infoButton(JButton button) {
        primaryButton(button);
        button.setBackground(INFO);
        button.putClientProperty("FlatLaf.style",
                "focusWidth: 0; hoverBackground: #4387D6; pressedBackground: #245EA8");
    }

    public static void lightInfoButton(JButton button) {
        secondaryButton(button);
        button.setForeground(INFO);
        button.setBackground(new Color(0xE5F0FF));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xB8D3F5)),
                new EmptyBorder(8, 14, 8, 14)));
        button.putClientProperty("FlatLaf.style",
                "focusWidth: 0; hoverBackground: #D7E8FC; pressedBackground: #B8D3F5");
    }

    private static void applySecondaryTone(JButton button) {
        String text = button.getText() == null ? "" : button.getText();
        if (text.contains("Xóa") || text.contains("Xoa") || text.contains("Bỏ")
                || text.contains("Bo")) {
            button.setForeground(new Color(0xB42335));
            button.setBackground(new Color(0xFDE7EA));
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(0xF2B8C0)),
                    new EmptyBorder(8, 14, 8, 14)));
            button.putClientProperty("FlatLaf.style",
                    "focusWidth: 0; hoverBackground: #FAD5DA; pressedBackground: #F2B8C0");
        } else if (text.contains("Hủy") || text.contains("Huy")) {
            button.setForeground(new Color(0x966100));
            button.setBackground(new Color(0xFFF2D6));
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(0xF0D08A)),
                    new EmptyBorder(8, 14, 8, 14)));
            button.putClientProperty("FlatLaf.style",
                    "focusWidth: 0; hoverBackground: #FFE8B0; pressedBackground: #F0D08A");
        } else if (text.contains("Đóng") || text.contains("Dong")
                || text.contains("Thoát") || text.contains("Thoat")) {
            button.setForeground(INFO);
            button.setBackground(new Color(0xEAF2FC));
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(0xC5D9F4)),
                    new EmptyBorder(8, 14, 8, 14)));
            button.putClientProperty("FlatLaf.style",
                    "focusWidth: 0; hoverBackground: #DCEBFA; pressedBackground: #C5D9F4");
        } else if (text.contains("Tìm kiếm") || text.contains("Làm mới") || text.contains("Xem")) {
            button.setForeground(INFO);
            button.setBackground(new Color(0xE5F0FF));
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(0xB8D3F5)),
                    new EmptyBorder(8, 14, 8, 14)));
        } else if (text.contains("Xác nhận") || text.contains("Tiếp tục")) {
            button.setForeground(SUCCESS);
            button.setBackground(new Color(0xE4F6EE));
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(0xB7E2CF)),
                    new EmptyBorder(8, 14, 8, 14)));
        }
    }

    private static void decorateButton(JButton button, Color iconColor) {
        if (button.getIcon() != null || button.getText() == null) {
            return;
        }
        String text = button.getText().trim();
        String icon = null;
        if (text.contains("Lưu")) {
            icon = "save";
        } else if (text.contains("Thêm")) {
            icon = "add";
        } else if (text.contains("Chỉnh sửa")) {
            icon = "edit";
        } else if (text.contains("Xóa") || text.contains("Xoa") || text.contains("Bỏ")
                || text.contains("Bo")) {
            icon = "trash";
        } else if (text.contains("Hủy") || text.contains("Huy")
                || text.contains("Đóng") || text.contains("Dong")
                || text.contains("Thoát") || text.contains("Thoat")) {
            icon = "close";
        } else if (text.contains("Làm mới")) {
            icon = "refresh";
        } else if (text.contains("Tìm kiếm")) {
            icon = "search";
        } else if (text.contains("Xem")) {
            icon = "eye";
        } else if (text.contains("Nhập")) {
            icon = "download";
        } else if (text.contains("Xuất")) {
            icon = "upload";
        } else if (text.contains("Đăng xuất") || text.contains("Dang xuat")) {
            icon = "logout";
        }
        if (icon != null) {
            button.setIcon(new AppIcon(icon, iconColor, 15));
            button.setIconTextGap(7);
        }
    }

    public static void field(JTextField field) {
        field.setFont(BODY_FONT);
        field.setForeground(TEXT);
        field.setBackground(SURFACE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(8, 11, 8, 11)));
        field.putClientProperty("FlatLaf.style", "focusWidth: 1; focusedBorderColor: #00A9A5");
    }

    public static void passwordField(JPasswordField field) {
        field.setFont(BODY_FONT);
        field.setForeground(TEXT);
        field.setBackground(SURFACE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(8, 11, 8, 11)));
        field.putClientProperty("FlatLaf.style", "focusWidth: 1; focusedBorderColor: #00A9A5");
    }

    public static void textArea(JTextArea area) {
        area.setFont(BODY_FONT);
        area.setForeground(TEXT);
        area.setBackground(SURFACE);
        area.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(9, 11, 9, 11)));
        area.putClientProperty("FlatLaf.style", "focusWidth: 1; focusedBorderColor: #00A9A5");
    }

    public static void comboBox(JComboBox<?> comboBox) {
        comboBox.setFont(BODY_FONT);
        comboBox.setForeground(TEXT);
        comboBox.setBackground(SURFACE);
        comboBox.putClientProperty("FlatLaf.style", "focusWidth: 1; focusedBorderColor: #00A9A5");
    }

    public static void spinner(JSpinner spinner) {
        spinner.setFont(BODY_FONT);
        spinner.setForeground(TEXT);
        spinner.setBackground(SURFACE);
        spinner.putClientProperty("FlatLaf.style", "focusWidth: 1; focusedBorderColor: #00A9A5");
    }

    public static void table(JTable table) {
        table.setFont(BODY_FONT);
        table.setForeground(TEXT);
        table.setBackground(SURFACE);
        table.setSelectionBackground(new Color(0xDDF5F2));
        table.setSelectionForeground(TEXT);
        table.setGridColor(BORDER);
        table.setShowVerticalLines(false);
        table.setRowHeight(TABLE_ROW_HEIGHT);
        table.setIntercellSpacing(new java.awt.Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Object.class, new StatusCellRenderer());
        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new java.awt.Dimension(0, TABLE_HEADER_HEIGHT));
        header.setBackground(SUBTLE);
        header.setForeground(MUTED);
        header.setFont(new Font("Segoe UI", Font.BOLD, 11));
        header.setReorderingAllowed(false);
    }

    /** Applies semantic colors to status values while leaving normal cells neutral. */
    private static final class StatusCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused,
                int row, int column) {
            Component component = super.getTableCellRendererComponent(
                    table, value, selected, focused, row, column);
            if (component instanceof JComponent label) {
                label.setFont(BODY_FONT);
                label.setBorder(new EmptyBorder(0, 8, 0, 8));
            }
            if (selected) {
                component.setBackground(table.getSelectionBackground());
                component.setForeground(table.getSelectionForeground());
                return component;
            }
            String status = value == null ? "" : value.toString().trim().toLowerCase();
            if (isSuccess(status)) {
                component.setBackground(new Color(0xE4F6EE));
                component.setForeground(new Color(0x11734D));
            } else if (isWarning(status)) {
                component.setBackground(new Color(0xFFF2D6));
                component.setForeground(new Color(0x966100));
            } else if (isDanger(status)) {
                component.setBackground(new Color(0xFDE7EA));
                component.setForeground(new Color(0xB42335));
            } else if (isInfo(status)) {
                component.setBackground(new Color(0xE5F0FF));
                component.setForeground(new Color(0x245EA8));
            } else {
                component.setBackground(table.getBackground());
                component.setForeground(TEXT);
            }
            if (isSuccess(status) || isWarning(status)
                    || isDanger(status) || isInfo(status)) {
                component.setFont(LABEL_FONT);
            }
            return component;
        }

        private boolean isSuccess(String value) {
            return switch (value) {
                case "hoàn tất", "hoan tat", "đã xác nhận", "da xac nhan",
                        "đã cấp phát", "da cap phat", "đang sử dụng", "dang su dung",
                        "đang tồn", "dang ton", "đã đến", "da den" -> true;
                default -> false;
            };
        }

        private boolean isWarning(String value) {
            return switch (value) {
                case "chờ xác nhận", "cho xac nhan", "chờ thực hiện", "cho thuc hien",
                        "chờ kết quả", "cho ket qua", "nháp", "nhap", "chưa xuất",
                        "chua xuat", "chưa đăng ký", "chua dang ky", "sắp hết hạn",
                        "sap het han" -> true;
                default -> false;
            };
        }

        private boolean isDanger(String value) {
            return switch (value) {
                case "đã hủy", "da huy", "hủy", "huy", "vắng mặt", "vang mat",
                        "hết hạn", "het han", "hết hàng", "het hang", "lỗi", "loi" -> true;
                default -> false;
            };
        }

        private boolean isInfo(String value) {
            return switch (value) {
                case "đang khám", "dang kham", "đang thực hiện", "dang thuc hien",
                        "đang xử lý", "dang xu ly", "đã ký", "da ky" -> true;
                default -> false;
            };
        }
    }

    public static JLabel messageLabel() {
        JLabel label = new JLabel(" ");
        label.setFont(BODY_FONT);
        label.setBorder(new EmptyBorder(7, 2, 7, 2));
        return label;
    }

    public static void showSuccess(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Thành công", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Thông tin", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showWarning(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Cần kiểm tra", JOptionPane.WARNING_MESSAGE);
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Không thể thực hiện", JOptionPane.ERROR_MESSAGE);
    }

    /** Hộp thoại lựa chọn có nút hành động được phân màu theo mức độ tác động. */
    public static int showOptionDialog(Component parent, Object message, String title,
            int messageType, Object[] options, Object initialValue) {
        JOptionPane pane = new JOptionPane(message, messageType, JOptionPane.DEFAULT_OPTION,
                null, options, initialValue);
        JDialog dialog = pane.createDialog(parent, title);
        styleOptionButtons(pane);
        dialog.setResizable(false);
        dialog.pack();
        dialog.setMinimumSize(new java.awt.Dimension(560, 190));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);

        Object selected = pane.getValue();
        if (selected == null) {
            return JOptionPane.CLOSED_OPTION;
        }
        for (int i = 0; i < options.length; i++) {
            if (selected.equals(options[i])) {
                return i;
            }
        }
        return JOptionPane.CLOSED_OPTION;
    }

    private static void styleOptionButtons(Component component) {
        if (component instanceof JButton button) {
            String text = button.getText() == null ? "" : button.getText();
            if (text.contains("Hủy") || text.contains("Huy")) {
                secondaryButton(button);
            } else if (text.contains("Xóa") || text.contains("Xoa")
                    || text.contains("Đăng xuất") || text.contains("Dang xuat")
                    || text.contains("Thoát") || text.contains("Thoat")) {
                dangerButton(button);
            } else {
                secondaryButton(button);
            }
            button.setPreferredSize(new java.awt.Dimension(Math.max(150, button.getPreferredSize().width), 42));
        }
        if (component instanceof java.awt.Container container) {
            for (Component child : container.getComponents()) {
                styleOptionButtons(child);
            }
        }
    }

    /** Hiển thị form dialog có kích thước ổn định và có thể cuộn. */
    public static int showFormDialog(Component parent, javax.swing.JPanel form, String title, java.awt.Dimension size) {
        form.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(form);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(size);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        int result = JOptionPane.showConfirmDialog(parent, scroll, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return result;
    }

    public static String friendlyError(Throwable error, String fallback) {
        Throwable current = error;
        while (current != null) {
            if (current.getMessage() != null && !current.getMessage().isBlank()) {
                String message = current.getMessage();
                if (message.toLowerCase().contains("duplicate")
                        || message.toLowerCase().contains("unique")) {
                    return "Dữ liệu đã tồn tại. Vui lòng kiểm tra lại thông tin nhập.";
                }
                if (message.toLowerCase().contains("foreign key")) {
                    return "Dữ liệu đang được sử dụng ở phân hệ khác nên chưa thể thay đổi.";
                }
                return message;
            }
            current = current.getCause();
        }
        return fallback;
    }
}
