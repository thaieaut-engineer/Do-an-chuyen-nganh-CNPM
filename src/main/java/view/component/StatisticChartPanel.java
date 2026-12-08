package view.component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Arrays;
import javax.swing.JPanel;

/** Biểu đồ cột gọn dùng cho các tab thống kê kho. */
public final class StatisticChartPanel extends JPanel {
    private String[] labels = new String[0];
    private double[] values = new double[0];
    private Color[] colors = new Color[0];

    public StatisticChartPanel() {
        setOpaque(false);
        setPreferredSize(new java.awt.Dimension(0, 190));
    }

    public void setData(String[] labels, double[] values, Color[] colors) {
        if (labels == null || values == null || labels.length != values.length) {
            throw new IllegalArgumentException("Dữ liệu biểu đồ không hợp lệ.");
        }
        this.labels = Arrays.copyOf(labels, labels.length);
        this.values = Arrays.copyOf(values, values.length);
        this.colors = colors == null ? new Color[0] : Arrays.copyOf(colors, colors.length);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        int left = 42;
        int right = 18;
        int top = 18;
        int bottom = 48;
        int width = Math.max(1, getWidth() - left - right);
        int height = Math.max(1, getHeight() - top - bottom);
        g.setColor(new Color(0xD9E2EC));
        g.setStroke(new BasicStroke(1f));
        g.drawLine(left, top, left, top + height);
        g.drawLine(left, top + height, left + width, top + height);

        if (values.length == 0) {
            g.setColor(new Color(0x718096));
            g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            g.drawString("Chưa có dữ liệu thống kê.", left + 10, top + height / 2);
            g.dispose();
            return;
        }

        double max = 1;
        for (double value : values) {
            max = Math.max(max, value);
        }
        int slot = Math.max(1, width / values.length);
        int barWidth = Math.max(18, Math.min(54, slot - 18));
        g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        for (int i = 0; i < values.length; i++) {
            int barHeight = (int) Math.round(height * Math.max(0, values[i]) / max);
            int x = left + i * slot + (slot - barWidth) / 2;
            int y = top + height - barHeight;
            g.setColor(colors.length == 0 ? new Color(0x0D9488)
                    : colors[Math.min(i, colors.length - 1)]);
            g.fillRoundRect(x, y, barWidth, barHeight, 8, 8);
            g.setColor(new Color(0x334155));
            String value = format(values[i]);
            int valueWidth = g.getFontMetrics().stringWidth(value);
            g.drawString(value, x + (barWidth - valueWidth) / 2,
                    Math.max(top + 12, y - 5));
            String label = labels[i] == null ? "" : labels[i];
            int labelWidth = g.getFontMetrics().stringWidth(label);
            g.drawString(label, x + (barWidth - labelWidth) / 2,
                    top + height + 20);
        }
        g.dispose();
    }

    private static String format(double value) {
        return value == Math.rint(value)
                ? Long.toString((long) value)
                : String.format(java.util.Locale.forLanguageTag("vi-VN"), "%.1f", value);
    }
}
