package org.yaml.snakeyaml.events;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.events.Event;

public final class ScalarEvent extends NodeEvent {
    private final ImplicitTuple implicit;
    private final DumperOptions.ScalarStyle style;
    private final String tag;
    private final String value;

    public ScalarEvent(String anchor, String tag2, ImplicitTuple implicit2, String value2, Mark startMark, Mark endMark, DumperOptions.ScalarStyle style2) {
        super(anchor, startMark, endMark);
        this.tag = tag2;
        this.implicit = implicit2;
        if (value2 != null) {
            this.value = value2;
            if (style2 != null) {
                this.style = style2;
                return;
            }
            throw new NullPointerException("Style must be provided.");
        }
        throw new NullPointerException("Value must be provided.");
    }

    @Deprecated
    public ScalarEvent(String anchor, String tag2, ImplicitTuple implicit2, String value2, Mark startMark, Mark endMark, Character style2) {
        this(anchor, tag2, implicit2, value2, startMark, endMark, DumperOptions.ScalarStyle.createStyle(style2));
    }

    public String getTag() {
        return this.tag;
    }

    public DumperOptions.ScalarStyle getScalarStyle() {
        return this.style;
    }

    @Deprecated
    public Character getStyle() {
        return this.style.getChar();
    }

    public String getValue() {
        return this.value;
    }

    public ImplicitTuple getImplicit() {
        return this.implicit;
    }

    /* access modifiers changed from: protected */
    public String getArguments() {
        return super.getArguments() + ", tag=" + this.tag + ", " + this.implicit + ", value=" + this.value;
    }

    public Event.ID getEventId() {
        return Event.ID.Scalar;
    }

    public boolean isPlain() {
        return this.style == DumperOptions.ScalarStyle.PLAIN;
    }
}
