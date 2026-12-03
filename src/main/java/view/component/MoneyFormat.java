package view.component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

/** Shared Vietnamese dong formatting for values shown in the UI. */
public final class MoneyFormat {
    private static final Locale VIETNAMESE = Locale.forLanguageTag("vi-VN");

    private MoneyFormat() {
    }

    public static String format(BigDecimal value) {
        if (value == null) {
            return "0 VNĐ";
        }
        NumberFormat formatter = NumberFormat.getNumberInstance(VIETNAMESE);
        formatter.setGroupingUsed(true);
        formatter.setMinimumFractionDigits(0);
        formatter.setMaximumFractionDigits(0);
        formatter.setRoundingMode(RoundingMode.HALF_UP);
        return formatter.format(value) + " VNĐ";
    }

    /** Value for editable numeric fields; it intentionally has no currency suffix. */
    public static String input(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }
}
