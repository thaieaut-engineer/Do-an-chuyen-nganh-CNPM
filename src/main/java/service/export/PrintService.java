package service.export;

import java.awt.print.PrinterException;
import javax.swing.JTable;
import javax.swing.JTextArea;

/** Thin printing adapter; PDF and print callers use the same report data. */
public final class PrintService {
    public boolean print(JTextArea preview) throws PrinterException {
        if (preview == null) {
            throw new IllegalArgumentException("Thiếu nội dung cần in.");
        }
        return preview.print();
    }

    public boolean print(JTable table) throws PrinterException {
        if (table == null) {
            throw new IllegalArgumentException("Thiếu bảng dữ liệu cần in.");
        }
        return table.print(JTable.PrintMode.FIT_WIDTH);
    }
}
