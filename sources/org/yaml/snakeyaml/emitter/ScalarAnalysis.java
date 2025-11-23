package org.yaml.snakeyaml.emitter;

public final class ScalarAnalysis {
    private final boolean allowBlock;
    private final boolean allowBlockPlain;
    private final boolean allowFlowPlain;
    private final boolean allowSingleQuoted;
    private final boolean empty;
    private final boolean multiline;
    private final String scalar;

    public ScalarAnalysis(String scalar2, boolean empty2, boolean multiline2, boolean allowFlowPlain2, boolean allowBlockPlain2, boolean allowSingleQuoted2, boolean allowBlock2) {
        this.scalar = scalar2;
        this.empty = empty2;
        this.multiline = multiline2;
        this.allowFlowPlain = allowFlowPlain2;
        this.allowBlockPlain = allowBlockPlain2;
        this.allowSingleQuoted = allowSingleQuoted2;
        this.allowBlock = allowBlock2;
    }

    public String getScalar() {
        return this.scalar;
    }

    public boolean isEmpty() {
        return this.empty;
    }

    public boolean isMultiline() {
        return this.multiline;
    }

    public boolean isAllowFlowPlain() {
        return this.allowFlowPlain;
    }

    public boolean isAllowBlockPlain() {
        return this.allowBlockPlain;
    }

    public boolean isAllowSingleQuoted() {
        return this.allowSingleQuoted;
    }

    public boolean isAllowBlock() {
        return this.allowBlock;
    }
}
