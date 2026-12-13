package com.subtracker.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Formats monetary amounts with BigDecimal precision and currency symbols.
 */
public final class CurrencyFormatter {

    public static final List<String> SUPPORTED_CURRENCIES = List.of(
            "USD", "EUR", "GBP", "BDT", "INR", "CAD", "AUD", "JPY"
    );

    private static final Map<String, String> SYMBOLS = Map.of(
            "USD", "$",
            "EUR", "€",
            "GBP", "£",
            "BDT", "৳",
            "INR", "₹",
            "CAD", "CA$",
            "AUD", "A$",
            "JPY", "¥"
    );

    private CurrencyFormatter() {
    }

    public static String getSymbol(String currencyCode) {
        if (currencyCode == null || currencyCode.isBlank()) {
            return "$";
        }
        String code = currencyCode.trim().toUpperCase(Locale.ROOT);
        return SYMBOLS.getOrDefault(code, code + " ");
    }

    public static String format(BigDecimal amount, String currencyCode) {
        BigDecimal safeAmount = amount != null ? amount : BigDecimal.ZERO;
        String code = (currencyCode == null || currencyCode.isBlank())
                ? "USD"
                : currencyCode.trim().toUpperCase(Locale.ROOT);

        int scale = "JPY".equals(code) ? 0 : 2;
        BigDecimal scaled = safeAmount.setScale(scale, RoundingMode.HALF_UP);

        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.US);
        DecimalFormat df = scale == 0
                ? new DecimalFormat("#,##0", symbols)
                : new DecimalFormat("#,##0.00", symbols);

        String prefix = getSymbol(code);
        if (scaled.signum() < 0) {
            return "-" + prefix + df.format(scaled.abs());
        }
        return prefix + df.format(scaled);
    }

    public static String formatPlain(BigDecimal amount) {
        BigDecimal safeAmount = amount != null ? amount : BigDecimal.ZERO;
        return safeAmount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
