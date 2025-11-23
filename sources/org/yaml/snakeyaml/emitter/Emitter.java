package org.yaml.snakeyaml.emitter;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import kotlin.text.Typography;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.comments.CommentEventsCollector;
import org.yaml.snakeyaml.comments.CommentLine;
import org.yaml.snakeyaml.comments.CommentType;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.events.AliasEvent;
import org.yaml.snakeyaml.events.CollectionEndEvent;
import org.yaml.snakeyaml.events.CollectionStartEvent;
import org.yaml.snakeyaml.events.CommentEvent;
import org.yaml.snakeyaml.events.DocumentEndEvent;
import org.yaml.snakeyaml.events.DocumentStartEvent;
import org.yaml.snakeyaml.events.Event;
import org.yaml.snakeyaml.events.MappingEndEvent;
import org.yaml.snakeyaml.events.MappingStartEvent;
import org.yaml.snakeyaml.events.NodeEvent;
import org.yaml.snakeyaml.events.ScalarEvent;
import org.yaml.snakeyaml.events.SequenceEndEvent;
import org.yaml.snakeyaml.events.SequenceStartEvent;
import org.yaml.snakeyaml.events.StreamEndEvent;
import org.yaml.snakeyaml.events.StreamStartEvent;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.reader.StreamReader;
import org.yaml.snakeyaml.scanner.Constant;
import org.yaml.snakeyaml.util.ArrayStack;

public final class Emitter implements Emitable {
    /* access modifiers changed from: private */
    public static final Map<String, String> DEFAULT_TAG_PREFIXES = new LinkedHashMap();
    private static final Map<Character, String> ESCAPE_REPLACEMENTS = new HashMap();
    private static final Pattern HANDLE_FORMAT = Pattern.compile("^![-_\\w]*!$");
    private static final Set<Character> INVALID_ANCHOR = new HashSet();
    private static final Pattern LEADING_ZERO_PATTERN = Pattern.compile("0[0-9_]+");
    public static final int MAX_INDENT = 10;
    public static final int MIN_INDENT = 1;
    private static final char[] SPACE = {' '};
    private static final Pattern SPACES_PATTERN = Pattern.compile("\\s");
    private final boolean allowUnicode;
    /* access modifiers changed from: private */
    public ScalarAnalysis analysis;
    private int bestIndent;
    private final char[] bestLineBreak;
    /* access modifiers changed from: private */
    public int bestWidth;
    /* access modifiers changed from: private */
    public final CommentEventsCollector blockCommentsCollector;
    /* access modifiers changed from: private */
    public final Boolean canonical;
    /* access modifiers changed from: private */
    public int column = 0;
    private final boolean emitComments;
    /* access modifiers changed from: private */
    public Event event = null;
    private final Queue<Event> events = new ArrayDeque(100);
    private int flowLevel = 0;
    /* access modifiers changed from: private */
    public Integer indent = null;
    /* access modifiers changed from: private */
    public final boolean indentWithIndicator;
    private boolean indention = true;
    /* access modifiers changed from: private */
    public final ArrayStack<Integer> indents = new ArrayStack<>(10);
    /* access modifiers changed from: private */
    public final int indicatorIndent;
    /* access modifiers changed from: private */
    public final CommentEventsCollector inlineCommentsCollector;
    private boolean mappingContext = false;
    private final int maxSimpleKeyLength;
    /* access modifiers changed from: private */
    public boolean openEnded = false;
    private String preparedAnchor;
    private String preparedTag;
    /* access modifiers changed from: private */
    public final Boolean prettyFlow;
    private boolean rootContext;
    private boolean simpleKeyContext = false;
    /* access modifiers changed from: private */
    public final boolean splitLines;
    /* access modifiers changed from: private */
    public EmitterState state = new ExpectStreamStart();
    /* access modifiers changed from: private */
    public final ArrayStack<EmitterState> states = new ArrayStack<>(100);
    private final Writer stream;
    private DumperOptions.ScalarStyle style;
    /* access modifiers changed from: private */
    public Map<String, String> tagPrefixes;
    private boolean whitespace = true;

    static /* synthetic */ int access$2210(Emitter x0) {
        int i = x0.flowLevel;
        x0.flowLevel = i - 1;
        return i;
    }

    static {
        INVALID_ANCHOR.add('[');
        INVALID_ANCHOR.add(']');
        INVALID_ANCHOR.add('{');
        INVALID_ANCHOR.add('}');
        INVALID_ANCHOR.add(',');
        INVALID_ANCHOR.add('*');
        INVALID_ANCHOR.add(Character.valueOf(Typography.amp));
        ESCAPE_REPLACEMENTS.put(0, "0");
        ESCAPE_REPLACEMENTS.put(7, "a");
        ESCAPE_REPLACEMENTS.put(8, "b");
        ESCAPE_REPLACEMENTS.put(9, "t");
        ESCAPE_REPLACEMENTS.put(10, "n");
        ESCAPE_REPLACEMENTS.put(11, "v");
        ESCAPE_REPLACEMENTS.put(12, "f");
        ESCAPE_REPLACEMENTS.put(13, "r");
        ESCAPE_REPLACEMENTS.put(27, "e");
        ESCAPE_REPLACEMENTS.put(Character.valueOf(Typography.quote), "\"");
        ESCAPE_REPLACEMENTS.put('\\', "\\");
        ESCAPE_REPLACEMENTS.put(133, "N");
        ESCAPE_REPLACEMENTS.put(Character.valueOf(Typography.nbsp), "_");
        ESCAPE_REPLACEMENTS.put(8232, "L");
        ESCAPE_REPLACEMENTS.put(8233, "P");
        DEFAULT_TAG_PREFIXES.put("!", "!");
        DEFAULT_TAG_PREFIXES.put(Tag.PREFIX, "!!");
    }

    public Emitter(Writer stream2, DumperOptions opts) {
        this.stream = stream2;
        this.canonical = Boolean.valueOf(opts.isCanonical());
        this.prettyFlow = Boolean.valueOf(opts.isPrettyFlow());
        this.allowUnicode = opts.isAllowUnicode();
        this.bestIndent = 2;
        if (opts.getIndent() > 1 && opts.getIndent() < 10) {
            this.bestIndent = opts.getIndent();
        }
        this.indicatorIndent = opts.getIndicatorIndent();
        this.indentWithIndicator = opts.getIndentWithIndicator();
        this.bestWidth = 80;
        if (opts.getWidth() > this.bestIndent * 2) {
            this.bestWidth = opts.getWidth();
        }
        this.bestLineBreak = opts.getLineBreak().getString().toCharArray();
        this.splitLines = opts.getSplitLines();
        this.maxSimpleKeyLength = opts.getMaxSimpleKeyLength();
        this.emitComments = opts.isProcessComments();
        this.tagPrefixes = new LinkedHashMap();
        this.preparedAnchor = null;
        this.preparedTag = null;
        this.analysis = null;
        this.style = null;
        this.blockCommentsCollector = new CommentEventsCollector(this.events, CommentType.BLANK_LINE, CommentType.BLOCK);
        this.inlineCommentsCollector = new CommentEventsCollector(this.events, CommentType.IN_LINE);
    }

    public void emit(Event event2) throws IOException {
        this.events.add(event2);
        while (!needMoreEvents()) {
            this.event = this.events.poll();
            this.state.expect();
            this.event = null;
        }
    }

    private boolean needMoreEvents() {
        if (this.events.isEmpty()) {
            return true;
        }
        Iterator it = this.events.iterator();
        Object next = it.next();
        while (true) {
            Event event2 = (Event) next;
            if (event2 instanceof CommentEvent) {
                if (!it.hasNext()) {
                    return true;
                }
                next = it.next();
            } else if (event2 instanceof DocumentStartEvent) {
                return needEvents(it, 1);
            } else {
                if (event2 instanceof SequenceStartEvent) {
                    return needEvents(it, 2);
                }
                if (event2 instanceof MappingStartEvent) {
                    return needEvents(it, 3);
                }
                if (event2 instanceof StreamStartEvent) {
                    return needEvents(it, 2);
                }
                if (!(event2 instanceof StreamEndEvent) && this.emitComments) {
                    return needEvents(it, 1);
                }
                return false;
            }
        }
    }

    private boolean needEvents(Iterator<Event> iter, int count) {
        int level = 0;
        int actualCount = 0;
        while (iter.hasNext()) {
            Event event2 = iter.next();
            if (!(event2 instanceof CommentEvent)) {
                actualCount++;
                if ((event2 instanceof DocumentStartEvent) || (event2 instanceof CollectionStartEvent)) {
                    level++;
                } else if ((event2 instanceof DocumentEndEvent) || (event2 instanceof CollectionEndEvent)) {
                    level--;
                } else if (event2 instanceof StreamEndEvent) {
                    level = -1;
                }
                if (level < 0) {
                    return false;
                }
            }
        }
        if (actualCount < count) {
            return true;
        }
        return false;
    }

    /* access modifiers changed from: private */
    public void increaseIndent(boolean flow, boolean indentless) {
        this.indents.push(this.indent);
        if (this.indent == null) {
            if (flow) {
                this.indent = Integer.valueOf(this.bestIndent);
            } else {
                this.indent = 0;
            }
        } else if (!indentless) {
            this.indent = Integer.valueOf(this.indent.intValue() + this.bestIndent);
        }
    }

    private class ExpectStreamStart implements EmitterState {
        private ExpectStreamStart() {
        }

        public void expect() throws IOException {
            if (Emitter.this.event instanceof StreamStartEvent) {
                Emitter.this.writeStreamStart();
                EmitterState unused = Emitter.this.state = new ExpectFirstDocumentStart();
                return;
            }
            throw new EmitterException("expected StreamStartEvent, but got " + Emitter.this.event);
        }
    }

    private class ExpectNothing implements EmitterState {
        private ExpectNothing() {
        }

        public void expect() throws IOException {
            throw new EmitterException("expecting nothing, but got " + Emitter.this.event);
        }
    }

    private class ExpectFirstDocumentStart implements EmitterState {
        private ExpectFirstDocumentStart() {
        }

        public void expect() throws IOException {
            new ExpectDocumentStart(true).expect();
        }
    }

    private class ExpectDocumentStart implements EmitterState {
        private final boolean first;

        public ExpectDocumentStart(boolean first2) {
            this.first = first2;
        }

        public void expect() throws IOException {
            if (Emitter.this.event instanceof DocumentStartEvent) {
                DocumentStartEvent ev = (DocumentStartEvent) Emitter.this.event;
                if (!(ev.getVersion() == null && ev.getTags() == null) && Emitter.this.openEnded) {
                    Emitter.this.writeIndicator("...", true, false, false);
                    Emitter.this.writeIndent();
                }
                if (ev.getVersion() != null) {
                    Emitter.this.writeVersionDirective(Emitter.this.prepareVersion(ev.getVersion()));
                }
                Map unused = Emitter.this.tagPrefixes = new LinkedHashMap(Emitter.DEFAULT_TAG_PREFIXES);
                if (ev.getTags() != null) {
                    for (String handle : new TreeSet<>(ev.getTags().keySet())) {
                        String prefix = ev.getTags().get(handle);
                        Emitter.this.tagPrefixes.put(prefix, handle);
                        Emitter.this.writeTagDirective(Emitter.this.prepareTagHandle(handle), Emitter.this.prepareTagPrefix(prefix));
                    }
                }
                if (!(this.first && !ev.getExplicit() && !Emitter.this.canonical.booleanValue() && ev.getVersion() == null && (ev.getTags() == null || ev.getTags().isEmpty()) && !Emitter.this.checkEmptyDocument())) {
                    Emitter.this.writeIndent();
                    Emitter.this.writeIndicator("---", true, false, false);
                    if (Emitter.this.canonical.booleanValue()) {
                        Emitter.this.writeIndent();
                    }
                }
                EmitterState unused2 = Emitter.this.state = new ExpectDocumentRoot();
            } else if (Emitter.this.event instanceof StreamEndEvent) {
                Emitter.this.writeStreamEnd();
                EmitterState unused3 = Emitter.this.state = new ExpectNothing();
            } else if (Emitter.this.event instanceof CommentEvent) {
                Emitter.this.blockCommentsCollector.collectEvents(Emitter.this.event);
                Emitter.this.writeBlockComment();
            } else {
                throw new EmitterException("expected DocumentStartEvent, but got " + Emitter.this.event);
            }
        }
    }

    private class ExpectDocumentEnd implements EmitterState {
        private ExpectDocumentEnd() {
        }

        public void expect() throws IOException {
            Event unused = Emitter.this.event = Emitter.this.blockCommentsCollector.collectEventsAndPoll(Emitter.this.event);
            Emitter.this.writeBlockComment();
            if (Emitter.this.event instanceof DocumentEndEvent) {
                Emitter.this.writeIndent();
                if (((DocumentEndEvent) Emitter.this.event).getExplicit()) {
                    Emitter.this.writeIndicator("...", true, false, false);
                    Emitter.this.writeIndent();
                }
                Emitter.this.flushStream();
                EmitterState unused2 = Emitter.this.state = new ExpectDocumentStart(false);
                return;
            }
            throw new EmitterException("expected DocumentEndEvent, but got " + Emitter.this.event);
        }
    }

    private class ExpectDocumentRoot implements EmitterState {
        private ExpectDocumentRoot() {
        }

        public void expect() throws IOException {
            Event unused = Emitter.this.event = Emitter.this.blockCommentsCollector.collectEventsAndPoll(Emitter.this.event);
            if (!Emitter.this.blockCommentsCollector.isEmpty()) {
                Emitter.this.writeBlockComment();
                if (Emitter.this.event instanceof DocumentEndEvent) {
                    new ExpectDocumentEnd().expect();
                    return;
                }
            }
            Emitter.this.states.push(new ExpectDocumentEnd());
            Emitter.this.expectNode(true, false, false);
        }
    }

    /* access modifiers changed from: private */
    public void expectNode(boolean root, boolean mapping, boolean simpleKey) throws IOException {
        this.rootContext = root;
        this.mappingContext = mapping;
        this.simpleKeyContext = simpleKey;
        if (this.event instanceof AliasEvent) {
            expectAlias();
        } else if ((this.event instanceof ScalarEvent) || (this.event instanceof CollectionStartEvent)) {
            processAnchor("&");
            processTag();
            if (this.event instanceof ScalarEvent) {
                expectScalar();
            } else if (this.event instanceof SequenceStartEvent) {
                if (this.flowLevel != 0 || this.canonical.booleanValue() || ((SequenceStartEvent) this.event).isFlow() || checkEmptySequence()) {
                    expectFlowSequence();
                } else {
                    expectBlockSequence();
                }
            } else if (this.flowLevel != 0 || this.canonical.booleanValue() || ((MappingStartEvent) this.event).isFlow() || checkEmptyMapping()) {
                expectFlowMapping();
            } else {
                expectBlockMapping();
            }
        } else {
            throw new EmitterException("expected NodeEvent, but got " + this.event);
        }
    }

    private void expectAlias() throws IOException {
        if (this.event instanceof AliasEvent) {
            processAnchor("*");
            this.state = this.states.pop();
            return;
        }
        throw new EmitterException("Alias must be provided");
    }

    private void expectScalar() throws IOException {
        increaseIndent(true, false);
        processScalar();
        this.indent = this.indents.pop();
        this.state = this.states.pop();
    }

    private void expectFlowSequence() throws IOException {
        writeIndicator("[", true, true, false);
        this.flowLevel++;
        increaseIndent(true, false);
        if (this.prettyFlow.booleanValue()) {
            writeIndent();
        }
        this.state = new ExpectFirstFlowSequenceItem();
    }

    private class ExpectFirstFlowSequenceItem implements EmitterState {
        private ExpectFirstFlowSequenceItem() {
        }

        public void expect() throws IOException {
            if (Emitter.this.event instanceof SequenceEndEvent) {
                Integer unused = Emitter.this.indent = (Integer) Emitter.this.indents.pop();
                Emitter.access$2210(Emitter.this);
                Emitter.this.writeIndicator("]", false, false, false);
                Emitter.this.inlineCommentsCollector.collectEvents();
                boolean unused2 = Emitter.this.writeInlineComments();
                EmitterState unused3 = Emitter.this.state = (EmitterState) Emitter.this.states.pop();
            } else if (Emitter.this.event instanceof CommentEvent) {
                Emitter.this.blockCommentsCollector.collectEvents(Emitter.this.event);
                Emitter.this.writeBlockComment();
            } else {
                if (Emitter.this.canonical.booleanValue() || ((Emitter.this.column > Emitter.this.bestWidth && Emitter.this.splitLines) || Emitter.this.prettyFlow.booleanValue())) {
                    Emitter.this.writeIndent();
                }
                Emitter.this.states.push(new ExpectFlowSequenceItem());
                Emitter.this.expectNode(false, false, false);
                Event unused4 = Emitter.this.event = Emitter.this.inlineCommentsCollector.collectEvents(Emitter.this.event);
                boolean unused5 = Emitter.this.writeInlineComments();
            }
        }
    }

    private class ExpectFlowSequenceItem implements EmitterState {
        private ExpectFlowSequenceItem() {
        }

        public void expect() throws IOException {
            if (Emitter.this.event instanceof SequenceEndEvent) {
                Integer unused = Emitter.this.indent = (Integer) Emitter.this.indents.pop();
                Emitter.access$2210(Emitter.this);
                if (Emitter.this.canonical.booleanValue()) {
                    Emitter.this.writeIndicator(",", false, false, false);
                    Emitter.this.writeIndent();
                } else if (Emitter.this.prettyFlow.booleanValue()) {
                    Emitter.this.writeIndent();
                }
                Emitter.this.writeIndicator("]", false, false, false);
                Emitter.this.inlineCommentsCollector.collectEvents();
                boolean unused2 = Emitter.this.writeInlineComments();
                if (Emitter.this.prettyFlow.booleanValue()) {
                    Emitter.this.writeIndent();
                }
                EmitterState unused3 = Emitter.this.state = (EmitterState) Emitter.this.states.pop();
            } else if (Emitter.this.event instanceof CommentEvent) {
                Event unused4 = Emitter.this.event = Emitter.this.blockCommentsCollector.collectEvents(Emitter.this.event);
            } else {
                Emitter.this.writeIndicator(",", false, false, false);
                Emitter.this.writeBlockComment();
                if (Emitter.this.canonical.booleanValue() || ((Emitter.this.column > Emitter.this.bestWidth && Emitter.this.splitLines) || Emitter.this.prettyFlow.booleanValue())) {
                    Emitter.this.writeIndent();
                }
                Emitter.this.states.push(new ExpectFlowSequenceItem());
                Emitter.this.expectNode(false, false, false);
                Event unused5 = Emitter.this.event = Emitter.this.inlineCommentsCollector.collectEvents(Emitter.this.event);
                boolean unused6 = Emitter.this.writeInlineComments();
            }
        }
    }

    private void expectFlowMapping() throws IOException {
        writeIndicator("{", true, true, false);
        this.flowLevel++;
        increaseIndent(true, false);
        if (this.prettyFlow.booleanValue()) {
            writeIndent();
        }
        this.state = new ExpectFirstFlowMappingKey();
    }

    private class ExpectFirstFlowMappingKey implements EmitterState {
        private ExpectFirstFlowMappingKey() {
        }

        public void expect() throws IOException {
            Event unused = Emitter.this.event = Emitter.this.blockCommentsCollector.collectEventsAndPoll(Emitter.this.event);
            Emitter.this.writeBlockComment();
            if (Emitter.this.event instanceof MappingEndEvent) {
                Integer unused2 = Emitter.this.indent = (Integer) Emitter.this.indents.pop();
                Emitter.access$2210(Emitter.this);
                Emitter.this.writeIndicator("}", false, false, false);
                Emitter.this.inlineCommentsCollector.collectEvents();
                boolean unused3 = Emitter.this.writeInlineComments();
                EmitterState unused4 = Emitter.this.state = (EmitterState) Emitter.this.states.pop();
                return;
            }
            if (Emitter.this.canonical.booleanValue() || ((Emitter.this.column > Emitter.this.bestWidth && Emitter.this.splitLines) || Emitter.this.prettyFlow.booleanValue())) {
                Emitter.this.writeIndent();
            }
            if (Emitter.this.canonical.booleanValue() || !Emitter.this.checkSimpleKey()) {
                Emitter.this.writeIndicator("?", true, false, false);
                Emitter.this.states.push(new ExpectFlowMappingValue());
                Emitter.this.expectNode(false, true, false);
                return;
            }
            Emitter.this.states.push(new ExpectFlowMappingSimpleValue());
            Emitter.this.expectNode(false, true, true);
        }
    }

    private class ExpectFlowMappingKey implements EmitterState {
        private ExpectFlowMappingKey() {
        }

        public void expect() throws IOException {
            if (Emitter.this.event instanceof MappingEndEvent) {
                Integer unused = Emitter.this.indent = (Integer) Emitter.this.indents.pop();
                Emitter.access$2210(Emitter.this);
                if (Emitter.this.canonical.booleanValue()) {
                    Emitter.this.writeIndicator(",", false, false, false);
                    Emitter.this.writeIndent();
                }
                if (Emitter.this.prettyFlow.booleanValue()) {
                    Emitter.this.writeIndent();
                }
                Emitter.this.writeIndicator("}", false, false, false);
                Emitter.this.inlineCommentsCollector.collectEvents();
                boolean unused2 = Emitter.this.writeInlineComments();
                EmitterState unused3 = Emitter.this.state = (EmitterState) Emitter.this.states.pop();
                return;
            }
            Emitter.this.writeIndicator(",", false, false, false);
            Event unused4 = Emitter.this.event = Emitter.this.blockCommentsCollector.collectEventsAndPoll(Emitter.this.event);
            Emitter.this.writeBlockComment();
            if (Emitter.this.canonical.booleanValue() || ((Emitter.this.column > Emitter.this.bestWidth && Emitter.this.splitLines) || Emitter.this.prettyFlow.booleanValue())) {
                Emitter.this.writeIndent();
            }
            if (Emitter.this.canonical.booleanValue() || !Emitter.this.checkSimpleKey()) {
                Emitter.this.writeIndicator("?", true, false, false);
                Emitter.this.states.push(new ExpectFlowMappingValue());
                Emitter.this.expectNode(false, true, false);
                return;
            }
            Emitter.this.states.push(new ExpectFlowMappingSimpleValue());
            Emitter.this.expectNode(false, true, true);
        }
    }

    private class ExpectFlowMappingSimpleValue implements EmitterState {
        private ExpectFlowMappingSimpleValue() {
        }

        public void expect() throws IOException {
            Emitter.this.writeIndicator(":", false, false, false);
            Event unused = Emitter.this.event = Emitter.this.inlineCommentsCollector.collectEventsAndPoll(Emitter.this.event);
            boolean unused2 = Emitter.this.writeInlineComments();
            Emitter.this.states.push(new ExpectFlowMappingKey());
            Emitter.this.expectNode(false, true, false);
            Emitter.this.inlineCommentsCollector.collectEvents(Emitter.this.event);
            boolean unused3 = Emitter.this.writeInlineComments();
        }
    }

    private class ExpectFlowMappingValue implements EmitterState {
        private ExpectFlowMappingValue() {
        }

        public void expect() throws IOException {
            if (Emitter.this.canonical.booleanValue() || Emitter.this.column > Emitter.this.bestWidth || Emitter.this.prettyFlow.booleanValue()) {
                Emitter.this.writeIndent();
            }
            Emitter.this.writeIndicator(":", true, false, false);
            Event unused = Emitter.this.event = Emitter.this.inlineCommentsCollector.collectEventsAndPoll(Emitter.this.event);
            boolean unused2 = Emitter.this.writeInlineComments();
            Emitter.this.states.push(new ExpectFlowMappingKey());
            Emitter.this.expectNode(false, true, false);
            Emitter.this.inlineCommentsCollector.collectEvents(Emitter.this.event);
            boolean unused3 = Emitter.this.writeInlineComments();
        }
    }

    private void expectBlockSequence() throws IOException {
        increaseIndent(false, this.mappingContext && !this.indention);
        this.state = new ExpectFirstBlockSequenceItem();
    }

    private class ExpectFirstBlockSequenceItem implements EmitterState {
        private ExpectFirstBlockSequenceItem() {
        }

        public void expect() throws IOException {
            new ExpectBlockSequenceItem(true).expect();
        }
    }

    private class ExpectBlockSequenceItem implements EmitterState {
        private final boolean first;

        public ExpectBlockSequenceItem(boolean first2) {
            this.first = first2;
        }

        public void expect() throws IOException {
            if (!this.first && (Emitter.this.event instanceof SequenceEndEvent)) {
                Integer unused = Emitter.this.indent = (Integer) Emitter.this.indents.pop();
                EmitterState unused2 = Emitter.this.state = (EmitterState) Emitter.this.states.pop();
            } else if (Emitter.this.event instanceof CommentEvent) {
                Emitter.this.blockCommentsCollector.collectEvents(Emitter.this.event);
            } else {
                Emitter.this.writeIndent();
                if (!Emitter.this.indentWithIndicator || this.first) {
                    Emitter.this.writeWhitespace(Emitter.this.indicatorIndent);
                }
                Emitter.this.writeIndicator("-", true, false, true);
                if (Emitter.this.indentWithIndicator && this.first) {
                    Integer unused3 = Emitter.this.indent = Integer.valueOf(Emitter.this.indent.intValue() + Emitter.this.indicatorIndent);
                }
                if (!Emitter.this.blockCommentsCollector.isEmpty()) {
                    Emitter.this.increaseIndent(false, false);
                    Emitter.this.writeBlockComment();
                    if (Emitter.this.event instanceof ScalarEvent) {
                        ScalarAnalysis unused4 = Emitter.this.analysis = Emitter.this.analyzeScalar(((ScalarEvent) Emitter.this.event).getValue());
                        if (!Emitter.this.analysis.isEmpty()) {
                            Emitter.this.writeIndent();
                        }
                    }
                    Integer unused5 = Emitter.this.indent = (Integer) Emitter.this.indents.pop();
                }
                Emitter.this.states.push(new ExpectBlockSequenceItem(false));
                Emitter.this.expectNode(false, false, false);
                Emitter.this.inlineCommentsCollector.collectEvents();
                boolean unused6 = Emitter.this.writeInlineComments();
            }
        }
    }

    private void expectBlockMapping() throws IOException {
        increaseIndent(false, false);
        this.state = new ExpectFirstBlockMappingKey();
    }

    private class ExpectFirstBlockMappingKey implements EmitterState {
        private ExpectFirstBlockMappingKey() {
        }

        public void expect() throws IOException {
            new ExpectBlockMappingKey(true).expect();
        }
    }

    private class ExpectBlockMappingKey implements EmitterState {
        private final boolean first;

        public ExpectBlockMappingKey(boolean first2) {
            this.first = first2;
        }

        public void expect() throws IOException {
            Event unused = Emitter.this.event = Emitter.this.blockCommentsCollector.collectEventsAndPoll(Emitter.this.event);
            Emitter.this.writeBlockComment();
            if (this.first || !(Emitter.this.event instanceof MappingEndEvent)) {
                Emitter.this.writeIndent();
                if (Emitter.this.checkSimpleKey()) {
                    Emitter.this.states.push(new ExpectBlockMappingSimpleValue());
                    Emitter.this.expectNode(false, true, true);
                    return;
                }
                Emitter.this.writeIndicator("?", true, false, true);
                Emitter.this.states.push(new ExpectBlockMappingValue());
                Emitter.this.expectNode(false, true, false);
                return;
            }
            Integer unused2 = Emitter.this.indent = (Integer) Emitter.this.indents.pop();
            EmitterState unused3 = Emitter.this.state = (EmitterState) Emitter.this.states.pop();
        }
    }

    /* access modifiers changed from: private */
    public boolean isFoldedOrLiteral(Event event2) {
        if (!event2.is(Event.ID.Scalar)) {
            return false;
        }
        DumperOptions.ScalarStyle style2 = ((ScalarEvent) event2).getScalarStyle();
        if (style2 == DumperOptions.ScalarStyle.FOLDED || style2 == DumperOptions.ScalarStyle.LITERAL) {
            return true;
        }
        return false;
    }

    private class ExpectBlockMappingSimpleValue implements EmitterState {
        private ExpectBlockMappingSimpleValue() {
        }

        public void expect() throws IOException {
            Emitter.this.writeIndicator(":", false, false, false);
            Event unused = Emitter.this.event = Emitter.this.inlineCommentsCollector.collectEventsAndPoll(Emitter.this.event);
            if (!Emitter.this.isFoldedOrLiteral(Emitter.this.event) && Emitter.this.writeInlineComments()) {
                Emitter.this.increaseIndent(true, false);
                Emitter.this.writeIndent();
                Integer unused2 = Emitter.this.indent = (Integer) Emitter.this.indents.pop();
            }
            Event unused3 = Emitter.this.event = Emitter.this.blockCommentsCollector.collectEventsAndPoll(Emitter.this.event);
            if (!Emitter.this.blockCommentsCollector.isEmpty()) {
                Emitter.this.increaseIndent(true, false);
                Emitter.this.writeBlockComment();
                Emitter.this.writeIndent();
                Integer unused4 = Emitter.this.indent = (Integer) Emitter.this.indents.pop();
            }
            Emitter.this.states.push(new ExpectBlockMappingKey(false));
            Emitter.this.expectNode(false, true, false);
            Emitter.this.inlineCommentsCollector.collectEvents();
            boolean unused5 = Emitter.this.writeInlineComments();
        }
    }

    private class ExpectBlockMappingValue implements EmitterState {
        private ExpectBlockMappingValue() {
        }

        public void expect() throws IOException {
            Emitter.this.writeIndent();
            Emitter.this.writeIndicator(":", true, false, true);
            Event unused = Emitter.this.event = Emitter.this.inlineCommentsCollector.collectEventsAndPoll(Emitter.this.event);
            boolean unused2 = Emitter.this.writeInlineComments();
            Event unused3 = Emitter.this.event = Emitter.this.blockCommentsCollector.collectEventsAndPoll(Emitter.this.event);
            Emitter.this.writeBlockComment();
            Emitter.this.states.push(new ExpectBlockMappingKey(false));
            Emitter.this.expectNode(false, true, false);
            Emitter.this.inlineCommentsCollector.collectEvents(Emitter.this.event);
            boolean unused4 = Emitter.this.writeInlineComments();
        }
    }

    private boolean checkEmptySequence() {
        return (this.event instanceof SequenceStartEvent) && !this.events.isEmpty() && (this.events.peek() instanceof SequenceEndEvent);
    }

    private boolean checkEmptyMapping() {
        return (this.event instanceof MappingStartEvent) && !this.events.isEmpty() && (this.events.peek() instanceof MappingEndEvent);
    }

    /* access modifiers changed from: private */
    public boolean checkEmptyDocument() {
        if (!(this.event instanceof DocumentStartEvent) || this.events.isEmpty()) {
            return false;
        }
        Event event2 = this.events.peek();
        if (!(event2 instanceof ScalarEvent)) {
            return false;
        }
        ScalarEvent e = (ScalarEvent) event2;
        if (e.getAnchor() == null && e.getTag() == null && e.getImplicit() != null && e.getValue().length() == 0) {
            return true;
        }
        return false;
    }

    /* access modifiers changed from: private */
    public boolean checkSimpleKey() {
        int length = 0;
        if ((this.event instanceof NodeEvent) && ((NodeEvent) this.event).getAnchor() != null) {
            if (this.preparedAnchor == null) {
                this.preparedAnchor = prepareAnchor(((NodeEvent) this.event).getAnchor());
            }
            length = 0 + this.preparedAnchor.length();
        }
        String tag = null;
        if (this.event instanceof ScalarEvent) {
            tag = ((ScalarEvent) this.event).getTag();
        } else if (this.event instanceof CollectionStartEvent) {
            tag = ((CollectionStartEvent) this.event).getTag();
        }
        if (tag != null) {
            if (this.preparedTag == null) {
                this.preparedTag = prepareTag(tag);
            }
            length += this.preparedTag.length();
        }
        if (this.event instanceof ScalarEvent) {
            if (this.analysis == null) {
                this.analysis = analyzeScalar(((ScalarEvent) this.event).getValue());
            }
            length += this.analysis.getScalar().length();
        }
        return length < this.maxSimpleKeyLength && ((this.event instanceof AliasEvent) || (((this.event instanceof ScalarEvent) && !this.analysis.isEmpty() && !this.analysis.isMultiline()) || checkEmptySequence() || checkEmptyMapping()));
    }

    private void processAnchor(String indicator) throws IOException {
        NodeEvent ev = (NodeEvent) this.event;
        if (ev.getAnchor() == null) {
            this.preparedAnchor = null;
            return;
        }
        if (this.preparedAnchor == null) {
            this.preparedAnchor = prepareAnchor(ev.getAnchor());
        }
        writeIndicator(indicator + this.preparedAnchor, true, false, false);
        this.preparedAnchor = null;
    }

    private void processTag() throws IOException {
        String tag;
        if (this.event instanceof ScalarEvent) {
            ScalarEvent ev = (ScalarEvent) this.event;
            tag = ev.getTag();
            if (this.style == null) {
                this.style = chooseScalarStyle();
            }
            if ((!this.canonical.booleanValue() || tag == null) && ((this.style == null && ev.getImplicit().canOmitTagInPlainScalar()) || (this.style != null && ev.getImplicit().canOmitTagInNonPlainScalar()))) {
                this.preparedTag = null;
                return;
            } else if (ev.getImplicit().canOmitTagInPlainScalar() && tag == null) {
                tag = "!";
                this.preparedTag = null;
            }
        } else {
            CollectionStartEvent ev2 = (CollectionStartEvent) this.event;
            tag = ev2.getTag();
            if ((!this.canonical.booleanValue() || tag == null) && ev2.getImplicit()) {
                this.preparedTag = null;
                return;
            }
        }
        if (tag != null) {
            if (this.preparedTag == null) {
                this.preparedTag = prepareTag(tag);
            }
            writeIndicator(this.preparedTag, true, false, false);
            this.preparedTag = null;
            return;
        }
        throw new EmitterException("tag is not specified");
    }

    private DumperOptions.ScalarStyle chooseScalarStyle() {
        ScalarEvent ev = (ScalarEvent) this.event;
        if (this.analysis == null) {
            this.analysis = analyzeScalar(ev.getValue());
        }
        if ((!ev.isPlain() && ev.getScalarStyle() == DumperOptions.ScalarStyle.DOUBLE_QUOTED) || this.canonical.booleanValue()) {
            return DumperOptions.ScalarStyle.DOUBLE_QUOTED;
        }
        if (ev.isPlain() && ev.getImplicit().canOmitTagInPlainScalar() && (!this.simpleKeyContext || (!this.analysis.isEmpty() && !this.analysis.isMultiline()))) {
            if (this.flowLevel != 0 && this.analysis.isAllowFlowPlain()) {
                return null;
            }
            if (this.flowLevel == 0 && this.analysis.isAllowBlockPlain()) {
                return null;
            }
        }
        if (!ev.isPlain() && ((ev.getScalarStyle() == DumperOptions.ScalarStyle.LITERAL || ev.getScalarStyle() == DumperOptions.ScalarStyle.FOLDED) && this.flowLevel == 0 && !this.simpleKeyContext && this.analysis.isAllowBlock())) {
            return ev.getScalarStyle();
        }
        if ((ev.isPlain() || ev.getScalarStyle() == DumperOptions.ScalarStyle.SINGLE_QUOTED) && this.analysis.isAllowSingleQuoted() && (!this.simpleKeyContext || !this.analysis.isMultiline())) {
            return DumperOptions.ScalarStyle.SINGLE_QUOTED;
        }
        return DumperOptions.ScalarStyle.DOUBLE_QUOTED;
    }

    private void processScalar() throws IOException {
        ScalarEvent ev = (ScalarEvent) this.event;
        if (this.analysis == null) {
            this.analysis = analyzeScalar(ev.getValue());
        }
        if (this.style == null) {
            this.style = chooseScalarStyle();
        }
        boolean split = !this.simpleKeyContext && this.splitLines;
        if (this.style == null) {
            writePlain(this.analysis.getScalar(), split);
        } else {
            switch (this.style) {
                case DOUBLE_QUOTED:
                    writeDoubleQuoted(this.analysis.getScalar(), split);
                    break;
                case SINGLE_QUOTED:
                    writeSingleQuoted(this.analysis.getScalar(), split);
                    break;
                case FOLDED:
                    writeFolded(this.analysis.getScalar(), split);
                    break;
                case LITERAL:
                    writeLiteral(this.analysis.getScalar());
                    break;
                default:
                    throw new YAMLException("Unexpected style: " + this.style);
            }
        }
        this.analysis = null;
        this.style = null;
    }

    /* access modifiers changed from: private */
    public String prepareVersion(DumperOptions.Version version) {
        if (version.major() == 1) {
            return version.getRepresentation();
        }
        throw new EmitterException("unsupported YAML version: " + version);
    }

    /* access modifiers changed from: private */
    public String prepareTagHandle(String handle) {
        if (handle.length() == 0) {
            throw new EmitterException("tag handle must not be empty");
        } else if (handle.charAt(0) != '!' || handle.charAt(handle.length() - 1) != '!') {
            throw new EmitterException("tag handle must start and end with '!': " + handle);
        } else if ("!".equals(handle) || HANDLE_FORMAT.matcher(handle).matches()) {
            return handle;
        } else {
            throw new EmitterException("invalid character in the tag handle: " + handle);
        }
    }

    /* access modifiers changed from: private */
    public String prepareTagPrefix(String prefix) {
        if (prefix.length() != 0) {
            StringBuilder chunks = new StringBuilder();
            int end = 0;
            if (prefix.charAt(0) == '!') {
                end = 1;
            }
            while (end < prefix.length()) {
                end++;
            }
            if (0 < end) {
                chunks.append(prefix, 0, end);
            }
            return chunks.toString();
        }
        throw new EmitterException("tag prefix must not be empty");
    }

    private String prepareTag(String tag) {
        if (tag.length() == 0) {
            throw new EmitterException("tag must not be empty");
        } else if ("!".equals(tag)) {
            return tag;
        } else {
            String handle = null;
            String suffix = tag;
            for (String prefix : this.tagPrefixes.keySet()) {
                if (tag.startsWith(prefix) && ("!".equals(prefix) || prefix.length() < tag.length())) {
                    handle = prefix;
                }
            }
            if (handle != null) {
                suffix = tag.substring(handle.length());
                handle = this.tagPrefixes.get(handle);
            }
            int end = suffix.length();
            String suffixText = end > 0 ? suffix.substring(0, end) : "";
            if (handle != null) {
                return handle + suffixText;
            }
            return "!<" + suffixText + ">";
        }
    }

    static String prepareAnchor(String anchor) {
        if (anchor.length() != 0) {
            for (Character invalid : INVALID_ANCHOR) {
                if (anchor.indexOf(invalid.charValue()) > -1) {
                    throw new EmitterException("Invalid character '" + invalid + "' in the anchor: " + anchor);
                }
            }
            if (!SPACES_PATTERN.matcher(anchor).find()) {
                return anchor;
            }
            throw new EmitterException("Anchor may not contain spaces: " + anchor);
        }
        throw new EmitterException("anchor must not be empty");
    }

    /* access modifiers changed from: private */
    /* JADX WARNING: Removed duplicated region for block: B:119:0x01a5  */
    /* JADX WARNING: Removed duplicated region for block: B:121:0x01a8  */
    /* JADX WARNING: Removed duplicated region for block: B:126:0x01bc  */
    /* JADX WARNING: Removed duplicated region for block: B:128:0x01bf  */
    /* JADX WARNING: Removed duplicated region for block: B:130:0x01c2  */
    /* JADX WARNING: Removed duplicated region for block: B:19:0x007b  */
    /* Code decompiled incorrectly, please refer to instructions dump. */
    public org.yaml.snakeyaml.emitter.ScalarAnalysis analyzeScalar(java.lang.String r26) {
        /*
            r25 = this;
            int r0 = r26.length()
            if (r0 != 0) goto L_0x0014
            org.yaml.snakeyaml.emitter.ScalarAnalysis r0 = new org.yaml.snakeyaml.emitter.ScalarAnalysis
            r6 = 1
            r7 = 0
            r2 = 1
            r3 = 0
            r4 = 0
            r5 = 1
            r1 = r26
            r0.<init>(r1, r2, r3, r4, r5, r6, r7)
            return r0
        L_0x0014:
            r1 = r26
            r0 = 0
            r2 = 0
            r3 = 0
            r4 = 0
            java.util.regex.Pattern r5 = LEADING_ZERO_PATTERN
            java.util.regex.Matcher r5 = r5.matcher(r1)
            boolean r8 = r5.matches()
            r5 = 0
            r6 = 0
            r7 = 0
            r9 = 0
            r10 = 0
            r11 = 0
            java.lang.String r12 = "---"
            boolean r12 = r1.startsWith(r12)
            if (r12 != 0) goto L_0x003a
            java.lang.String r12 = "..."
            boolean r12 = r1.startsWith(r12)
            if (r12 == 0) goto L_0x003c
        L_0x003a:
            r0 = 1
            r2 = 1
        L_0x003c:
            r12 = 1
            int r13 = r1.length()
            r15 = 1
            if (r13 == r15) goto L_0x0057
            org.yaml.snakeyaml.scanner.Constant r13 = org.yaml.snakeyaml.scanner.Constant.NULL_BL_T_LINEBR
            r16 = 0
            int r14 = r1.codePointAt(r15)
            boolean r13 = r13.has(r14)
            if (r13 == 0) goto L_0x0054
            goto L_0x0059
        L_0x0054:
            r13 = r16
            goto L_0x005a
        L_0x0057:
            r16 = 0
        L_0x0059:
            r13 = r15
        L_0x005a:
            r14 = 0
            r17 = 0
            r18 = 0
            r19 = r11
            r20 = r12
            r21 = r13
            r22 = r14
            r23 = r17
            r11 = r4
            r12 = r5
            r13 = r6
            r14 = r7
            r17 = r9
            r9 = r0
            r0 = r18
            r18 = r10
            r10 = r2
        L_0x0075:
            int r2 = r1.length()
            if (r0 >= r2) goto L_0x018f
            int r2 = r1.codePointAt(r0)
            r4 = 58
            r5 = -1
            if (r0 != 0) goto L_0x00a3
            java.lang.String r6 = "#,[]{}&*!|>'\"%@`"
            int r6 = r6.indexOf(r2)
            if (r6 == r5) goto L_0x008e
            r10 = 1
            r9 = 1
        L_0x008e:
            r5 = 63
            if (r2 == r5) goto L_0x0094
            if (r2 != r4) goto L_0x0098
        L_0x0094:
            r10 = 1
            if (r21 == 0) goto L_0x0098
            r9 = 1
        L_0x0098:
            r4 = 45
            if (r2 != r4) goto L_0x00bc
            if (r21 == 0) goto L_0x00bc
            r4 = 1
            r5 = 1
            r10 = r4
            r9 = r5
            goto L_0x00bc
        L_0x00a3:
            java.lang.String r6 = ",?[]{}"
            int r6 = r6.indexOf(r2)
            if (r6 == r5) goto L_0x00ac
            r10 = 1
        L_0x00ac:
            if (r2 != r4) goto L_0x00b2
            r10 = 1
            if (r21 == 0) goto L_0x00b2
            r9 = 1
        L_0x00b2:
            r4 = 35
            if (r2 != r4) goto L_0x00bc
            if (r20 == 0) goto L_0x00bc
            r4 = 1
            r5 = 1
            r10 = r4
            r9 = r5
        L_0x00bc:
            org.yaml.snakeyaml.scanner.Constant r4 = org.yaml.snakeyaml.scanner.Constant.LINEBR
            boolean r4 = r4.has(r2)
            if (r4 == 0) goto L_0x00c5
            r3 = 1
        L_0x00c5:
            r5 = 10
            r6 = 32
            if (r2 == r5) goto L_0x0104
            if (r6 > r2) goto L_0x00d5
            r5 = 126(0x7e, float:1.77E-43)
            if (r2 <= r5) goto L_0x00d2
            goto L_0x00d5
        L_0x00d2:
            r5 = r25
            goto L_0x0106
        L_0x00d5:
            r5 = 133(0x85, float:1.86E-43)
            if (r2 == r5) goto L_0x00fb
            r5 = 160(0xa0, float:2.24E-43)
            if (r2 < r5) goto L_0x00e2
            r5 = 55295(0xd7ff, float:7.7485E-41)
            if (r2 <= r5) goto L_0x00fb
        L_0x00e2:
            r5 = 57344(0xe000, float:8.0356E-41)
            if (r2 < r5) goto L_0x00ec
            r5 = 65533(0xfffd, float:9.1831E-41)
            if (r2 <= r5) goto L_0x00fb
        L_0x00ec:
            r5 = 65536(0x10000, float:9.18355E-41)
            if (r2 < r5) goto L_0x00f6
            r5 = 1114111(0x10ffff, float:1.561202E-39)
            if (r2 > r5) goto L_0x00f6
            goto L_0x00fb
        L_0x00f6:
            r5 = 1
            r11 = r5
            r5 = r25
            goto L_0x0106
        L_0x00fb:
            r5 = r25
            boolean r7 = r5.allowUnicode
            if (r7 != 0) goto L_0x0106
            r7 = 1
            r11 = r7
            goto L_0x0106
        L_0x0104:
            r5 = r25
        L_0x0106:
            if (r2 != r6) goto L_0x011e
            if (r0 != 0) goto L_0x010b
            r12 = 1
        L_0x010b:
            int r6 = r1.length()
            int r6 = r6 - r15
            if (r0 != r6) goto L_0x0113
            r14 = 1
        L_0x0113:
            if (r23 == 0) goto L_0x0117
            r18 = 1
        L_0x0117:
            r6 = 1
            r7 = 0
            r22 = r6
            r23 = r7
            goto L_0x013d
        L_0x011e:
            if (r4 == 0) goto L_0x0137
            if (r0 != 0) goto L_0x0123
            r13 = 1
        L_0x0123:
            int r6 = r1.length()
            int r6 = r6 - r15
            if (r0 != r6) goto L_0x012c
            r17 = 1
        L_0x012c:
            if (r22 == 0) goto L_0x0130
            r19 = 1
        L_0x0130:
            r6 = 0
            r7 = 1
            r22 = r6
            r23 = r7
            goto L_0x013d
        L_0x0137:
            r6 = 0
            r7 = 0
            r22 = r6
            r23 = r7
        L_0x013d:
            int r6 = java.lang.Character.charCount(r2)
            int r0 = r0 + r6
            org.yaml.snakeyaml.scanner.Constant r6 = org.yaml.snakeyaml.scanner.Constant.NULL_BL_T
            boolean r6 = r6.has(r2)
            if (r6 != 0) goto L_0x0150
            if (r4 == 0) goto L_0x014d
            goto L_0x0150
        L_0x014d:
            r6 = r16
            goto L_0x0151
        L_0x0150:
            r6 = r15
        L_0x0151:
            r20 = r6
            r6 = 1
            int r7 = r0 + 1
            int r15 = r1.length()
            if (r7 >= r15) goto L_0x0186
            int r7 = r1.codePointAt(r0)
            int r7 = java.lang.Character.charCount(r7)
            int r7 = r7 + r0
            int r15 = r1.length()
            if (r7 >= r15) goto L_0x0183
            org.yaml.snakeyaml.scanner.Constant r15 = org.yaml.snakeyaml.scanner.Constant.NULL_BL_T
            r24 = r0
            int r0 = r1.codePointAt(r7)
            boolean r0 = r15.has(r0)
            if (r0 != 0) goto L_0x017f
            if (r4 == 0) goto L_0x017c
            goto L_0x017f
        L_0x017c:
            r0 = r16
            goto L_0x0180
        L_0x017f:
            r0 = 1
        L_0x0180:
            r21 = r0
            goto L_0x018a
        L_0x0183:
            r24 = r0
            goto L_0x0188
        L_0x0186:
            r24 = r0
        L_0x0188:
            r21 = r6
        L_0x018a:
            r0 = r24
            r15 = 1
            goto L_0x0075
        L_0x018f:
            r5 = r25
            r2 = 1
            r4 = 1
            r6 = 1
            r7 = 1
            if (r12 != 0) goto L_0x019f
            if (r13 != 0) goto L_0x019f
            if (r14 != 0) goto L_0x019f
            if (r17 != 0) goto L_0x019f
            if (r8 == 0) goto L_0x01a3
        L_0x019f:
            r4 = r16
            r2 = r16
        L_0x01a3:
            if (r14 == 0) goto L_0x01a6
            r7 = 0
        L_0x01a6:
            if (r18 == 0) goto L_0x01ae
            r6 = r16
            r4 = r16
            r2 = r16
        L_0x01ae:
            if (r19 != 0) goto L_0x01b2
            if (r11 == 0) goto L_0x01ba
        L_0x01b2:
            r7 = r16
            r6 = r16
            r4 = r16
            r2 = r16
        L_0x01ba:
            if (r3 == 0) goto L_0x01bd
            r2 = 0
        L_0x01bd:
            if (r10 == 0) goto L_0x01c0
            r2 = 0
        L_0x01c0:
            if (r9 == 0) goto L_0x01c3
            r4 = 0
        L_0x01c3:
            r24 = r0
            org.yaml.snakeyaml.emitter.ScalarAnalysis r0 = new org.yaml.snakeyaml.emitter.ScalarAnalysis
            r5 = r4
            r4 = r2
            r2 = 0
            r0.<init>(r1, r2, r3, r4, r5, r6, r7)
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: org.yaml.snakeyaml.emitter.Emitter.analyzeScalar(java.lang.String):org.yaml.snakeyaml.emitter.ScalarAnalysis");
    }

    /* access modifiers changed from: package-private */
    public void flushStream() throws IOException {
        this.stream.flush();
    }

    /* access modifiers changed from: package-private */
    public void writeStreamStart() {
    }

    /* access modifiers changed from: package-private */
    public void writeStreamEnd() throws IOException {
        flushStream();
    }

    /* access modifiers changed from: package-private */
    public void writeIndicator(String indicator, boolean needWhitespace, boolean whitespace2, boolean indentation) throws IOException {
        boolean z = true;
        if (!this.whitespace && needWhitespace) {
            this.column++;
            this.stream.write(SPACE);
        }
        this.whitespace = whitespace2;
        if (!this.indention || !indentation) {
            z = false;
        }
        this.indention = z;
        this.column += indicator.length();
        this.openEnded = false;
        this.stream.write(indicator);
    }

    /* access modifiers changed from: package-private */
    public void writeIndent() throws IOException {
        int indent2;
        if (this.indent != null) {
            indent2 = this.indent.intValue();
        } else {
            indent2 = 0;
        }
        if (!this.indention || this.column > indent2 || (this.column == indent2 && !this.whitespace)) {
            writeLineBreak((String) null);
        }
        writeWhitespace(indent2 - this.column);
    }

    /* access modifiers changed from: private */
    public void writeWhitespace(int length) throws IOException {
        if (length > 0) {
            this.whitespace = true;
            char[] data = new char[length];
            for (int i = 0; i < data.length; i++) {
                data[i] = ' ';
            }
            this.column += length;
            this.stream.write(data);
        }
    }

    private void writeLineBreak(String data) throws IOException {
        this.whitespace = true;
        this.indention = true;
        this.column = 0;
        if (data == null) {
            this.stream.write(this.bestLineBreak);
        } else {
            this.stream.write(data);
        }
    }

    /* access modifiers changed from: package-private */
    public void writeVersionDirective(String versionText) throws IOException {
        this.stream.write("%YAML ");
        this.stream.write(versionText);
        writeLineBreak((String) null);
    }

    /* access modifiers changed from: package-private */
    public void writeTagDirective(String handleText, String prefixText) throws IOException {
        this.stream.write("%TAG ");
        this.stream.write(handleText);
        this.stream.write(SPACE);
        this.stream.write(prefixText);
        writeLineBreak((String) null);
    }

    private void writeSingleQuoted(String text, boolean split) throws IOException {
        String str = text;
        int i = 0;
        writeIndicator("'", true, false, false);
        boolean spaces = false;
        boolean breaks = false;
        int start = 0;
        int end = 0;
        while (end <= str.length()) {
            char ch = 0;
            if (end < str.length()) {
                ch = str.charAt(end);
            }
            if (spaces) {
                if (ch == 0 || ch != ' ') {
                    if (start + 1 != end || this.column <= this.bestWidth || !split || start == 0 || end == str.length()) {
                        int len = end - start;
                        this.column += len;
                        this.stream.write(str, start, len);
                    } else {
                        writeIndent();
                    }
                    start = end;
                }
            } else if (breaks) {
                if (ch == 0 || Constant.LINEBR.hasNo(ch)) {
                    String str2 = null;
                    if (str.charAt(start) == 10) {
                        writeLineBreak((String) null);
                    }
                    char[] charArray = str.substring(start, end).toCharArray();
                    int length = charArray.length;
                    int i2 = i;
                    while (i2 < length) {
                        char br = charArray[i2];
                        if (br == 10) {
                            writeLineBreak(str2);
                        } else {
                            writeLineBreak(String.valueOf(br));
                        }
                        i2++;
                        str2 = null;
                    }
                    writeIndent();
                    start = end;
                }
            } else if (Constant.LINEBR.has(ch, "\u0000 '") && start < end) {
                int len2 = end - start;
                this.column += len2;
                this.stream.write(str, start, len2);
                start = end;
            }
            if (ch == '\'') {
                this.column += 2;
                this.stream.write("''");
                start = end + 1;
            }
            if (ch != 0) {
                spaces = ch == ' ';
                breaks = Constant.LINEBR.has(ch);
            }
            end++;
            i = 0;
        }
        writeIndicator("'", false, false, false);
    }

    private void writeDoubleQuoted(String text, boolean split) throws IOException {
        String data;
        String data2;
        int codePoint;
        writeIndicator("\"", true, false, false);
        int start = 0;
        int end = 0;
        while (end <= text.length()) {
            Character ch = null;
            if (end < text.length()) {
                ch = Character.valueOf(text.charAt(end));
            }
            if (ch == null || "\"\\  ﻿".indexOf(ch.charValue()) != -1 || ' ' > ch.charValue() || ch.charValue() > '~') {
                if (start < end) {
                    int len = end - start;
                    this.column += len;
                    this.stream.write(text, start, len);
                    start = end;
                }
                if (ch != null) {
                    if (ESCAPE_REPLACEMENTS.containsKey(ch)) {
                        data2 = "\\" + ESCAPE_REPLACEMENTS.get(ch);
                    } else {
                        if (!Character.isHighSurrogate(ch.charValue()) || end + 1 >= text.length()) {
                            codePoint = ch.charValue();
                        } else {
                            codePoint = Character.toCodePoint(ch.charValue(), text.charAt(end + 1));
                        }
                        if (this.allowUnicode && StreamReader.isPrintable(codePoint)) {
                            String data3 = String.valueOf(Character.toChars(codePoint));
                            if (Character.charCount(codePoint) == 2) {
                                end++;
                                data2 = data3;
                            } else {
                                data2 = data3;
                            }
                        } else if (ch.charValue() <= 255) {
                            String s = "0" + Integer.toString(ch.charValue(), 16);
                            data2 = "\\x" + s.substring(s.length() - 2);
                        } else if (Character.charCount(codePoint) == 2) {
                            end++;
                            String s2 = "000" + Long.toHexString((long) codePoint);
                            data2 = "\\U" + s2.substring(s2.length() - 8);
                        } else {
                            String s3 = "000" + Integer.toString(ch.charValue(), 16);
                            data2 = "\\u" + s3.substring(s3.length() - 4);
                        }
                    }
                    this.column += data2.length();
                    this.stream.write(data2);
                    start = end + 1;
                }
            }
            if (end > 0 && end < text.length() - 1 && ((ch.charValue() == ' ' || start >= end) && this.column + (end - start) > this.bestWidth && split)) {
                if (start >= end) {
                    data = "\\";
                } else {
                    data = text.substring(start, end) + "\\";
                }
                if (start < end) {
                    start = end;
                }
                this.column += data.length();
                this.stream.write(data);
                writeIndent();
                this.whitespace = false;
                this.indention = false;
                if (text.charAt(start) == ' ') {
                    this.column += "\\".length();
                    this.stream.write("\\");
                }
            }
            end++;
        }
        writeIndicator("\"", false, false, false);
    }

    private boolean writeCommentLines(List<CommentLine> commentLines) throws IOException {
        boolean wroteComment = false;
        if (this.emitComments) {
            int indentColumns = 0;
            boolean firstComment = true;
            for (CommentLine commentLine : commentLines) {
                if (commentLine.getCommentType() != CommentType.BLANK_LINE) {
                    int i = 0;
                    if (firstComment) {
                        firstComment = false;
                        writeIndicator("#", commentLine.getCommentType() == CommentType.IN_LINE, false, false);
                        if (this.column > 0) {
                            i = this.column - 1;
                        }
                        indentColumns = i;
                    } else {
                        writeWhitespace(indentColumns);
                        writeIndicator("#", false, false, false);
                    }
                    this.stream.write(commentLine.getValue());
                    writeLineBreak((String) null);
                } else {
                    writeLineBreak((String) null);
                    writeIndent();
                }
                wroteComment = true;
            }
        }
        return wroteComment;
    }

    /* access modifiers changed from: private */
    public void writeBlockComment() throws IOException {
        if (!this.blockCommentsCollector.isEmpty()) {
            writeIndent();
            writeCommentLines(this.blockCommentsCollector.consume());
        }
    }

    /* access modifiers changed from: private */
    public boolean writeInlineComments() throws IOException {
        return writeCommentLines(this.inlineCommentsCollector.consume());
    }

    private String determineBlockHints(String text) {
        StringBuilder hints = new StringBuilder();
        if (Constant.LINEBR.has(text.charAt(0), " ")) {
            hints.append(this.bestIndent);
        }
        if (Constant.LINEBR.hasNo(text.charAt(text.length() - 1))) {
            hints.append("-");
        } else if (text.length() == 1 || Constant.LINEBR.has(text.charAt(text.length() - 2))) {
            hints.append("+");
        }
        return hints.toString();
    }

    /* access modifiers changed from: package-private */
    public void writeFolded(String text, boolean split) throws IOException {
        String str = text;
        String hints = determineBlockHints(text);
        int i = 1;
        int i2 = 0;
        writeIndicator(">" + hints, true, false, false);
        if (hints.length() > 0 && hints.charAt(hints.length() - 1) == '+') {
            this.openEnded = true;
        }
        if (!writeInlineComments()) {
            writeLineBreak((String) null);
        }
        int start = 1;
        boolean spaces = false;
        boolean breaks = true;
        int start2 = 0;
        int end = 0;
        while (end <= str.length()) {
            char ch = 0;
            if (end < str.length()) {
                ch = str.charAt(end);
            }
            if (breaks) {
                if (ch == 0 || Constant.LINEBR.hasNo(ch)) {
                    char c = 10;
                    if (start == 0 && ch != 0 && ch != ' ' && str.charAt(start2) == 10) {
                        writeLineBreak((String) null);
                    }
                    int i3 = ch == ' ' ? i : i2;
                    char[] charArray = str.substring(start2, end).toCharArray();
                    int length = charArray.length;
                    while (i2 < length) {
                        char br = charArray[i2];
                        if (br == c) {
                            writeLineBreak((String) null);
                        } else {
                            writeLineBreak(String.valueOf(br));
                        }
                        i2++;
                        c = 10;
                    }
                    if (ch != 0) {
                        writeIndent();
                    }
                    start2 = end;
                    start = i3;
                }
            } else if (spaces) {
                if (ch != ' ') {
                    if (start2 + 1 != end || this.column <= this.bestWidth || !split) {
                        int len = end - start2;
                        this.column += len;
                        this.stream.write(str, start2, len);
                    } else {
                        writeIndent();
                    }
                    start2 = end;
                }
            } else if (Constant.LINEBR.has(ch, "\u0000 ")) {
                int len2 = end - start2;
                this.column += len2;
                this.stream.write(str, start2, len2);
                if (ch == 0) {
                    writeLineBreak((String) null);
                }
                start2 = end;
            }
            if (ch != 0) {
                breaks = Constant.LINEBR.has(ch);
                spaces = ch == ' ';
            }
            end++;
            i = 1;
            i2 = 0;
        }
    }

    /* access modifiers changed from: package-private */
    public void writeLiteral(String text) throws IOException {
        String hints = determineBlockHints(text);
        writeIndicator("|" + hints, true, false, false);
        if (hints.length() > 0 && hints.charAt(hints.length() - 1) == '+') {
            this.openEnded = true;
        }
        if (!writeInlineComments()) {
            writeLineBreak((String) null);
        }
        boolean breaks = true;
        int start = 0;
        for (int end = 0; end <= text.length(); end++) {
            char ch = 0;
            if (end < text.length()) {
                ch = text.charAt(end);
            }
            if (breaks) {
                if (ch == 0 || Constant.LINEBR.hasNo(ch)) {
                    for (char br : text.substring(start, end).toCharArray()) {
                        if (br == 10) {
                            writeLineBreak((String) null);
                        } else {
                            writeLineBreak(String.valueOf(br));
                        }
                    }
                    if (ch != 0) {
                        writeIndent();
                    }
                    start = end;
                }
            } else if (ch == 0 || Constant.LINEBR.has(ch)) {
                this.stream.write(text, start, end - start);
                if (ch == 0) {
                    writeLineBreak((String) null);
                }
                start = end;
            }
            if (ch != 0) {
                breaks = Constant.LINEBR.has(ch);
            }
        }
    }

    /* access modifiers changed from: package-private */
    public void writePlain(String text, boolean split) throws IOException {
        String str = text;
        if (this.rootContext) {
            this.openEnded = true;
        }
        if (str.length() != 0) {
            if (!this.whitespace) {
                this.column++;
                this.stream.write(SPACE);
            }
            this.whitespace = false;
            this.indention = false;
            boolean spaces = false;
            boolean breaks = false;
            int start = 0;
            for (int end = 0; end <= str.length(); end++) {
                char ch = 0;
                if (end < str.length()) {
                    ch = str.charAt(end);
                }
                if (spaces) {
                    if (ch != ' ') {
                        if (start + 1 != end || this.column <= this.bestWidth || !split) {
                            int len = end - start;
                            this.column += len;
                            this.stream.write(str, start, len);
                        } else {
                            writeIndent();
                            this.whitespace = false;
                            this.indention = false;
                        }
                        start = end;
                    }
                } else if (breaks) {
                    if (Constant.LINEBR.hasNo(ch)) {
                        String str2 = null;
                        if (str.charAt(start) == 10) {
                            writeLineBreak((String) null);
                        }
                        char[] charArray = str.substring(start, end).toCharArray();
                        int length = charArray.length;
                        int i = 0;
                        while (i < length) {
                            char br = charArray[i];
                            if (br == 10) {
                                writeLineBreak(str2);
                            } else {
                                writeLineBreak(String.valueOf(br));
                            }
                            i++;
                            str2 = null;
                        }
                        writeIndent();
                        this.whitespace = false;
                        this.indention = false;
                        start = end;
                    }
                } else if (Constant.LINEBR.has(ch, "\u0000 ")) {
                    int len2 = end - start;
                    this.column += len2;
                    this.stream.write(str, start, len2);
                    start = end;
                }
                if (ch != 0) {
                    boolean spaces2 = ch == ' ';
                    breaks = Constant.LINEBR.has(ch);
                    spaces = spaces2;
                }
            }
        }
    }
}
