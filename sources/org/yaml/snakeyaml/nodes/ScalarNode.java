package org.yaml.snakeyaml.nodes;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.error.Mark;

public class ScalarNode extends Node {
    private final DumperOptions.ScalarStyle style;
    private final String value;

    public ScalarNode(Tag tag, String value2, Mark startMark, Mark endMark, DumperOptions.ScalarStyle style2) {
        this(tag, true, value2, startMark, endMark, style2);
    }

    public ScalarNode(Tag tag, boolean resolved, String value2, Mark startMark, Mark endMark, DumperOptions.ScalarStyle style2) {
        super(tag, startMark, endMark);
        if (value2 != null) {
            this.value = value2;
            if (style2 != null) {
                this.style = style2;
                this.resolved = resolved;
                return;
            }
            throw new NullPointerException("Scalar style must be provided.");
        }
        throw new NullPointerException("value in a Node is required.");
    }

    @Deprecated
    public ScalarNode(Tag tag, String value2, Mark startMark, Mark endMark, Character style2) {
        this(tag, value2, startMark, endMark, DumperOptions.ScalarStyle.createStyle(style2));
    }

    @Deprecated
    public ScalarNode(Tag tag, boolean resolved, String value2, Mark startMark, Mark endMark, Character style2) {
        this(tag, resolved, value2, startMark, endMark, DumperOptions.ScalarStyle.createStyle(style2));
    }

    @Deprecated
    public Character getStyle() {
        return this.style.getChar();
    }

    public DumperOptions.ScalarStyle getScalarStyle() {
        return this.style;
    }

    public NodeId getNodeId() {
        return NodeId.scalar;
    }

    public String getValue() {
        return this.value;
    }

    public String toString() {
        return "<" + getClass().getName() + " (tag=" + getTag() + ", value=" + getValue() + ")>";
    }

    public boolean isPlain() {
        return this.style == DumperOptions.ScalarStyle.PLAIN;
    }
}
