package org.yaml.snakeyaml.tokens;

import java.util.List;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.tokens.Token;

public final class DirectiveToken<T> extends Token {
    private final String name;
    private final List<T> value;

    public DirectiveToken(String name2, List<T> value2, Mark startMark, Mark endMark) {
        super(startMark, endMark);
        this.name = name2;
        if (value2 == null || value2.size() == 2) {
            this.value = value2;
            return;
        }
        throw new YAMLException("Two strings must be provided instead of " + value2.size());
    }

    public String getName() {
        return this.name;
    }

    public List<T> getValue() {
        return this.value;
    }

    public Token.ID getTokenId() {
        return Token.ID.Directive;
    }
}
