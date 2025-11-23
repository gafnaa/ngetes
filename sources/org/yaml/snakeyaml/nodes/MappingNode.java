package org.yaml.snakeyaml.nodes;

import java.util.List;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.error.Mark;

public class MappingNode extends CollectionNode<NodeTuple> {
    private boolean merged;
    private List<NodeTuple> value;

    public MappingNode(Tag tag, boolean resolved, List<NodeTuple> value2, Mark startMark, Mark endMark, DumperOptions.FlowStyle flowStyle) {
        super(tag, startMark, endMark, flowStyle);
        this.merged = false;
        if (value2 != null) {
            this.value = value2;
            this.resolved = resolved;
            return;
        }
        throw new NullPointerException("value in a Node is required.");
    }

    public MappingNode(Tag tag, List<NodeTuple> value2, DumperOptions.FlowStyle flowStyle) {
        this(tag, true, value2, (Mark) null, (Mark) null, flowStyle);
    }

    @Deprecated
    public MappingNode(Tag tag, boolean resolved, List<NodeTuple> value2, Mark startMark, Mark endMark, Boolean flowStyle) {
        this(tag, resolved, value2, startMark, endMark, DumperOptions.FlowStyle.fromBoolean(flowStyle));
    }

    @Deprecated
    public MappingNode(Tag tag, List<NodeTuple> value2, Boolean flowStyle) {
        this(tag, value2, DumperOptions.FlowStyle.fromBoolean(flowStyle));
    }

    public NodeId getNodeId() {
        return NodeId.mapping;
    }

    public List<NodeTuple> getValue() {
        return this.value;
    }

    public void setValue(List<NodeTuple> mergedValue) {
        this.value = mergedValue;
    }

    public void setOnlyKeyType(Class<? extends Object> keyType) {
        for (NodeTuple nodes : this.value) {
            nodes.getKeyNode().setType(keyType);
        }
    }

    public void setTypes(Class<? extends Object> keyType, Class<? extends Object> valueType) {
        for (NodeTuple nodes : this.value) {
            nodes.getValueNode().setType(valueType);
            nodes.getKeyNode().setType(keyType);
        }
    }

    public String toString() {
        StringBuilder buf = new StringBuilder();
        for (NodeTuple node : getValue()) {
            buf.append("{ key=");
            buf.append(node.getKeyNode());
            buf.append("; value=");
            if (node.getValueNode() instanceof CollectionNode) {
                buf.append(System.identityHashCode(node.getValueNode()));
            } else {
                buf.append(node);
            }
            buf.append(" }");
        }
        return "<" + getClass().getName() + " (tag=" + getTag() + ", values=" + buf.toString() + ")>";
    }

    public void setMerged(boolean merged2) {
        this.merged = merged2;
    }

    public boolean isMerged() {
        return this.merged;
    }
}
