package org.yaml.snakeyaml.nodes;

import java.util.List;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.error.Mark;

public class SequenceNode extends CollectionNode<Node> {
    private final List<Node> value;

    public SequenceNode(Tag tag, boolean resolved, List<Node> value2, Mark startMark, Mark endMark, DumperOptions.FlowStyle flowStyle) {
        super(tag, startMark, endMark, flowStyle);
        if (value2 != null) {
            this.value = value2;
            this.resolved = resolved;
            return;
        }
        throw new NullPointerException("value in a Node is required.");
    }

    public SequenceNode(Tag tag, List<Node> value2, DumperOptions.FlowStyle flowStyle) {
        this(tag, true, value2, (Mark) null, (Mark) null, flowStyle);
    }

    @Deprecated
    public SequenceNode(Tag tag, List<Node> value2, Boolean style) {
        this(tag, value2, DumperOptions.FlowStyle.fromBoolean(style));
    }

    @Deprecated
    public SequenceNode(Tag tag, boolean resolved, List<Node> value2, Mark startMark, Mark endMark, Boolean style) {
        this(tag, resolved, value2, startMark, endMark, DumperOptions.FlowStyle.fromBoolean(style));
    }

    public NodeId getNodeId() {
        return NodeId.sequence;
    }

    public List<Node> getValue() {
        return this.value;
    }

    public void setListType(Class<? extends Object> listType) {
        for (Node node : this.value) {
            node.setType(listType);
        }
    }

    public String toString() {
        return "<" + getClass().getName() + " (tag=" + getTag() + ", value=" + getValue() + ")>";
    }
}
