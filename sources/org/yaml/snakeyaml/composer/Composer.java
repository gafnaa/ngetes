package org.yaml.snakeyaml.composer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.comments.CommentEventsCollector;
import org.yaml.snakeyaml.comments.CommentLine;
import org.yaml.snakeyaml.comments.CommentType;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.events.AliasEvent;
import org.yaml.snakeyaml.events.Event;
import org.yaml.snakeyaml.events.MappingStartEvent;
import org.yaml.snakeyaml.events.NodeEvent;
import org.yaml.snakeyaml.events.ScalarEvent;
import org.yaml.snakeyaml.events.SequenceStartEvent;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeId;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.parser.Parser;
import org.yaml.snakeyaml.resolver.Resolver;

public class Composer {
    private final Map<String, Node> anchors;
    private final CommentEventsCollector blockCommentsCollector;
    private final CommentEventsCollector inlineCommentsCollector;
    private final LoaderOptions loadingConfig;
    private int nestingDepth;
    private final int nestingDepthLimit;
    private int nonScalarAliasesCount;
    protected final Parser parser;
    private final Set<Node> recursiveNodes;
    private final Resolver resolver;

    @Deprecated
    public Composer(Parser parser2, Resolver resolver2) {
        this(parser2, resolver2, new LoaderOptions());
    }

    public Composer(Parser parser2, Resolver resolver2, LoaderOptions loadingConfig2) {
        this.nonScalarAliasesCount = 0;
        this.nestingDepth = 0;
        this.parser = parser2;
        this.resolver = resolver2;
        this.anchors = new HashMap();
        this.recursiveNodes = new HashSet();
        this.loadingConfig = loadingConfig2;
        this.blockCommentsCollector = new CommentEventsCollector(parser2, CommentType.BLANK_LINE, CommentType.BLOCK);
        this.inlineCommentsCollector = new CommentEventsCollector(parser2, CommentType.IN_LINE);
        this.nestingDepthLimit = loadingConfig2.getNestingDepthLimit();
    }

    public boolean checkNode() {
        if (this.parser.checkEvent(Event.ID.StreamStart)) {
            this.parser.getEvent();
        }
        return !this.parser.checkEvent(Event.ID.StreamEnd);
    }

    public Node getNode() {
        this.blockCommentsCollector.collectEvents();
        if (this.parser.checkEvent(Event.ID.StreamEnd)) {
            List<CommentLine> commentLines = this.blockCommentsCollector.consume();
            Mark startMark = commentLines.get(0).getStartMark();
            Node node = new MappingNode(Tag.COMMENT, false, Collections.emptyList(), startMark, (Mark) null, DumperOptions.FlowStyle.BLOCK);
            node.setBlockComments(commentLines);
            return node;
        }
        this.parser.getEvent();
        Node node2 = composeNode((Node) null);
        this.blockCommentsCollector.collectEvents();
        if (!this.blockCommentsCollector.isEmpty()) {
            node2.setEndComments(this.blockCommentsCollector.consume());
        }
        this.parser.getEvent();
        this.anchors.clear();
        this.recursiveNodes.clear();
        return node2;
    }

    public Node getSingleNode() {
        this.parser.getEvent();
        Node document = null;
        if (!this.parser.checkEvent(Event.ID.StreamEnd)) {
            document = getNode();
        }
        if (!this.parser.checkEvent(Event.ID.StreamEnd)) {
            throw new ComposerException("expected a single document in the stream", document != null ? document.getStartMark() : null, "but found another document", this.parser.getEvent().getStartMark());
        }
        this.parser.getEvent();
        return document;
    }

    private Node composeNode(Node parent) {
        Node node;
        this.blockCommentsCollector.collectEvents();
        if (parent != null) {
            this.recursiveNodes.add(parent);
        }
        if (this.parser.checkEvent(Event.ID.Alias)) {
            AliasEvent event = (AliasEvent) this.parser.getEvent();
            String anchor = event.getAnchor();
            if (this.anchors.containsKey(anchor)) {
                node = this.anchors.get(anchor);
                if (!(node instanceof ScalarNode)) {
                    this.nonScalarAliasesCount++;
                    if (this.nonScalarAliasesCount > this.loadingConfig.getMaxAliasesForCollections()) {
                        throw new YAMLException("Number of aliases for non-scalar nodes exceeds the specified max=" + this.loadingConfig.getMaxAliasesForCollections());
                    }
                }
                if (this.recursiveNodes.remove(node)) {
                    node.setTwoStepsConstruction(true);
                }
                this.blockCommentsCollector.consume();
                this.inlineCommentsCollector.collectEvents().consume();
            } else {
                throw new ComposerException((String) null, (Mark) null, "found undefined alias " + anchor, event.getStartMark());
            }
        } else {
            String anchor2 = ((NodeEvent) this.parser.peekEvent()).getAnchor();
            increaseNestingDepth();
            if (this.parser.checkEvent(Event.ID.Scalar)) {
                node = composeScalarNode(anchor2, this.blockCommentsCollector.consume());
            } else if (this.parser.checkEvent(Event.ID.SequenceStart)) {
                node = composeSequenceNode(anchor2);
            } else {
                node = composeMappingNode(anchor2);
            }
            decreaseNestingDepth();
        }
        this.recursiveNodes.remove(parent);
        return node;
    }

    /* access modifiers changed from: protected */
    public Node composeScalarNode(String anchor, List<CommentLine> blockComments) {
        boolean resolved;
        Tag nodeTag;
        ScalarEvent ev = (ScalarEvent) this.parser.getEvent();
        String tag = ev.getTag();
        if (tag == null || tag.equals("!")) {
            resolved = true;
            nodeTag = this.resolver.resolve(NodeId.scalar, ev.getValue(), ev.getImplicit().canOmitTagInPlainScalar());
        } else {
            resolved = false;
            nodeTag = new Tag(tag);
        }
        Node node = new ScalarNode(nodeTag, resolved, ev.getValue(), ev.getStartMark(), ev.getEndMark(), ev.getScalarStyle());
        if (anchor != null) {
            node.setAnchor(anchor);
            this.anchors.put(anchor, node);
        }
        node.setBlockComments(blockComments);
        node.setInLineComments(this.inlineCommentsCollector.collectEvents().consume());
        return node;
    }

    /* access modifiers changed from: protected */
    public Node composeSequenceNode(String anchor) {
        boolean resolved;
        Tag nodeTag;
        SequenceStartEvent startEvent = (SequenceStartEvent) this.parser.getEvent();
        String tag = startEvent.getTag();
        if (tag == null || tag.equals("!")) {
            resolved = true;
            nodeTag = this.resolver.resolve(NodeId.sequence, (String) null, startEvent.getImplicit());
        } else {
            resolved = false;
            nodeTag = new Tag(tag);
        }
        ArrayList<Node> children = new ArrayList<>();
        SequenceNode node = new SequenceNode(nodeTag, resolved, (List<Node>) children, startEvent.getStartMark(), (Mark) null, startEvent.getFlowStyle());
        if (startEvent.isFlow()) {
            node.setBlockComments(this.blockCommentsCollector.consume());
        }
        if (anchor != null) {
            node.setAnchor(anchor);
            this.anchors.put(anchor, node);
        }
        while (!this.parser.checkEvent(Event.ID.SequenceEnd)) {
            this.blockCommentsCollector.collectEvents();
            if (this.parser.checkEvent(Event.ID.SequenceEnd)) {
                break;
            }
            children.add(composeNode(node));
        }
        if (startEvent.isFlow()) {
            node.setInLineComments(this.inlineCommentsCollector.collectEvents().consume());
        }
        node.setEndMark(this.parser.getEvent().getEndMark());
        this.inlineCommentsCollector.collectEvents();
        if (!this.inlineCommentsCollector.isEmpty()) {
            node.setInLineComments(this.inlineCommentsCollector.consume());
        }
        return node;
    }

    /* access modifiers changed from: protected */
    public Node composeMappingNode(String anchor) {
        boolean resolved;
        Tag nodeTag;
        MappingStartEvent startEvent = (MappingStartEvent) this.parser.getEvent();
        String tag = startEvent.getTag();
        if (tag == null || tag.equals("!")) {
            resolved = true;
            nodeTag = this.resolver.resolve(NodeId.mapping, (String) null, startEvent.getImplicit());
        } else {
            resolved = false;
            nodeTag = new Tag(tag);
        }
        List<NodeTuple> children = new ArrayList<>();
        MappingNode node = new MappingNode(nodeTag, resolved, children, startEvent.getStartMark(), (Mark) null, startEvent.getFlowStyle());
        if (startEvent.isFlow()) {
            node.setBlockComments(this.blockCommentsCollector.consume());
        }
        if (anchor != null) {
            node.setAnchor(anchor);
            this.anchors.put(anchor, node);
        }
        while (!this.parser.checkEvent(Event.ID.MappingEnd)) {
            this.blockCommentsCollector.collectEvents();
            if (this.parser.checkEvent(Event.ID.MappingEnd)) {
                break;
            }
            composeMappingChildren(children, node);
        }
        if (startEvent.isFlow()) {
            node.setInLineComments(this.inlineCommentsCollector.collectEvents().consume());
        }
        node.setEndMark(this.parser.getEvent().getEndMark());
        this.inlineCommentsCollector.collectEvents();
        if (!this.inlineCommentsCollector.isEmpty()) {
            node.setInLineComments(this.inlineCommentsCollector.consume());
        }
        return node;
    }

    /* access modifiers changed from: protected */
    public void composeMappingChildren(List<NodeTuple> children, MappingNode node) {
        Node itemKey = composeKeyNode(node);
        if (itemKey.getTag().equals(Tag.MERGE)) {
            node.setMerged(true);
        }
        children.add(new NodeTuple(itemKey, composeValueNode(node)));
    }

    /* access modifiers changed from: protected */
    public Node composeKeyNode(MappingNode node) {
        return composeNode(node);
    }

    /* access modifiers changed from: protected */
    public Node composeValueNode(MappingNode node) {
        return composeNode(node);
    }

    private void increaseNestingDepth() {
        if (this.nestingDepth <= this.nestingDepthLimit) {
            this.nestingDepth++;
            return;
        }
        throw new YAMLException("Nesting Depth exceeded max " + this.nestingDepthLimit);
    }

    private void decreaseNestingDepth() {
        if (this.nestingDepth > 0) {
            this.nestingDepth--;
            return;
        }
        throw new YAMLException("Nesting Depth cannot be negative");
    }
}
