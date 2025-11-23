package org.yaml.snakeyaml.tokens;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.tokens.Token;

public final class ScalarToken extends Token {
    private final boolean plain;
    private final DumperOptions.ScalarStyle style;
    private final String value;

    /* JADX WARNING: Illegal instructions before constructor call */
    /* Code decompiled incorrectly, please refer to instructions dump. */
    public ScalarToken(java.lang.String r7, org.yaml.snakeyaml.error.Mark r8, org.yaml.snakeyaml.error.Mark r9, boolean r10) {
        /*
            r6 = this;
            org.yaml.snakeyaml.DumperOptions$ScalarStyle r5 = org.yaml.snakeyaml.DumperOptions.ScalarStyle.PLAIN
            r0 = r6
            r1 = r7
            r3 = r8
            r4 = r9
            r2 = r10
            r0.<init>(r1, r2, r3, r4, r5)
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: org.yaml.snakeyaml.tokens.ScalarToken.<init>(java.lang.String, org.yaml.snakeyaml.error.Mark, org.yaml.snakeyaml.error.Mark, boolean):void");
    }

    public ScalarToken(String value2, boolean plain2, Mark startMark, Mark endMark, DumperOptions.ScalarStyle style2) {
        super(startMark, endMark);
        this.value = value2;
        this.plain = plain2;
        if (style2 != null) {
            this.style = style2;
            return;
        }
        throw new NullPointerException("Style must be provided.");
    }

    public boolean getPlain() {
        return this.plain;
    }

    public String getValue() {
        return this.value;
    }

    public DumperOptions.ScalarStyle getStyle() {
        return this.style;
    }

    public Token.ID getTokenId() {
        return Token.ID.Scalar;
    }
}
