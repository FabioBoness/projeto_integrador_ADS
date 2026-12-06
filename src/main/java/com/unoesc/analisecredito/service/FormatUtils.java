package com.unoesc.analisecredito.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Utilitário exposto também aos templates Thymeleaf ({@code @fmt}) para
 * formatação em padrão brasileiro (BRL, porcentagens, datas) e parsing de formulários.
 */
@Component("fmt")
public class FormatUtils {

    private static final Locale PT_BR = new Locale("pt", "BR");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public String moeda(BigDecimal valor) {
        if (valor == null) return "0,00";
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(PT_BR);
        DecimalFormat df = new DecimalFormat("#,##0.00", symbols);
        return df.format(valor);
    }

    public String num(BigDecimal valor, int casas) {
        if (valor == null) return "0";
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(PT_BR);
        String pattern = casas > 0 ? "#,##0." + "0".repeat(casas) : "#,##0";
        return new DecimalFormat(pattern, symbols).format(valor);
    }

    public String num(Double valor, int casas) {
        if (valor == null) return "0";
        return num(BigDecimal.valueOf(valor), casas);
    }

    public String rawDecimal(BigDecimal valor) {
        if (valor == null) return "";
        return valor.stripTrailingZeros().toPlainString();
    }

    public String data(LocalDate d) {
        return d != null ? d.format(DATE_FMT) : "-";
    }

    public String data(LocalDateTime dt) {
        return dt != null ? dt.format(DATE_FMT) : "-";
    }

    public String dataHora(LocalDateTime dt) {
        return dt != null ? dt.format(DATETIME_FMT) : "-";
    }

    public static BigDecimal parseDecimal(String value, BigDecimal defaultVal) {
        if (value == null || value.isBlank()) return defaultVal;
        String raw = value.trim()
            .replace("R$", "")
            .replace("%", "")
            .replace("\u00a0", "")
            .replace(" ", "");
        if (raw.isEmpty()) return defaultVal;
        if (raw.contains(",") && raw.contains(".")) {
            raw = raw.replace(".", "").replace(",", ".");
        } else if (raw.contains(",")) {
            raw = raw.replace(",", ".");
        }
        try {
            return new BigDecimal(raw);
        } catch (NumberFormatException ex) {
            return defaultVal;
        }
    }

    public static Integer parseInt(String value, Integer defaultVal) {
        if (value == null || value.isBlank()) return defaultVal;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            return defaultVal;
        }
    }

    public static BigDecimal round2(BigDecimal v) {
        return v == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : v.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal round4(BigDecimal v) {
        return v == null ? BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP) : v.setScale(4, RoundingMode.HALF_UP);
    }
}
