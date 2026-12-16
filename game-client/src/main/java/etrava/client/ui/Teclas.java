package etrava.client.ui;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lê um trecho de dica de rodapé ("Enter escolhe", "1 a 9 escolhe", "I fecha") e separa a tecla do
 * resto (U1b): a tecla vira plaquinha, o resto texto. Trecho sem tecla conhecida volta inteiro como texto.
 */
final class Teclas {
    private static final Pattern TECLA = Pattern.compile(
            "^(Setas|Enter|Esc|Espaço|Tab|Shift|Ctrl|F\\d{1,2}|\\d a \\d|[A-Z0-9])(?=\\s|$)\\s*(.*)$");

    private Teclas() {}

    /** {@code [tecla ou null, resto]}; "1 a 9" vira "1–9". */
    static String[] separar(String trecho) {
        Matcher m = TECLA.matcher(trecho);
        if (!m.matches()) return new String[] {null, trecho};
        String t = m.group(1);
        if (t.matches("\\d a \\d")) t = t.charAt(0) + "–" + t.charAt(t.length() - 1);
        return new String[] {t, m.group(2)};
    }
}
