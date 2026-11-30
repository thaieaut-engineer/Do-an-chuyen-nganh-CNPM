package view;

import model.auth.AuthenticatedSession;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import view.component.AppIcon;
import view.component.UIStyle;

final class HeaderPanel extends JPanel {
    private final JLabel pageTitle = new JLabel("Tổng quan");

    HeaderPanel(AuthenticatedSession session, List<String> pages,
            Consumer<String> onNavigate, Runnable onLogout,
            Runnable onChangePassword, Runnable onToggleSidebar) {
        super(new BorderLayout(0, 8));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, MainFrame.BORDER),
                new EmptyBorder(10, 22, 8, 22)));
        setPreferredSize(new Dimension(0, 72));

        JButton sidebarToggle = iconButton("menu", "Thu gọn / mở rộng thanh điều hướng", 18);
        sidebarToggle.addActionListener(event -> onToggleSidebar.run());

        pageTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        pageTitle.setForeground(MainFrame.TEXT);
        JPanel titleArea = new JPanel(new BorderLayout(14, 0));
        titleArea.setOpaque(false);
        titleArea.add(sidebarToggle, BorderLayout.WEST);
        titleArea.add(pageTitle, BorderLayout.CENTER);

        JTextField search = new JTextField();
        UIStyle.field(search);
        search.putClientProperty("JTextField.placeholderText", "Tìm nhanh chức năng...");
        search.setPreferredSize(new Dimension(280, 36));
        search.setMinimumSize(new Dimension(180, 36));
        search.addActionListener(event -> searchPage(search, pages, onNavigate));
        JButton searchButton = iconButton("search", "Tìm kiếm chức năng", 18);
        searchButton.addActionListener(event -> searchPage(search, pages, onNavigate));
        JPanel searchGroup = new JPanel(new BorderLayout(5, 0));
        searchGroup.setOpaque(false);
        searchGroup.add(search, BorderLayout.CENTER);
        searchGroup.add(searchButton, BorderLayout.EAST);

        JButton notifications = iconButton("bell", "Thông báo", 18);
        notifications.addActionListener(this::showNotifications);

        JButton account = new JButton(session.getEmployeeName(), new AppIcon("user", MainFrame.BLUE, 17));
        account.setToolTipText(session.getDisplayRole());
        account.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        account.setForeground(MainFrame.TEXT);
        account.setBackground(Color.WHITE);
        account.setBorder(new EmptyBorder(6, 6, 6, 4));
        account.setIconTextGap(8);
        account.setFocusPainted(false);
        account.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        account.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MainFrame.BORDER),
                new EmptyBorder(7, 10, 7, 10)));
        account.putClientProperty("JButton.buttonType", "roundRect");
        account.putClientProperty("FlatLaf.style", "focusWidth: 0; hoverBackground: #F1F8F8");
        account.addActionListener(event -> showAccountMenu(
                account, session, onLogout, onChangePassword));

        JPanel actions = new JPanel(new BorderLayout(14, 0));
        actions.setOpaque(false);
        JPanel right = new JPanel(new BorderLayout(12, 0));
        right.setOpaque(false);
        if (session.hasPermission("TAIKHOAN_QUANLY")) {
            right.add(notifications, BorderLayout.WEST);
        }
        right.add(account, BorderLayout.EAST);
        actions.add(searchGroup, BorderLayout.WEST);
        actions.add(right, BorderLayout.EAST);

        JPanel topRow = new JPanel(new BorderLayout(18, 0));
        topRow.setOpaque(false);
        topRow.add(titleArea, BorderLayout.WEST);
        topRow.add(actions, BorderLayout.EAST);

        add(topRow, BorderLayout.CENTER);
    }

    void setPageTitle(String title) {
        pageTitle.setText(title);
    }

    private void searchPage(JTextField search, List<String> pages, Consumer<String> onNavigate) {
        String query = search.getText().trim().toLowerCase();
        if (query.isEmpty()) {
            return;
        }
        for (String page : pages) {
            if (page.toLowerCase().contains(query)) {
                onNavigate.accept(page);
                search.setText("");
                return;
            }
        }
        JOptionPane.showMessageDialog(this, "Không tìm thấy chức năng phù hợp.",
                "Tìm kiếm", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showNotifications(ActionEvent event) {
        JPopupMenu popup = new JPopupMenu();
        JLabel title = new JLabel("  Thông báo gần đây");
        title.setFont(new Font("Segoe UI", Font.BOLD, 12));
        title.setBorder(new EmptyBorder(8, 4, 8, 12));
        popup.add(title);
        popup.add(notificationItem("calendar", "Lịch hẹn mới đang chờ xác nhận"));
        popup.add(notificationItem("equipment", "Có 2 thiết bị cần kiểm tra bảo dưỡng"));
        popup.add(notificationItem("medical", "Bản demo đang sử dụng dữ liệu mẫu"));
        popup.show((JButton) event.getSource(), 0, ((JButton) event.getSource()).getHeight());
    }

    private void showAccountMenu(
            JButton anchor,
            AuthenticatedSession session,
            Runnable onLogout,
            Runnable onChangePassword) {
        JPopupMenu menu = new JPopupMenu();
        javax.swing.JMenuItem accountInfo = new javax.swing.JMenuItem(
                "Thông tin tài khoản", new AppIcon("user", MainFrame.BLUE, 16));
        accountInfo.addActionListener(event -> JOptionPane.showMessageDialog(
                this,
                "Nhân viên: " + session.getEmployeeName()
                        + "\nTên đăng nhập: " + session.getUsername()
                        + "\nVai trò: " + session.getDisplayRole(),
                "Thông tin tài khoản",
                JOptionPane.INFORMATION_MESSAGE));
        menu.add(accountInfo);
        javax.swing.JMenuItem changePassword = new javax.swing.JMenuItem(
                "Đổi mật khẩu", new AppIcon("key", MainFrame.MUTED, 16));
        changePassword.addActionListener(event -> onChangePassword.run());
        menu.add(changePassword);
        menu.addSeparator();
        javax.swing.JMenuItem logout = new javax.swing.JMenuItem(
                "Đăng xuất", new AppIcon("logout", UIStyle.DANGER, 16));
        logout.setForeground(UIStyle.DANGER);
        logout.setBackground(new Color(0xFDE7EA));
        logout.setOpaque(true);
        logout.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        logout.addActionListener(event -> onLogout.run());
        menu.add(logout);
        menu.show(anchor, 0, anchor.getHeight());
    }

    private javax.swing.JMenuItem notificationItem(String icon, String text) {
        return new javax.swing.JMenuItem(text, new AppIcon(icon, MainFrame.TEAL, 15));
    }

    private JButton iconButton(String icon, String tooltip, int size) {
        JButton button = new JButton(new AppIcon(icon, MainFrame.MUTED, size));
        button.setToolTipText(tooltip);
        button.setForeground(MainFrame.MUTED);
        button.setBackground(Color.WHITE);
        button.setBorder(new EmptyBorder(5, 8, 5, 8));
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setHorizontalAlignment(SwingConstants.CENTER);
        return button;
    }
}
