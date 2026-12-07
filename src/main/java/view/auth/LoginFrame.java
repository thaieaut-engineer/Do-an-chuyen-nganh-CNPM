package view.auth;

import bus.auth.AuthenticationBUS;
import bus.auth.AuthenticationException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.net.URL;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.ImageIcon;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JComponent;
import model.auth.AuthenticatedSession;
import view.MainFrame;
import view.component.AppIcon;
import view.component.UIStyle;

public final class LoginFrame extends JFrame {
    private static final Logger LOGGER = Logger.getLogger(LoginFrame.class.getName());
    private static final Color BLUE = new Color(0x02B5AB);
    private static final Color TEXT = new Color(34, 48, 67);
    private static final Color MUTED = new Color(93, 108, 126);
    private static final Color BORDER = new Color(229, 234, 240);
    private static final Color SURFACE = new Color(248, 250, 253);

    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final AuthenticationBUS authenticationBUS = new AuthenticationBUS();
    private JButton loginButton;
    private JCheckBox remember;
    private static String rememberedUsername = "";
    private final JLabel error = new JLabel(" ");

    public LoginFrame() {
        super("Đăng nhập | Phòng khám Thu Cúc");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1020, 620);
        setMinimumSize(new Dimension(900, 560));
        setLocationRelativeTo(null);
        setContentPane(createContent());
        getRootPane().setDefaultButton(loginButton);
        username.setText(rememberedUsername);
        remember.setSelected(!rememberedUsername.isEmpty());
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(SURFACE);

        JPanel form = createFormPanel();
        form.setBorder(new EmptyBorder(38, 38, 36, 38));
        JPanel formCard = new RoundedPanel(16, Color.WHITE);
        formCard.setLayout(new BorderLayout());
        formCard.setBorder(new EmptyBorder(0, 0, 0, 0));
        formCard.add(form, BorderLayout.CENTER);
        formCard.setPreferredSize(new Dimension(392, 510));

        JPanel formArea = new JPanel(new GridBagLayout());
        formArea.setBackground(SURFACE);
        formArea.setBorder(new EmptyBorder(26, 28, 26, 28));
        formArea.setPreferredSize(new Dimension(480, 0));
        formArea.setMinimumSize(new Dimension(430, 0));
        GridBagConstraints cardConstraints = new GridBagConstraints();
        cardConstraints.fill = GridBagConstraints.BOTH;
        cardConstraints.weightx = 1;
        cardConstraints.weighty = 0;
        cardConstraints.anchor = GridBagConstraints.CENTER;
        formArea.add(formCard, cardConstraints);
        root.add(formArea, BorderLayout.WEST);
        WelcomePanel welcome = new WelcomePanel();
        welcome.setMinimumSize(new Dimension(400, 0));
        welcome.setPreferredSize(new Dimension(540, 0));
        root.add(welcome, BorderLayout.CENTER);
        return root;
    }

    private JPanel createFormPanel() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        JPanel fields = new JPanel();
        fields.setOpaque(false);
        fields.setLayout(new javax.swing.BoxLayout(fields, javax.swing.BoxLayout.Y_AXIS));
        fields.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        JLabel title = new JLabel("Đăng nhập hệ thống");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        title.setForeground(TEXT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        JLabel brand = new JLabel("PHÒNG KHÁM  •  THU CÚC");
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setForeground(BLUE);
        brand.setFont(new Font("Segoe UI", Font.BOLD, 11));
        fields.add(brand);
        fields.add(Box.vertical(14));
        JLabel subtitle = new JLabel("Đăng nhập để tiếp tục vào hệ thống");
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setForeground(MUTED);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        fields.add(title);
        fields.add(Box.vertical(7));
        fields.add(subtitle);
        fields.add(Box.vertical(25));

        JLabel usernameLabel = fieldLabel("Tên đăng nhập");
        usernameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        fields.add(usernameLabel);
        fields.add(Box.vertical(7));
        fields.add(inputWithIcon(username, "user", "Nhập tên đăng nhập"));
        fields.add(Box.vertical(15));

        JLabel passwordLabel = fieldLabel("Mật khẩu");
        passwordLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        fields.add(passwordLabel);
        fields.add(Box.vertical(7));
        JPanel passwordRow = passwordInput();
        passwordRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        fields.add(passwordRow);
        fields.add(Box.vertical(15));

        fields.add(Box.vertical(12));

        JPanel options = new JPanel(new BorderLayout());
        options.setOpaque(false);
        remember = new JCheckBox("Ghi nhớ đăng nhập");
        remember.setOpaque(false);
        remember.setForeground(MUTED);
        remember.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        JButton forgot = new JButton("Quên mật khẩu?");
        forgot.setBorderPainted(false);
        forgot.setContentAreaFilled(false);
        forgot.setFocusPainted(false);
        forgot.setForeground(BLUE);
        forgot.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        forgot.addActionListener(event -> JOptionPane.showMessageDialog(
                this, "Vui lòng liên hệ quản trị viên để được hỗ trợ đặt lại mật khẩu.",
                "Quên mật khẩu", JOptionPane.INFORMATION_MESSAGE));
        options.add(remember, BorderLayout.WEST);
        options.add(forgot, BorderLayout.EAST);
        options.setAlignmentX(Component.LEFT_ALIGNMENT);
        options.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                options.getPreferredSize().height));
        fields.add(options);
        fields.add(Box.vertical(9));

        error.setForeground(new Color(190, 62, 62));
        error.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        error.setAlignmentX(Component.LEFT_ALIGNMENT);
        error.setMaximumSize(new Dimension(Integer.MAX_VALUE, error.getPreferredSize().height));
        fields.add(error);
        loginButton = createLoginButton();
        fields.add(loginButton);
        fields.add(Box.vertical(12));
        JLabel note = new JLabel("Sử dụng tài khoản được quản trị viên cấp.");
        note.setForeground(MUTED);
        note.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        fields.add(note);

        username.addActionListener(event -> signIn());
        password.addActionListener(event -> signIn());

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        constraints.anchor = GridBagConstraints.CENTER;
        form.add(fields, constraints);
        return form;
    }

    private JButton createLoginButton() {
        JButton login = new JButton("Đăng nhập");
        UIStyle.primaryButton(login);
        login.putClientProperty("FlatLaf.style", "arc: 8; focusWidth: 0");
        login.setFont(new Font("Segoe UI", Font.BOLD, 14));
        applyFieldConstraints(login);
        login.addActionListener(event -> signIn());
        return login;
    }

    private void signIn() {
        String user = username.getText().trim();
        char[] passwordValue = password.getPassword();
        if (user.isEmpty() || passwordValue.length == 0) {
            Arrays.fill(passwordValue, '\0');
            showMessage("Vui lòng nhập tên đăng nhập và mật khẩu.", false);
            return;
        }

        setBusy(true);
        showMessage("Đang xác thực tài khoản...", true);
        new SwingWorker<AuthenticatedSession, Void>() {
            @Override
            protected AuthenticatedSession doInBackground() throws Exception {
                try {
                    return authenticationBUS.authenticate(user, passwordValue);
                } finally {
                    Arrays.fill(passwordValue, '\0');
                }
            }

            @Override
            protected void done() {
                try {
                    AuthenticatedSession session = get();
                    rememberedUsername = remember.isSelected() ? user : "";
                    new MainFrame(session).setVisible(true);
                    dispose();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showMessage("Quá trình đăng nhập bị gián đoạn. Vui lòng thử lại.", false);
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof AuthenticationException) {
                        showMessage(cause.getMessage(), false);
                    } else {
                        LOGGER.log(Level.SEVERE, "Unexpected error while signing in.", cause);
                        showMessage("Không thể hoàn tất đăng nhập. Vui lòng thử lại.", false);
                    }
                } finally {
                    if (isDisplayable()) {
                        password.setText("");
                        setBusy(false);
                    }
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        username.setEnabled(!busy);
        password.setEnabled(!busy);
        remember.setEnabled(!busy);
        loginButton.setEnabled(!busy);
        loginButton.setText(busy ? "Đang xử lý..." : "Đăng nhập");
    }

    private void showMessage(String message, boolean processing) {
        error.setForeground(processing ? BLUE : new Color(190, 62, 62));
        error.setText(message);
    }

    private void togglePassword(JButton toggle) {
        if (password.getEchoChar() == 0) {
            password.setEchoChar('\u2022');
            toggle.setToolTipText("Hiện mật khẩu");
        } else {
            password.setEchoChar((char) 0);
            toggle.setToolTipText("Ẩn mật khẩu");
        }
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return label;
    }

    private void styleInput(JTextField input) {
        UIStyle.field(input);
        input.setPreferredSize(new Dimension(0, 38));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    private JPanel inputWithIcon(JTextField input, String iconName, String placeholder) {
        styleInput(input);
        input.putClientProperty("JTextField.placeholderText", placeholder);
        input.setBorder(new EmptyBorder(8, 2, 8, 8));
        JPanel wrapper = createInputShell();
        JLabel icon = new JLabel(new AppIcon(iconName, MUTED, 16));
        wrapper.add(icon, BorderLayout.WEST);
        wrapper.add(input, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel passwordInput() {
        styleInput(password);
        password.putClientProperty("JPasswordField.placeholderText", "Nhập mật khẩu");
        password.setBorder(new EmptyBorder(8, 2, 8, 2));
        JPanel wrapper = createInputShell();
        wrapper.add(new JLabel(new AppIcon("lock", MUTED, 16)), BorderLayout.WEST);
        wrapper.add(password, BorderLayout.CENTER);
        JButton toggle = new JButton(new AppIcon("eye", BLUE, 16));
        toggle.setToolTipText("Hiện mật khẩu");
        toggle.setBorderPainted(false);
        toggle.setContentAreaFilled(false);
        toggle.setFocusPainted(false);
        toggle.setPreferredSize(new Dimension(28, 32));
        toggle.addActionListener(event -> togglePassword(toggle));
        wrapper.add(toggle, BorderLayout.EAST);
        return wrapper;
    }

    private JPanel createInputShell() {
        JPanel wrapper = new JPanel(new BorderLayout(8, 0));
        wrapper.setOpaque(true);
        wrapper.setBackground(Color.WHITE);
        wrapper.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(0, 10, 0, 6)));
        wrapper.putClientProperty("FlatLaf.style", "arc: 8; focusWidth: 0");
        applyFieldConstraints(wrapper);
        return wrapper;
    }

    private void applyFieldConstraints(JComponent component) {
        component.setPreferredSize(new Dimension(0, 40));
        component.setMinimumSize(new Dimension(0, 40));
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    private static final class Box {
        private static JPanel vertical(int height) {
            JPanel spacer = new JPanel();
            spacer.setOpaque(false);
            spacer.setPreferredSize(new Dimension(1, height));
            spacer.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
            return spacer;
        }
    }

    private static final class RoundedPanel extends JPanel {
        private final int radius;
        private final Color fill;

        private RoundedPanel(int radius, Color fill) {
            this.radius = radius;
            this.fill = fill;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(35, 55, 80, 18));
            g2.fillRoundRect(2, 4, getWidth() - 4, getHeight() - 2, radius, radius);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 4, radius, radius);
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class WelcomePanel extends JPanel {
        private final ImageIcon[] backgrounds;
        private final Timer slideTimer;
        private final Timer fadeTimer;
        private int currentImage;
        private int nextImage;
        private float fadeProgress;

        private WelcomePanel() {
            setOpaque(false);
            URL imageUrl = LoginFrame.class.getResource("/images/login.jpg");
            if (imageUrl == null) {
                throw new IllegalStateException("Không tìm thấy ảnh nền /images/thucuc.jpeg.");
            }
            backgrounds = new ImageIcon[] {
                new ImageIcon(imageUrl),
                loadImage("/images/login2.jpg")
            };
            slideTimer = new Timer(2000, event -> beginTransition());
            fadeTimer = new Timer(40, event -> advanceTransition());
        }

        private ImageIcon loadImage(String resource) {
            URL imageUrl = LoginFrame.class.getResource(resource);
            if (imageUrl == null) {
                throw new IllegalStateException("KhÃ´ng tÃ¬m tháº¥y áº£nh ná»n " + resource + ".");
            }
            return new ImageIcon(imageUrl);
        }

        private void beginTransition() {
            if (fadeTimer.isRunning()) {
                return;
            }
            nextImage = (currentImage + 1) % backgrounds.length;
            fadeProgress = 0f;
            fadeTimer.start();
        }

        private void advanceTransition() {
            fadeProgress = Math.min(1f, fadeProgress + 0.08f);
            repaint();
            if (fadeProgress >= 1f) {
                currentImage = nextImage;
                fadeProgress = 0f;
                fadeTimer.stop();
                repaint();
            }
        }

        @Override
        public void addNotify() {
            super.addNotify();
            if (slideTimer != null) {
                slideTimer.start();
            }
        }

        @Override
        public void removeNotify() {
            if (slideTimer != null) {
                slideTimer.stop();
            }
            if (fadeTimer != null) {
                fadeTimer.stop();
            }
            super.removeNotify();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            int panelWidth = getWidth();
            int panelHeight = getHeight();
            if (panelWidth <= 0 || panelHeight <= 0) {
                return;
            }
            Graphics2D g2 = (Graphics2D) graphics.create();
            Path2D rightRoundedClip = new Path2D.Float();
            rightRoundedClip.moveTo(0, 0);
            rightRoundedClip.lineTo(panelWidth - 24, 0);
            rightRoundedClip.quadTo(panelWidth, 0, panelWidth, 24);
            rightRoundedClip.lineTo(panelWidth, panelHeight - 24);
            rightRoundedClip.quadTo(
                    panelWidth, panelHeight, panelWidth - 24, panelHeight);
            rightRoundedClip.lineTo(0, panelHeight);
            rightRoundedClip.closePath();
            g2.clip(rightRoundedClip);
            g2.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            drawCover(g2, backgrounds[currentImage].getImage(), panelWidth, panelHeight, 1f);
            if (fadeTimer.isRunning()) {
                drawCover(g2, backgrounds[nextImage].getImage(), panelWidth, panelHeight, fadeProgress);
            }

            java.awt.GradientPaint overlay = new java.awt.GradientPaint(
                    0, panelHeight * 0.48f, new Color(20, 42, 91, 0),
                    0, panelHeight, new Color(16, 34, 78, 220));
            g2.setPaint(overlay);
            g2.fillRect(0, 0, panelWidth, panelHeight);

            int left = 44;
            int bottom = panelHeight - 48;
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
            g2.drawString("THU CÚC  /  QUẢN LÝ PHÒNG KHÁM", 44, 38);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 32));
            g2.drawString("Chào mừng trở lại", left, bottom - 44);
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            g2.setColor(new Color(240, 246, 255));
            g2.drawString("Hệ thống quản lý phòng khám Thu Cúc", left, bottom - 14);
            g2.dispose();
        }

        private void drawCover(Graphics2D graphics, java.awt.Image image,
                int panelWidth, int panelHeight, float alpha) {
            int imageWidth = image.getWidth(this);
            int imageHeight = image.getHeight(this);
            double scale = Math.max(
                    (double) panelWidth / imageWidth,
                    (double) panelHeight / imageHeight);
            int width = (int) Math.ceil(imageWidth * scale);
            int height = (int) Math.ceil(imageHeight * scale);
            int x = (panelWidth - width) / 2;
            int y = (panelHeight - height) / 2;
            Graphics2D layer = (Graphics2D) graphics.create();
            layer.setComposite(java.awt.AlphaComposite.getInstance(
                    java.awt.AlphaComposite.SRC_OVER, alpha));
            layer.drawImage(image, x, y, width, height, this);
            layer.dispose();
        }
    }
}
