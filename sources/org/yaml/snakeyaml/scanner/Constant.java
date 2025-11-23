package org.yaml.snakeyaml.scanner;

import java.util.Arrays;

public final class Constant {
    public static final Constant ALPHA = new Constant(ALPHA_S);
    private static final String ALPHA_S = "abcdefghijklmnopqrstuvwxyz0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ-_";
    private static final String FULL_LINEBR_S = "\r\n  ";
    public static final Constant LINEBR = new Constant(LINEBR_S);
    private static final String LINEBR_S = "\n  ";
    public static final Constant NULL_BL_LINEBR = new Constant(NULL_BL_LINEBR_S);
    private static final String NULL_BL_LINEBR_S = " \u0000\r\n  ";
    public static final Constant NULL_BL_T = new Constant(NULL_BL_T_S);
    public static final Constant NULL_BL_T_LINEBR = new Constant(NULL_BL_T_LINEBR_S);
    private static final String NULL_BL_T_LINEBR_S = "\t \u0000\r\n  ";
    private static final String NULL_BL_T_S = "\u0000 \t";
    public static final Constant NULL_OR_LINEBR = new Constant(NULL_OR_LINEBR_S);
    private static final String NULL_OR_LINEBR_S = "\u0000\r\n  ";
    public static final Constant URI_CHARS = new Constant(URI_CHARS_S);
    private static final String URI_CHARS_S = "abcdefghijklmnopqrstuvwxyz0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ-_-;/?:@&=+$,_.!~*'()[]%";
    boolean[] contains = new boolean[128];
    private String content;
    boolean noASCII = false;

    private Constant(String content2) {
        Arrays.fill(this.contains, false);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < content2.length(); i++) {
            int c = content2.codePointAt(i);
            if (c < 128) {
                this.contains[c] = true;
            } else {
                sb.appendCodePoint(c);
            }
        }
        if (sb.length() > 0) {
            this.noASCII = true;
            this.content = sb.toString();
        }
    }

    public boolean has(int c) {
        if (c < 128) {
            return this.contains[c];
        }
        return this.noASCII && this.content.indexOf(c) != -1;
    }

    public boolean hasNo(int c) {
        return !has(c);
    }

    public boolean has(int c, String additional) {
        return has(c) || additional.indexOf(c) != -1;
    }

    public boolean hasNo(int c, String additional) {
        return !has(c, additional);
    }
}
