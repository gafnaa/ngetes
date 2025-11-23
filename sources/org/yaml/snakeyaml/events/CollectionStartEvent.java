package org.yaml.snakeyaml.events;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.error.Mark;

public abstract class CollectionStartEvent extends NodeEvent {
    private final DumperOptions.FlowStyle flowStyle;
    private final boolean implicit;
    private final String tag;

    public CollectionStartEvent(String anchor, String tag2, boolean implicit2, Mark startMark, Mark endMark, DumperOptions.FlowStyle flowStyle2) {
        super(anchor, startMark, endMark);
        this.tag = tag2;
        this.implicit = implicit2;
        if (flowStyle2 != null) {
            this.flowStyle = flowStyle2;
            return;
        }
        throw new NullPointerException("Flow style must be provided.");
    }

    @Deprecated
    public CollectionStartEvent(String anchor, String tag2, boolean implicit2, Mark startMark, Mark endMark, Boolean flowStyle2) {
        this(anchor, tag2, implicit2, startMark, endMark, DumperOptions.FlowStyle.fromBoolean(flowStyle2));
    }

    public String getTag() {
        return this.tag;
    }

    public boolean getImplicit() {
        return this.implicit;
    }

    public DumperOptions.FlowStyle getFlowStyle() {
        return this.flowStyle;
    }

    /* access modifiers changed from: protected */
    public String getArguments() {
        return super.getArguments() + ", tag=" + this.tag + ", implicit=" + this.implicit;
    }

    public boolean isFlow() {
        return DumperOptions.FlowStyle.FLOW == this.flowStyle;
    }
}
