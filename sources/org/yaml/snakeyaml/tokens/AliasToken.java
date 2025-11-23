package org.yaml.snakeyaml.tokens;

import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.tokens.Token;

public final class AliasToken extends Token {
    private final String value;

    public AliasToken(String value2, Mark startMark, Mark endMark) {
        super(startMark, endMark);
        if (value2 != null) {
            this.value = value2;
            return;
        }
        throw new NullPointerException("alias is expected");
    }

    public String getValue() {
        return this.value;
    }

    public Token.ID getTokenId() {
        return Token.ID.Alias;
    }
}
