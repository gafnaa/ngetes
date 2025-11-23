package org.yaml.snakeyaml.tokens;

import java.util.Objects;
import org.yaml.snakeyaml.comments.CommentType;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.tokens.Token;

public final class CommentToken extends Token {
    private final CommentType type;
    private final String value;

    public CommentToken(CommentType type2, String value2, Mark startMark, Mark endMark) {
        super(startMark, endMark);
        Objects.requireNonNull(type2);
        this.type = type2;
        Objects.requireNonNull(value2);
        this.value = value2;
    }

    public CommentType getCommentType() {
        return this.type;
    }

    public String getValue() {
        return this.value;
    }

    public Token.ID getTokenId() {
        return Token.ID.Comment;
    }
}
