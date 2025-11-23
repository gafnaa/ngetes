package org.yaml.snakeyaml.serializer;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.comments.CommentLine;
import org.yaml.snakeyaml.emitter.Emitable;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.events.AliasEvent;
import org.yaml.snakeyaml.events.CommentEvent;
import org.yaml.snakeyaml.events.DocumentEndEvent;
import org.yaml.snakeyaml.events.DocumentStartEvent;
import org.yaml.snakeyaml.events.ImplicitTuple;
import org.yaml.snakeyaml.events.MappingEndEvent;
import org.yaml.snakeyaml.events.MappingStartEvent;
import org.yaml.snakeyaml.events.ScalarEvent;
import org.yaml.snakeyaml.events.SequenceEndEvent;
import org.yaml.snakeyaml.events.SequenceStartEvent;
import org.yaml.snakeyaml.events.StreamEndEvent;
import org.yaml.snakeyaml.events.StreamStartEvent;
import org.yaml.snakeyaml.nodes.AnchorNode;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeId;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.resolver.Resolver;

public final class Serializer {
    private final AnchorGenerator anchorGenerator;
    private final Map<Node, String> anchors;
    private Boolean closed;
    private final Emitable emitter;
    private final boolean explicitEnd;
    private final Tag explicitRoot;
    private final boolean explicitStart;
    private final Resolver resolver;
    private final Set<Node> serializedNodes;
    private final Map<String, String> useTags;
    private DumperOptions.Version useVersion;

    public Serializer(Emitable emitter2, Resolver resolver2, DumperOptions opts, Tag rootTag) {
        this.emitter = emitter2;
        this.resolver = resolver2;
        this.explicitStart = opts.isExplicitStart();
        this.explicitEnd = opts.isExplicitEnd();
        if (opts.getVersion() != null) {
            this.useVersion = opts.getVersion();
        }
        this.useTags = opts.getTags();
        this.serializedNodes = new HashSet();
        this.anchors = new HashMap();
        this.anchorGenerator = opts.getAnchorGenerator();
        this.closed = null;
        this.explicitRoot = rootTag;
    }

    public void open() throws IOException {
        if (this.closed == null) {
            this.emitter.emit(new StreamStartEvent((Mark) null, (Mark) null));
            this.closed = Boolean.FALSE;
        } else if (Boolean.TRUE.equals(this.closed)) {
            throw new SerializerException("serializer is closed");
        } else {
            throw new SerializerException("serializer is already opened");
        }
    }

    public void close() throws IOException {
        if (this.closed == null) {
            throw new SerializerException("serializer is not opened");
        } else if (!Boolean.TRUE.equals(this.closed)) {
            this.emitter.emit(new StreamEndEvent((Mark) null, (Mark) null));
            this.closed = Boolean.TRUE;
            this.serializedNodes.clear();
            this.anchors.clear();
        }
    }

    public void serialize(Node node) throws IOException {
        if (this.closed == null) {
            throw new SerializerException("serializer is not opened");
        } else if (!this.closed.booleanValue()) {
            this.emitter.emit(new DocumentStartEvent((Mark) null, (Mark) null, this.explicitStart, this.useVersion, this.useTags));
            anchorNode(node);
            if (this.explicitRoot != null) {
                node.setTag(this.explicitRoot);
            }
            serializeNode(node, (Node) null);
            this.emitter.emit(new DocumentEndEvent((Mark) null, (Mark) null, this.explicitEnd));
            this.serializedNodes.clear();
            this.anchors.clear();
        } else {
            throw new SerializerException("serializer is closed");
        }
    }

    private void anchorNode(Node node) {
        if (node.getNodeId() == NodeId.anchor) {
            node = ((AnchorNode) node).getRealNode();
        }
        if (!this.anchors.containsKey(node)) {
            this.anchors.put(node, node.getAnchor() != null ? this.anchorGenerator.nextAnchor(node) : null);
            switch (node.getNodeId()) {
                case sequence:
                    for (Node item : ((SequenceNode) node).getValue()) {
                        anchorNode(item);
                    }
                    return;
                case mapping:
                    for (NodeTuple object : ((MappingNode) node).getValue()) {
                        Node key = object.getKeyNode();
                        Node value = object.getValueNode();
                        anchorNode(key);
                        anchorNode(value);
                    }
                    return;
                default:
                    return;
            }
        } else if (this.anchors.get(node) == null) {
            this.anchors.put(node, this.anchorGenerator.nextAnchor(node));
        }
    }

    private void serializeNode(Node node, Node parent) throws IOException {
        if (node.getNodeId() == NodeId.anchor) {
            node = ((AnchorNode) node).getRealNode();
        }
        String tAlias = this.anchors.get(node);
        if (this.serializedNodes.contains(node)) {
            this.emitter.emit(new AliasEvent(tAlias, (Mark) null, (Mark) null));
            return;
        }
        this.serializedNodes.add(node);
        switch (node.getNodeId()) {
            case sequence:
                SequenceNode seqNode = (SequenceNode) node;
                serializeComments(node.getBlockComments());
                this.emitter.emit(new SequenceStartEvent(tAlias, node.getTag().getValue(), node.getTag().equals(this.resolver.resolve(NodeId.sequence, (String) null, true)), (Mark) null, (Mark) null, seqNode.getFlowStyle()));
                for (Node item : seqNode.getValue()) {
                    serializeNode(item, node);
                }
                this.emitter.emit(new SequenceEndEvent((Mark) null, (Mark) null));
                serializeComments(node.getInLineComments());
                serializeComments(node.getEndComments());
                return;
            case scalar:
                ScalarNode scalarNode = (ScalarNode) node;
                serializeComments(node.getBlockComments());
                this.emitter.emit(new ScalarEvent(tAlias, node.getTag().getValue(), new ImplicitTuple(node.getTag().equals(this.resolver.resolve(NodeId.scalar, scalarNode.getValue(), true)), node.getTag().equals(this.resolver.resolve(NodeId.scalar, scalarNode.getValue(), false))), scalarNode.getValue(), (Mark) null, (Mark) null, scalarNode.getScalarStyle()));
                serializeComments(node.getInLineComments());
                serializeComments(node.getEndComments());
                return;
            default:
                serializeComments(node.getBlockComments());
                boolean implicitM = node.getTag().equals(this.resolver.resolve(NodeId.mapping, (String) null, true));
                MappingNode mnode = (MappingNode) node;
                List<NodeTuple> map = mnode.getValue();
                if (mnode.getTag() != Tag.COMMENT) {
                    this.emitter.emit(new MappingStartEvent(tAlias, mnode.getTag().getValue(), implicitM, (Mark) null, (Mark) null, mnode.getFlowStyle()));
                    for (NodeTuple row : map) {
                        Node key = row.getKeyNode();
                        Node value = row.getValueNode();
                        serializeNode(key, mnode);
                        serializeNode(value, mnode);
                    }
                    this.emitter.emit(new MappingEndEvent((Mark) null, (Mark) null));
                    serializeComments(node.getInLineComments());
                    serializeComments(node.getEndComments());
                    return;
                }
                return;
        }
    }

    private void serializeComments(List<CommentLine> comments) throws IOException {
        if (comments != null) {
            for (CommentLine line : comments) {
                this.emitter.emit(new CommentEvent(line.getCommentType(), line.getValue(), line.getStartMark(), line.getEndMark()));
            }
        }
    }
}
