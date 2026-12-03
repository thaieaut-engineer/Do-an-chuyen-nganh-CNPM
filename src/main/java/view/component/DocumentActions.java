package view.component;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.print.PrinterException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Reusable preview, print and UTF-8 export actions for clinic documents. */
public final class DocumentActions {
    private DocumentActions() {
    }

    public static void open(Component owner, String title, String defaultFileName, String content) {
        Window parent = owner instanceof Window window ? window
                : javax.swing.SwingUtilities.getWindowAncestor(owner);
        JDialog dialog = new JDialog(parent, title, JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout(10, 10));

        JTextArea preview = new JTextArea(content == null ? "" : content);
        preview.setEditable(false);
        preview.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        preview.setLineWrap(false);
        preview.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        dialog.add(new JScrollPane(preview), BorderLayout.CENTER);

        JLabel hint = new JLabel("Kiểm tra nội dung trước khi in hoặc lưu file.");
        hint.setHorizontalAlignment(SwingConstants.LEFT);
        hint.setForeground(UIStyle.MUTED);
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        footer.add(hint, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton close = new JButton("Đóng");
        JButton export = new JButton("Xuất file");
        JButton print = new JButton("In");
        UIStyle.secondaryButton(close);
        UIStyle.secondaryButton(export);
        UIStyle.primaryButton(print);
        close.addActionListener(e -> dialog.dispose());
        export.addActionListener(e -> export(owner, defaultFileName, preview.getText()));
        print.addActionListener(e -> print(owner, title, preview));
        actions.add(close);
        actions.add(export);
        actions.add(print);
        footer.add(actions, BorderLayout.EAST);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setMinimumSize(new Dimension(760, 520));
        dialog.setSize(900, 650);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    private static void export(Component owner, String defaultFileName, String content) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Xuất chứng từ");
        chooser.setSelectedFile(new java.io.File(defaultFileName + ".txt"));
        chooser.setFileFilter(new FileNameExtensionFilter("Văn bản UTF-8 (*.txt)", "txt"));
        if (chooser.showSaveDialog(owner) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path path = chooser.getSelectedFile().toPath();
        if (!path.getFileName().toString().toLowerCase().endsWith(".txt")) {
            path = path.resolveSibling(path.getFileName() + ".txt");
        }
        try {
            Files.writeString(path, content == null ? "" : content, StandardCharsets.UTF_8);
            UIStyle.showSuccess(owner, "Đã xuất chứng từ: " + path.getFileName());
        } catch (IOException exception) {
            UIStyle.showError(owner, "Không thể xuất chứng từ: " + exception.getMessage());
        }
    }

    private static void print(Component owner, String title, JTextArea preview) {
        try {
            if (!preview.print()) {
                UIStyle.showInfo(owner, "Đã hủy thao tác in.");
            }
        } catch (PrinterException exception) {
            UIStyle.showError(owner, "Không thể in " + title + ": " + exception.getMessage());
        }
    }
}
