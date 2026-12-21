package de.kuby.kubyplugins.ui;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Buchstaben-Tabelle der UI 2.0 (Kuby UI 1.5, aus dem Archiv „Kuby-UI-2.0-Belohnungen“ übernommen). Je Zeichen
 * neun Zeilen als Bitmaske (Bit 0 = rechte Spalte). {@link Aurora} baut daraus seine Schriftschnitte und Laufweiten;
 * eine Änderung hier verlangt einen neuen Pack-Bau (Pack-Teil in tools/assets/ui2/belohnungen).
 */
public final class KubyType {
    private KubyType() {
    }

    public static final int BASE = 0xF000, BIG = 0xF100, SPACE = 0xF2FF;
    public static final Map<Character, int[]> GLYPHS = new LinkedHashMap<>();
    private static String keys;

    private static void add(char ch, String code) {
        if (code.length() != 18) throw new IllegalArgumentException("glyph " + ch);
        int[] bits = new int[9];
        for (int i = 0; i < 9; i++) bits[i] = Integer.parseInt(code.substring(2 * i, 2 * i + 2), 16);
        GLYPHS.put(ch, bits);
    }

    /** Breite der Tinte in Spalten. */
    public static int ink(int[] rows) {
        int all = 0;
        for (int r : rows) all |= r;
        return 32 - Integer.numberOfLeadingZeros(all);
    }

    /** Breite in GUI-Pixeln, -1 bei einem Zeichen außerhalb der Tabelle. */
    public static int width(String s, int scale) {
        int w = 0;
        for (char c : s.toCharArray()) {
            if (c == ' ') {
                w += 4;
                continue;
            }
            int[] g = GLYPHS.get(c);
            if (g == null) return -1;
            w += (ink(g) + 1) * scale + 1;
        }
        return w;
    }

    public static String encode(String s, int scale) {
        if (keys == null) {
            StringBuilder k = new StringBuilder();
            GLYPHS.keySet().forEach(k::append);
            keys = k.toString();
        }
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray())
            b.append((char) (c == ' ' ? SPACE : (scale == 1 ? BASE : BIG) + keys.indexOf(String.valueOf(c))));
        return b.toString();
    }

    static {
        add('A', "00000e11111f111111");
        add('a', "000000000e010f110f");
        add('B', "00001e11111e11111e");
        add('b', "000010101e1111111e");
        add('C', "00000f10101010100f");
        add('c', "000000000708080807");
        add('D', "00001e11111111111e");
        add('d', "000001010f1111110f");
        add('E', "00001f10101e10101f");
        add('e', "000000000e111f100e");
        add('F', "00001f10101e101010");
        add('f', "00000304040e040404");
        add('G', "00000f10101311110f");
        add('g', "000000000f11110f01");
        add('H', "00001111111f111111");
        add('h', "000010101e11111111");
        add('I', "000007020202020207");
        add('i', "000001000101010101");
        add('J', "00000f01010101110e");
        add('j', "000001000101010106");
        add('K', "000011121418141211");
        add('k', "00000808090a0c0a09");
        add('L', "00001010101010101f");
        add('l', "000002020202020201");
        add('M', "0000111b1515111111");
        add('m', "000000003629292929");
        add('N', "000011191513111111");
        add('n', "000000001e11111111");
        add('O', "00000e11111111110e");
        add('o', "000000000e1111110e");
        add('P', "00001e11111e101010");
        add('p', "000000001e11111e10");
        add('Q', "00000e11111115120d");
        add('q', "000000000f11110f01");
        add('R', "00001e11111e141211");
        add('r', "000000000b0c080808");
        add('S', "00000f10100e01011e");
        add('s', "00000000070806010e");
        add('T', "00001f040404040404");
        add('t', "000004040e04040403");
        add('U', "00001111111111110e");
        add('u', "00000000111111110f");
        add('V', "0000111111110a0a04");
        add('v', "000000001111110a04");
        add('W', "000011111115151b11");
        add('w', "000000002121212d12");
        add('X', "000011110a040a1111");
        add('x', "00000000110a040a11");
        add('Y', "000011110a04040404");
        add('y', "000000001111110f01");
        add('Z', "00001f01020408101f");
        add('z', "000000000f0102040f");
        add('0', "00000e11131519110e");
        add('1', "0000040c040404040e");
        add('2', "00000e11010204081f");
        add('3', "00001e01010e01011e");
        add('4', "000002060a121f0202");
        add('5', "00001f10101e01011e");
        add('6', "00000e10101e11110e");
        add('7', "00001f010204080808");
        add('8', "00000e11110e11110e");
        add('9', "00000e11110f01010e");
        add('\u00c4', "0a000e11111f111111");
        add('\u00e4', "00000a000e010f110f");
        add('\u00d6', "0a000e11111111110e");
        add('\u00f6', "00000a000e1111110e");
        add('\u00dc', "0a001111111111110e");
        add('\u00fc', "00000a00111111110f");
        add('\u00df', "00000609090a09090a");
        add('\u00b7', "000000000003030000");
        add('-', "00000000000f000000");
        add('/', "000001010202040408");
        add('.', "000000000000000101");
        add('+', "00000004041f040400");
        add(':', "000000010100000101");
        add('_', "00000000000000001f");
        add('!', "000001010101010001");
        add('?', "00000e110102040004");
        add('\u00d7', "000000110a040a1100");
        add('$', "0000040f140e051e04");
    }
}
