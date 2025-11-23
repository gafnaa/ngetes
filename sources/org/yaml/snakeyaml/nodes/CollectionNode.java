package org.yaml.snakeyaml.nodes;

import java.util.List;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.error.Mark;

public abstract class CollectionNode<T> extends Node {
    private DumperOptions.FlowStyle flowStyle;

    public abstract List<T> getValue();

    public CollectionNode(Tag tag, Mark startMark, Mark endMark, DumperOptions.FlowStyle flowStyle2) {
        super(tag, startMark, endMark);
        setFlowStyle(flowStyle2);
    }

    @Deprecated
    public CollectionNode(Tag tag, Mark startMark, Mark endMark, Boolean flowStyle2) {
        this(tag, startMark, endMark, DumperOptions.FlowStyle.fromBoolean(flowStyle2));
    }

    public DumperOptions.FlowStyle getFlowStyle() {
        return this.flowStyle;
    }

    public void setFlowStyle(DumperOptions.FlowStyle flowStyle2) {
        if (flowStyle2 != null) {
            this.flowStyle = flowStyle2;
            return;
        }
        throw new NullPointerException("Flow style must be provided.");
    }

    @Deprecated
    public void setFlowStyle(Boolean flowStyle2) {
        setFlowStyle(DumperOptions.FlowStyle.fromBoolean(flowStyle2));
    }

    public void setEndMark(Mark endMark) {
        this.endMark = endMark;
    }
}
