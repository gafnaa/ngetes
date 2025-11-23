package org.yaml.snakeyaml.parser;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.events.CommentEvent;
import org.yaml.snakeyaml.events.DocumentEndEvent;
import org.yaml.snakeyaml.events.DocumentStartEvent;
import org.yaml.snakeyaml.events.Event;
import org.yaml.snakeyaml.events.ImplicitTuple;
import org.yaml.snakeyaml.events.MappingEndEvent;
import org.yaml.snakeyaml.events.MappingStartEvent;
import org.yaml.snakeyaml.events.ScalarEvent;
import org.yaml.snakeyaml.events.SequenceEndEvent;
import org.yaml.snakeyaml.events.StreamEndEvent;
import org.yaml.snakeyaml.events.StreamStartEvent;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.reader.StreamReader;
import org.yaml.snakeyaml.scanner.Scanner;
import org.yaml.snakeyaml.scanner.ScannerImpl;
import org.yaml.snakeyaml.tokens.BlockEntryToken;
import org.yaml.snakeyaml.tokens.CommentToken;
import org.yaml.snakeyaml.tokens.DirectiveToken;
import org.yaml.snakeyaml.tokens.StreamEndToken;
import org.yaml.snakeyaml.tokens.StreamStartToken;
import org.yaml.snakeyaml.tokens.Token;
import org.yaml.snakeyaml.util.ArrayStack;

public class ParserImpl implements Parser {
    private static final Map<String, String> DEFAULT_TAGS = new HashMap();
    private Event currentEvent;
    private VersionTagsTuple directives;
    /* access modifiers changed from: private */
    public final ArrayStack<Mark> marks;
    protected final Scanner scanner;
    /* access modifiers changed from: private */
    public Production state;
    /* access modifiers changed from: private */
    public final ArrayStack<Production> states;

    static {
        DEFAULT_TAGS.put("!", "!");
        DEFAULT_TAGS.put("!!", Tag.PREFIX);
    }

    @Deprecated
    public ParserImpl(StreamReader reader) {
        this((Scanner) new ScannerImpl(reader));
    }

    @Deprecated
    public ParserImpl(StreamReader reader, boolean parseComments) {
        this((Scanner) new ScannerImpl(reader, new LoaderOptions().setProcessComments(parseComments)));
    }

    public ParserImpl(StreamReader reader, LoaderOptions options) {
        this((Scanner) new ScannerImpl(reader, options));
    }

    public ParserImpl(Scanner scanner2) {
        this.scanner = scanner2;
        this.currentEvent = null;
        this.directives = new VersionTagsTuple((DumperOptions.Version) null, new HashMap(DEFAULT_TAGS));
        this.states = new ArrayStack<>(100);
        this.marks = new ArrayStack<>(10);
        this.state = new ParseStreamStart();
    }

    public boolean checkEvent(Event.ID choice) {
        peekEvent();
        return this.currentEvent != null && this.currentEvent.is(choice);
    }

    public Event peekEvent() {
        if (this.currentEvent == null && this.state != null) {
            this.currentEvent = this.state.produce();
        }
        return this.currentEvent;
    }

    public Event getEvent() {
        peekEvent();
        Event value = this.currentEvent;
        this.currentEvent = null;
        return value;
    }

    /* access modifiers changed from: private */
    public CommentEvent produceCommentEvent(CommentToken token) {
        Mark startMark = token.getStartMark();
        Mark endMark = token.getEndMark();
        return new CommentEvent(token.getCommentType(), token.getValue(), startMark, endMark);
    }

    private class ParseStreamStart implements Production {
        private ParseStreamStart() {
        }

        public Event produce() {
            StreamStartToken token = (StreamStartToken) ParserImpl.this.scanner.getToken();
            Event event = new StreamStartEvent(token.getStartMark(), token.getEndMark());
            Production unused = ParserImpl.this.state = new ParseImplicitDocumentStart();
            return event;
        }
    }

    private class ParseImplicitDocumentStart implements Production {
        private ParseImplicitDocumentStart() {
        }

        public Event produce() {
            if (ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                Production unused = ParserImpl.this.state = new ParseImplicitDocumentStart();
                return ParserImpl.this.produceCommentEvent((CommentToken) ParserImpl.this.scanner.getToken());
            }
            if (ParserImpl.this.scanner.checkToken(Token.ID.Directive, Token.ID.DocumentStart, Token.ID.StreamEnd)) {
                return new ParseDocumentStart().produce();
            }
            Mark startMark = ParserImpl.this.scanner.peekToken().getStartMark();
            Event event = new DocumentStartEvent(startMark, startMark, false, (DumperOptions.Version) null, (Map<String, String>) null);
            ParserImpl.this.states.push(new ParseDocumentEnd());
            Production unused2 = ParserImpl.this.state = new ParseBlockNode();
            return event;
        }
    }

    private class ParseDocumentStart implements Production {
        private ParseDocumentStart() {
        }

        public Event produce() {
            while (true) {
                if (!ParserImpl.this.scanner.checkToken(Token.ID.DocumentEnd)) {
                    break;
                }
                ParserImpl.this.scanner.getToken();
            }
            if (!ParserImpl.this.scanner.checkToken(Token.ID.StreamEnd)) {
                Mark startMark = ParserImpl.this.scanner.peekToken().getStartMark();
                VersionTagsTuple tuple = ParserImpl.this.processDirectives();
                while (true) {
                    if (!ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                        break;
                    }
                    ParserImpl.this.scanner.getToken();
                }
                if (!ParserImpl.this.scanner.checkToken(Token.ID.StreamEnd)) {
                    if (ParserImpl.this.scanner.checkToken(Token.ID.DocumentStart)) {
                        Event event = new DocumentStartEvent(startMark, ParserImpl.this.scanner.getToken().getEndMark(), true, tuple.getVersion(), tuple.getTags());
                        ParserImpl.this.states.push(new ParseDocumentEnd());
                        Production unused = ParserImpl.this.state = new ParseDocumentContent();
                        return event;
                    }
                    throw new ParserException((String) null, (Mark) null, "expected '<document start>', but found '" + ParserImpl.this.scanner.peekToken().getTokenId() + "'", ParserImpl.this.scanner.peekToken().getStartMark());
                }
            }
            StreamEndToken token = (StreamEndToken) ParserImpl.this.scanner.getToken();
            Event event2 = new StreamEndEvent(token.getStartMark(), token.getEndMark());
            if (!ParserImpl.this.states.isEmpty()) {
                throw new YAMLException("Unexpected end of stream. States left: " + ParserImpl.this.states);
            } else if (ParserImpl.this.marks.isEmpty()) {
                Production unused2 = ParserImpl.this.state = null;
                return event2;
            } else {
                throw new YAMLException("Unexpected end of stream. Marks left: " + ParserImpl.this.marks);
            }
        }
    }

    private class ParseDocumentEnd implements Production {
        private ParseDocumentEnd() {
        }

        public Event produce() {
            Mark startMark = ParserImpl.this.scanner.peekToken().getStartMark();
            Mark endMark = startMark;
            boolean explicit = false;
            if (ParserImpl.this.scanner.checkToken(Token.ID.DocumentEnd)) {
                endMark = ParserImpl.this.scanner.getToken().getEndMark();
                explicit = true;
            }
            Event event = new DocumentEndEvent(startMark, endMark, explicit);
            Production unused = ParserImpl.this.state = new ParseDocumentStart();
            return event;
        }
    }

    private class ParseDocumentContent implements Production {
        private ParseDocumentContent() {
        }

        public Event produce() {
            if (ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                Production unused = ParserImpl.this.state = new ParseDocumentContent();
                return ParserImpl.this.produceCommentEvent((CommentToken) ParserImpl.this.scanner.getToken());
            }
            if (!ParserImpl.this.scanner.checkToken(Token.ID.Directive, Token.ID.DocumentStart, Token.ID.DocumentEnd, Token.ID.StreamEnd)) {
                return new ParseBlockNode().produce();
            }
            Event event = ParserImpl.this.processEmptyScalar(ParserImpl.this.scanner.peekToken().getStartMark());
            Production unused2 = ParserImpl.this.state = (Production) ParserImpl.this.states.pop();
            return event;
        }
    }

    /* access modifiers changed from: private */
    public VersionTagsTuple processDirectives() {
        HashMap<String, String> tagHandles = new HashMap<>(this.directives.getTags());
        for (String key : DEFAULT_TAGS.keySet()) {
            tagHandles.remove(key);
        }
        this.directives = new VersionTagsTuple((DumperOptions.Version) null, tagHandles);
        while (true) {
            if (this.scanner.checkToken(Token.ID.Directive)) {
                DirectiveToken token = (DirectiveToken) this.scanner.getToken();
                if (token.getName().equals("YAML")) {
                    if (this.directives.getVersion() == null) {
                        List<Integer> value = token.getValue();
                        if (value.get(0).intValue() != 1) {
                            throw new ParserException((String) null, (Mark) null, "found incompatible YAML document (version 1.* is required)", token.getStartMark());
                        } else if (value.get(1).intValue() == 0) {
                            this.directives = new VersionTagsTuple(DumperOptions.Version.V1_0, tagHandles);
                        } else {
                            this.directives = new VersionTagsTuple(DumperOptions.Version.V1_1, tagHandles);
                        }
                    } else {
                        throw new ParserException((String) null, (Mark) null, "found duplicate YAML directive", token.getStartMark());
                    }
                } else if (token.getName().equals("TAG")) {
                    List<String> value2 = token.getValue();
                    String handle = value2.get(0);
                    String prefix = value2.get(1);
                    if (!tagHandles.containsKey(handle)) {
                        tagHandles.put(handle, prefix);
                    } else {
                        throw new ParserException((String) null, (Mark) null, "duplicate tag handle " + handle, token.getStartMark());
                    }
                } else {
                    continue;
                }
            } else {
                HashMap<String, String> detectedTagHandles = new HashMap<>();
                if (!tagHandles.isEmpty()) {
                    detectedTagHandles = new HashMap<>(tagHandles);
                }
                for (String key2 : DEFAULT_TAGS.keySet()) {
                    if (!tagHandles.containsKey(key2)) {
                        tagHandles.put(key2, DEFAULT_TAGS.get(key2));
                    }
                }
                return new VersionTagsTuple(this.directives.getVersion(), detectedTagHandles);
            }
        }
    }

    private class ParseBlockNode implements Production {
        private ParseBlockNode() {
        }

        public Event produce() {
            return ParserImpl.this.parseNode(true, false);
        }
    }

    /* access modifiers changed from: private */
    public Event parseFlowNode() {
        return parseNode(false, false);
    }

    /* access modifiers changed from: private */
    public Event parseBlockNodeOrIndentlessSequence() {
        return parseNode(true, true);
    }

    /* access modifiers changed from: private */
    /* JADX WARNING: Removed duplicated region for block: B:17:0x00ca  */
    /* JADX WARNING: Removed duplicated region for block: B:25:0x011d  */
    /* JADX WARNING: Removed duplicated region for block: B:27:0x0120  */
    /* JADX WARNING: Removed duplicated region for block: B:28:0x012e  */
    /* JADX WARNING: Removed duplicated region for block: B:33:0x013c  */
    /* JADX WARNING: Removed duplicated region for block: B:34:0x013e  */
    /* JADX WARNING: Removed duplicated region for block: B:37:0x0142  */
    /* JADX WARNING: Removed duplicated region for block: B:42:0x017d  */
    /* JADX WARNING: Removed duplicated region for block: B:52:0x01cb  */
    /* Code decompiled incorrectly, please refer to instructions dump. */
    public org.yaml.snakeyaml.events.Event parseNode(boolean r18, boolean r19) {
        /*
            r17 = this;
            r0 = r17
            r1 = 0
            r2 = 0
            r3 = 0
            org.yaml.snakeyaml.scanner.Scanner r4 = r0.scanner
            r5 = 1
            org.yaml.snakeyaml.tokens.Token$ID[] r6 = new org.yaml.snakeyaml.tokens.Token.ID[r5]
            org.yaml.snakeyaml.tokens.Token$ID r7 = org.yaml.snakeyaml.tokens.Token.ID.Alias
            r8 = 0
            r6[r8] = r7
            boolean r4 = r4.checkToken(r6)
            if (r4 == 0) goto L_0x003a
            org.yaml.snakeyaml.scanner.Scanner r4 = r0.scanner
            org.yaml.snakeyaml.tokens.Token r4 = r4.getToken()
            org.yaml.snakeyaml.tokens.AliasToken r4 = (org.yaml.snakeyaml.tokens.AliasToken) r4
            org.yaml.snakeyaml.events.AliasEvent r5 = new org.yaml.snakeyaml.events.AliasEvent
            java.lang.String r6 = r4.getValue()
            org.yaml.snakeyaml.error.Mark r7 = r4.getStartMark()
            org.yaml.snakeyaml.error.Mark r8 = r4.getEndMark()
            r5.<init>(r6, r7, r8)
            org.yaml.snakeyaml.util.ArrayStack<org.yaml.snakeyaml.parser.Production> r6 = r0.states
            java.lang.Object r6 = r6.pop()
            org.yaml.snakeyaml.parser.Production r6 = (org.yaml.snakeyaml.parser.Production) r6
            r0.state = r6
            goto L_0x02ee
        L_0x003a:
            r4 = 0
            r6 = 0
            org.yaml.snakeyaml.scanner.Scanner r7 = r0.scanner
            org.yaml.snakeyaml.tokens.Token$ID[] r9 = new org.yaml.snakeyaml.tokens.Token.ID[r5]
            org.yaml.snakeyaml.tokens.Token$ID r10 = org.yaml.snakeyaml.tokens.Token.ID.Anchor
            r9[r8] = r10
            boolean r7 = r7.checkToken(r9)
            if (r7 == 0) goto L_0x0081
            org.yaml.snakeyaml.scanner.Scanner r7 = r0.scanner
            org.yaml.snakeyaml.tokens.Token r7 = r7.getToken()
            org.yaml.snakeyaml.tokens.AnchorToken r7 = (org.yaml.snakeyaml.tokens.AnchorToken) r7
            org.yaml.snakeyaml.error.Mark r1 = r7.getStartMark()
            org.yaml.snakeyaml.error.Mark r2 = r7.getEndMark()
            java.lang.String r4 = r7.getValue()
            org.yaml.snakeyaml.scanner.Scanner r9 = r0.scanner
            org.yaml.snakeyaml.tokens.Token$ID[] r10 = new org.yaml.snakeyaml.tokens.Token.ID[r5]
            org.yaml.snakeyaml.tokens.Token$ID r11 = org.yaml.snakeyaml.tokens.Token.ID.Tag
            r10[r8] = r11
            boolean r9 = r9.checkToken(r10)
            if (r9 == 0) goto L_0x00c6
            org.yaml.snakeyaml.scanner.Scanner r9 = r0.scanner
            org.yaml.snakeyaml.tokens.Token r9 = r9.getToken()
            org.yaml.snakeyaml.tokens.TagToken r9 = (org.yaml.snakeyaml.tokens.TagToken) r9
            org.yaml.snakeyaml.error.Mark r3 = r9.getStartMark()
            org.yaml.snakeyaml.error.Mark r2 = r9.getEndMark()
            org.yaml.snakeyaml.tokens.TagTuple r6 = r9.getValue()
            goto L_0x00c6
        L_0x0081:
            org.yaml.snakeyaml.scanner.Scanner r7 = r0.scanner
            org.yaml.snakeyaml.tokens.Token$ID[] r9 = new org.yaml.snakeyaml.tokens.Token.ID[r5]
            org.yaml.snakeyaml.tokens.Token$ID r10 = org.yaml.snakeyaml.tokens.Token.ID.Tag
            r9[r8] = r10
            boolean r7 = r7.checkToken(r9)
            if (r7 == 0) goto L_0x00c6
            org.yaml.snakeyaml.scanner.Scanner r7 = r0.scanner
            org.yaml.snakeyaml.tokens.Token r7 = r7.getToken()
            org.yaml.snakeyaml.tokens.TagToken r7 = (org.yaml.snakeyaml.tokens.TagToken) r7
            org.yaml.snakeyaml.error.Mark r1 = r7.getStartMark()
            r3 = r1
            org.yaml.snakeyaml.error.Mark r2 = r7.getEndMark()
            org.yaml.snakeyaml.tokens.TagTuple r6 = r7.getValue()
            org.yaml.snakeyaml.scanner.Scanner r9 = r0.scanner
            org.yaml.snakeyaml.tokens.Token$ID[] r10 = new org.yaml.snakeyaml.tokens.Token.ID[r5]
            org.yaml.snakeyaml.tokens.Token$ID r11 = org.yaml.snakeyaml.tokens.Token.ID.Anchor
            r10[r8] = r11
            boolean r9 = r9.checkToken(r10)
            if (r9 == 0) goto L_0x00c4
            org.yaml.snakeyaml.scanner.Scanner r9 = r0.scanner
            org.yaml.snakeyaml.tokens.Token r9 = r9.getToken()
            org.yaml.snakeyaml.tokens.AnchorToken r9 = (org.yaml.snakeyaml.tokens.AnchorToken) r9
            org.yaml.snakeyaml.error.Mark r2 = r9.getEndMark()
            java.lang.String r4 = r9.getValue()
            r10 = r4
            goto L_0x00c7
        L_0x00c4:
            r10 = r4
            goto L_0x00c7
        L_0x00c6:
            r10 = r4
        L_0x00c7:
            r4 = 0
            if (r6 == 0) goto L_0x011d
            java.lang.String r7 = r6.getHandle()
            java.lang.String r9 = r6.getSuffix()
            if (r7 == 0) goto L_0x011a
            org.yaml.snakeyaml.parser.VersionTagsTuple r11 = r0.directives
            java.util.Map r11 = r11.getTags()
            boolean r11 = r11.containsKey(r7)
            if (r11 == 0) goto L_0x00ff
            java.lang.StringBuilder r11 = new java.lang.StringBuilder
            r11.<init>()
            org.yaml.snakeyaml.parser.VersionTagsTuple r12 = r0.directives
            java.util.Map r12 = r12.getTags()
            java.lang.Object r12 = r12.get(r7)
            java.lang.String r12 = (java.lang.String) r12
            java.lang.StringBuilder r11 = r11.append(r12)
            java.lang.StringBuilder r11 = r11.append(r9)
            java.lang.String r4 = r11.toString()
            r11 = r4
            goto L_0x011e
        L_0x00ff:
            org.yaml.snakeyaml.parser.ParserException r5 = new org.yaml.snakeyaml.parser.ParserException
            java.lang.StringBuilder r8 = new java.lang.StringBuilder
            r8.<init>()
            java.lang.String r11 = "found undefined tag handle "
            java.lang.StringBuilder r8 = r8.append(r11)
            java.lang.StringBuilder r8 = r8.append(r7)
            java.lang.String r8 = r8.toString()
            java.lang.String r11 = "while parsing a node"
            r5.<init>(r11, r1, r8, r3)
            throw r5
        L_0x011a:
            r4 = r9
            r11 = r4
            goto L_0x011e
        L_0x011d:
            r11 = r4
        L_0x011e:
            if (r1 != 0) goto L_0x012e
            org.yaml.snakeyaml.scanner.Scanner r4 = r0.scanner
            org.yaml.snakeyaml.tokens.Token r4 = r4.peekToken()
            org.yaml.snakeyaml.error.Mark r1 = r4.getStartMark()
            r2 = r1
            r13 = r1
            r15 = r2
            goto L_0x0130
        L_0x012e:
            r13 = r1
            r15 = r2
        L_0x0130:
            r1 = 0
            java.lang.String r2 = "!"
            if (r11 == 0) goto L_0x013e
            boolean r4 = r11.equals(r2)
            if (r4 == 0) goto L_0x013c
            goto L_0x013e
        L_0x013c:
            r12 = r8
            goto L_0x013f
        L_0x013e:
            r12 = r5
        L_0x013f:
            r4 = 0
            if (r19 == 0) goto L_0x016e
            org.yaml.snakeyaml.scanner.Scanner r7 = r0.scanner
            org.yaml.snakeyaml.tokens.Token$ID[] r9 = new org.yaml.snakeyaml.tokens.Token.ID[r5]
            org.yaml.snakeyaml.tokens.Token$ID r14 = org.yaml.snakeyaml.tokens.Token.ID.BlockEntry
            r9[r8] = r14
            boolean r7 = r7.checkToken(r9)
            if (r7 == 0) goto L_0x016e
            org.yaml.snakeyaml.scanner.Scanner r2 = r0.scanner
            org.yaml.snakeyaml.tokens.Token r2 = r2.peekToken()
            org.yaml.snakeyaml.error.Mark r14 = r2.getEndMark()
            org.yaml.snakeyaml.events.SequenceStartEvent r9 = new org.yaml.snakeyaml.events.SequenceStartEvent
            org.yaml.snakeyaml.DumperOptions$FlowStyle r15 = org.yaml.snakeyaml.DumperOptions.FlowStyle.BLOCK
            r9.<init>((java.lang.String) r10, (java.lang.String) r11, (boolean) r12, (org.yaml.snakeyaml.error.Mark) r13, (org.yaml.snakeyaml.error.Mark) r14, (org.yaml.snakeyaml.DumperOptions.FlowStyle) r15)
            r7 = r12
            r5 = r9
            org.yaml.snakeyaml.parser.ParserImpl$ParseIndentlessSequenceEntryKey r1 = new org.yaml.snakeyaml.parser.ParserImpl$ParseIndentlessSequenceEntryKey
            r1.<init>()
            r0.state = r1
            r1 = r13
            r2 = r14
            goto L_0x02ee
        L_0x016e:
            r7 = r12
            org.yaml.snakeyaml.scanner.Scanner r9 = r0.scanner
            org.yaml.snakeyaml.tokens.Token$ID[] r12 = new org.yaml.snakeyaml.tokens.Token.ID[r5]
            org.yaml.snakeyaml.tokens.Token$ID r14 = org.yaml.snakeyaml.tokens.Token.ID.Scalar
            r12[r8] = r14
            boolean r9 = r9.checkToken(r12)
            if (r9 == 0) goto L_0x01cb
            org.yaml.snakeyaml.scanner.Scanner r4 = r0.scanner
            org.yaml.snakeyaml.tokens.Token r4 = r4.getToken()
            org.yaml.snakeyaml.tokens.ScalarToken r4 = (org.yaml.snakeyaml.tokens.ScalarToken) r4
            org.yaml.snakeyaml.error.Mark r15 = r4.getEndMark()
            boolean r9 = r4.getPlain()
            if (r9 == 0) goto L_0x0191
            if (r11 == 0) goto L_0x0197
        L_0x0191:
            boolean r2 = r2.equals(r11)
            if (r2 == 0) goto L_0x019e
        L_0x0197:
            org.yaml.snakeyaml.events.ImplicitTuple r2 = new org.yaml.snakeyaml.events.ImplicitTuple
            r2.<init>(r5, r8)
            r12 = r2
            goto L_0x01ad
        L_0x019e:
            if (r11 != 0) goto L_0x01a7
            org.yaml.snakeyaml.events.ImplicitTuple r2 = new org.yaml.snakeyaml.events.ImplicitTuple
            r2.<init>(r8, r5)
            r12 = r2
            goto L_0x01ad
        L_0x01a7:
            org.yaml.snakeyaml.events.ImplicitTuple r2 = new org.yaml.snakeyaml.events.ImplicitTuple
            r2.<init>(r8, r8)
            r12 = r2
        L_0x01ad:
            org.yaml.snakeyaml.events.ScalarEvent r9 = new org.yaml.snakeyaml.events.ScalarEvent
            r14 = r13
            java.lang.String r13 = r4.getValue()
            org.yaml.snakeyaml.DumperOptions$ScalarStyle r16 = r4.getStyle()
            r9.<init>((java.lang.String) r10, (java.lang.String) r11, (org.yaml.snakeyaml.events.ImplicitTuple) r12, (java.lang.String) r13, (org.yaml.snakeyaml.error.Mark) r14, (org.yaml.snakeyaml.error.Mark) r15, (org.yaml.snakeyaml.DumperOptions.ScalarStyle) r16)
            r13 = r14
            r5 = r9
            org.yaml.snakeyaml.util.ArrayStack<org.yaml.snakeyaml.parser.Production> r1 = r0.states
            java.lang.Object r1 = r1.pop()
            org.yaml.snakeyaml.parser.Production r1 = (org.yaml.snakeyaml.parser.Production) r1
            r0.state = r1
            r1 = r13
            r2 = r15
            goto L_0x02ee
        L_0x01cb:
            org.yaml.snakeyaml.scanner.Scanner r2 = r0.scanner
            org.yaml.snakeyaml.tokens.Token$ID[] r9 = new org.yaml.snakeyaml.tokens.Token.ID[r5]
            org.yaml.snakeyaml.tokens.Token$ID r12 = org.yaml.snakeyaml.tokens.Token.ID.FlowSequenceStart
            r9[r8] = r12
            boolean r2 = r2.checkToken(r9)
            if (r2 == 0) goto L_0x01f7
            org.yaml.snakeyaml.scanner.Scanner r2 = r0.scanner
            org.yaml.snakeyaml.tokens.Token r2 = r2.peekToken()
            org.yaml.snakeyaml.error.Mark r14 = r2.getEndMark()
            org.yaml.snakeyaml.events.SequenceStartEvent r9 = new org.yaml.snakeyaml.events.SequenceStartEvent
            org.yaml.snakeyaml.DumperOptions$FlowStyle r15 = org.yaml.snakeyaml.DumperOptions.FlowStyle.FLOW
            r12 = r7
            r9.<init>((java.lang.String) r10, (java.lang.String) r11, (boolean) r12, (org.yaml.snakeyaml.error.Mark) r13, (org.yaml.snakeyaml.error.Mark) r14, (org.yaml.snakeyaml.DumperOptions.FlowStyle) r15)
            r5 = r9
            org.yaml.snakeyaml.parser.ParserImpl$ParseFlowSequenceFirstEntry r1 = new org.yaml.snakeyaml.parser.ParserImpl$ParseFlowSequenceFirstEntry
            r1.<init>()
            r0.state = r1
            r1 = r13
            r2 = r14
            goto L_0x02ee
        L_0x01f7:
            r12 = r7
            org.yaml.snakeyaml.scanner.Scanner r2 = r0.scanner
            org.yaml.snakeyaml.tokens.Token$ID[] r7 = new org.yaml.snakeyaml.tokens.Token.ID[r5]
            org.yaml.snakeyaml.tokens.Token$ID r9 = org.yaml.snakeyaml.tokens.Token.ID.FlowMappingStart
            r7[r8] = r9
            boolean r2 = r2.checkToken(r7)
            if (r2 == 0) goto L_0x0223
            org.yaml.snakeyaml.scanner.Scanner r2 = r0.scanner
            org.yaml.snakeyaml.tokens.Token r2 = r2.peekToken()
            org.yaml.snakeyaml.error.Mark r14 = r2.getEndMark()
            org.yaml.snakeyaml.events.MappingStartEvent r9 = new org.yaml.snakeyaml.events.MappingStartEvent
            org.yaml.snakeyaml.DumperOptions$FlowStyle r15 = org.yaml.snakeyaml.DumperOptions.FlowStyle.FLOW
            r9.<init>((java.lang.String) r10, (java.lang.String) r11, (boolean) r12, (org.yaml.snakeyaml.error.Mark) r13, (org.yaml.snakeyaml.error.Mark) r14, (org.yaml.snakeyaml.DumperOptions.FlowStyle) r15)
            r5 = r9
            org.yaml.snakeyaml.parser.ParserImpl$ParseFlowMappingFirstKey r1 = new org.yaml.snakeyaml.parser.ParserImpl$ParseFlowMappingFirstKey
            r1.<init>()
            r0.state = r1
            r1 = r13
            r2 = r14
            goto L_0x02ee
        L_0x0223:
            if (r18 == 0) goto L_0x0250
            org.yaml.snakeyaml.scanner.Scanner r2 = r0.scanner
            org.yaml.snakeyaml.tokens.Token$ID[] r7 = new org.yaml.snakeyaml.tokens.Token.ID[r5]
            org.yaml.snakeyaml.tokens.Token$ID r9 = org.yaml.snakeyaml.tokens.Token.ID.BlockSequenceStart
            r7[r8] = r9
            boolean r2 = r2.checkToken(r7)
            if (r2 == 0) goto L_0x0250
            org.yaml.snakeyaml.scanner.Scanner r2 = r0.scanner
            org.yaml.snakeyaml.tokens.Token r2 = r2.peekToken()
            org.yaml.snakeyaml.error.Mark r14 = r2.getStartMark()
            org.yaml.snakeyaml.events.SequenceStartEvent r9 = new org.yaml.snakeyaml.events.SequenceStartEvent
            org.yaml.snakeyaml.DumperOptions$FlowStyle r15 = org.yaml.snakeyaml.DumperOptions.FlowStyle.BLOCK
            r9.<init>((java.lang.String) r10, (java.lang.String) r11, (boolean) r12, (org.yaml.snakeyaml.error.Mark) r13, (org.yaml.snakeyaml.error.Mark) r14, (org.yaml.snakeyaml.DumperOptions.FlowStyle) r15)
            r5 = r9
            org.yaml.snakeyaml.parser.ParserImpl$ParseBlockSequenceFirstEntry r1 = new org.yaml.snakeyaml.parser.ParserImpl$ParseBlockSequenceFirstEntry
            r1.<init>()
            r0.state = r1
            r1 = r13
            r2 = r14
            goto L_0x02ee
        L_0x0250:
            if (r18 == 0) goto L_0x027e
            org.yaml.snakeyaml.scanner.Scanner r2 = r0.scanner
            org.yaml.snakeyaml.tokens.Token$ID[] r5 = new org.yaml.snakeyaml.tokens.Token.ID[r5]
            org.yaml.snakeyaml.tokens.Token$ID r7 = org.yaml.snakeyaml.tokens.Token.ID.BlockMappingStart
            r5[r8] = r7
            boolean r2 = r2.checkToken(r5)
            if (r2 == 0) goto L_0x027e
            org.yaml.snakeyaml.scanner.Scanner r2 = r0.scanner
            org.yaml.snakeyaml.tokens.Token r2 = r2.peekToken()
            org.yaml.snakeyaml.error.Mark r14 = r2.getStartMark()
            org.yaml.snakeyaml.events.MappingStartEvent r9 = new org.yaml.snakeyaml.events.MappingStartEvent
            org.yaml.snakeyaml.DumperOptions$FlowStyle r15 = org.yaml.snakeyaml.DumperOptions.FlowStyle.BLOCK
            r9.<init>((java.lang.String) r10, (java.lang.String) r11, (boolean) r12, (org.yaml.snakeyaml.error.Mark) r13, (org.yaml.snakeyaml.error.Mark) r14, (org.yaml.snakeyaml.DumperOptions.FlowStyle) r15)
            r7 = r12
            r5 = r9
            org.yaml.snakeyaml.parser.ParserImpl$ParseBlockMappingFirstKey r1 = new org.yaml.snakeyaml.parser.ParserImpl$ParseBlockMappingFirstKey
            r1.<init>()
            r0.state = r1
            r1 = r13
            r2 = r14
            goto L_0x02ee
        L_0x027e:
            r7 = r12
            if (r10 != 0) goto L_0x02d1
            if (r11 == 0) goto L_0x0284
            goto L_0x02d1
        L_0x0284:
            org.yaml.snakeyaml.scanner.Scanner r2 = r0.scanner
            org.yaml.snakeyaml.tokens.Token r2 = r2.peekToken()
            org.yaml.snakeyaml.parser.ParserException r4 = new org.yaml.snakeyaml.parser.ParserException
            java.lang.StringBuilder r5 = new java.lang.StringBuilder
            r5.<init>()
            java.lang.String r8 = "while parsing a "
            java.lang.StringBuilder r5 = r5.append(r8)
            if (r18 == 0) goto L_0x029c
            java.lang.String r8 = "block"
            goto L_0x029e
        L_0x029c:
            java.lang.String r8 = "flow"
        L_0x029e:
            java.lang.StringBuilder r5 = r5.append(r8)
            java.lang.String r8 = " node"
            java.lang.StringBuilder r5 = r5.append(r8)
            java.lang.String r5 = r5.toString()
            java.lang.StringBuilder r8 = new java.lang.StringBuilder
            r8.<init>()
            java.lang.String r9 = "expected the node content, but found '"
            java.lang.StringBuilder r8 = r8.append(r9)
            org.yaml.snakeyaml.tokens.Token$ID r9 = r2.getTokenId()
            java.lang.StringBuilder r8 = r8.append(r9)
            java.lang.String r9 = "'"
            java.lang.StringBuilder r8 = r8.append(r9)
            java.lang.String r8 = r8.toString()
            org.yaml.snakeyaml.error.Mark r9 = r2.getStartMark()
            r4.<init>(r5, r13, r8, r9)
            throw r4
        L_0x02d1:
            org.yaml.snakeyaml.events.ScalarEvent r9 = new org.yaml.snakeyaml.events.ScalarEvent
            org.yaml.snakeyaml.events.ImplicitTuple r12 = new org.yaml.snakeyaml.events.ImplicitTuple
            r12.<init>(r7, r8)
            r14 = r13
            java.lang.String r13 = ""
            org.yaml.snakeyaml.DumperOptions$ScalarStyle r16 = org.yaml.snakeyaml.DumperOptions.ScalarStyle.PLAIN
            r9.<init>((java.lang.String) r10, (java.lang.String) r11, (org.yaml.snakeyaml.events.ImplicitTuple) r12, (java.lang.String) r13, (org.yaml.snakeyaml.error.Mark) r14, (org.yaml.snakeyaml.error.Mark) r15, (org.yaml.snakeyaml.DumperOptions.ScalarStyle) r16)
            r13 = r14
            r5 = r9
            org.yaml.snakeyaml.util.ArrayStack<org.yaml.snakeyaml.parser.Production> r1 = r0.states
            java.lang.Object r1 = r1.pop()
            org.yaml.snakeyaml.parser.Production r1 = (org.yaml.snakeyaml.parser.Production) r1
            r0.state = r1
            r1 = r13
            r2 = r15
        L_0x02ee:
            return r5
        */
        throw new UnsupportedOperationException("Method not decompiled: org.yaml.snakeyaml.parser.ParserImpl.parseNode(boolean, boolean):org.yaml.snakeyaml.events.Event");
    }

    private class ParseBlockSequenceFirstEntry implements Production {
        private ParseBlockSequenceFirstEntry() {
        }

        public Event produce() {
            ParserImpl.this.marks.push(ParserImpl.this.scanner.getToken().getStartMark());
            return new ParseBlockSequenceEntryKey().produce();
        }
    }

    private class ParseBlockSequenceEntryKey implements Production {
        private ParseBlockSequenceEntryKey() {
        }

        public Event produce() {
            if (ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                Production unused = ParserImpl.this.state = new ParseBlockSequenceEntryKey();
                return ParserImpl.this.produceCommentEvent((CommentToken) ParserImpl.this.scanner.getToken());
            }
            if (ParserImpl.this.scanner.checkToken(Token.ID.BlockEntry)) {
                return new ParseBlockSequenceEntryValue((BlockEntryToken) ParserImpl.this.scanner.getToken()).produce();
            }
            if (ParserImpl.this.scanner.checkToken(Token.ID.BlockEnd)) {
                Token token = ParserImpl.this.scanner.getToken();
                Event event = new SequenceEndEvent(token.getStartMark(), token.getEndMark());
                Production unused2 = ParserImpl.this.state = (Production) ParserImpl.this.states.pop();
                ParserImpl.this.marks.pop();
                return event;
            }
            Token token2 = ParserImpl.this.scanner.peekToken();
            throw new ParserException("while parsing a block collection", (Mark) ParserImpl.this.marks.pop(), "expected <block end>, but found '" + token2.getTokenId() + "'", token2.getStartMark());
        }
    }

    private class ParseBlockSequenceEntryValue implements Production {
        BlockEntryToken token;

        public ParseBlockSequenceEntryValue(BlockEntryToken token2) {
            this.token = token2;
        }

        public Event produce() {
            if (ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                Production unused = ParserImpl.this.state = new ParseBlockSequenceEntryValue(this.token);
                return ParserImpl.this.produceCommentEvent((CommentToken) ParserImpl.this.scanner.getToken());
            }
            if (!ParserImpl.this.scanner.checkToken(Token.ID.BlockEntry, Token.ID.BlockEnd)) {
                ParserImpl.this.states.push(new ParseBlockSequenceEntryKey());
                return new ParseBlockNode().produce();
            }
            Production unused2 = ParserImpl.this.state = new ParseBlockSequenceEntryKey();
            return ParserImpl.this.processEmptyScalar(this.token.getEndMark());
        }
    }

    private class ParseIndentlessSequenceEntryKey implements Production {
        private ParseIndentlessSequenceEntryKey() {
        }

        public Event produce() {
            if (ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                Production unused = ParserImpl.this.state = new ParseIndentlessSequenceEntryKey();
                return ParserImpl.this.produceCommentEvent((CommentToken) ParserImpl.this.scanner.getToken());
            }
            if (ParserImpl.this.scanner.checkToken(Token.ID.BlockEntry)) {
                return new ParseIndentlessSequenceEntryValue((BlockEntryToken) ParserImpl.this.scanner.getToken()).produce();
            }
            Token token = ParserImpl.this.scanner.peekToken();
            Event event = new SequenceEndEvent(token.getStartMark(), token.getEndMark());
            Production unused2 = ParserImpl.this.state = (Production) ParserImpl.this.states.pop();
            return event;
        }
    }

    private class ParseIndentlessSequenceEntryValue implements Production {
        BlockEntryToken token;

        public ParseIndentlessSequenceEntryValue(BlockEntryToken token2) {
            this.token = token2;
        }

        public Event produce() {
            if (ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                Production unused = ParserImpl.this.state = new ParseIndentlessSequenceEntryValue(this.token);
                return ParserImpl.this.produceCommentEvent((CommentToken) ParserImpl.this.scanner.getToken());
            }
            if (!ParserImpl.this.scanner.checkToken(Token.ID.BlockEntry, Token.ID.Key, Token.ID.Value, Token.ID.BlockEnd)) {
                ParserImpl.this.states.push(new ParseIndentlessSequenceEntryKey());
                return new ParseBlockNode().produce();
            }
            Production unused2 = ParserImpl.this.state = new ParseIndentlessSequenceEntryKey();
            return ParserImpl.this.processEmptyScalar(this.token.getEndMark());
        }
    }

    private class ParseBlockMappingFirstKey implements Production {
        private ParseBlockMappingFirstKey() {
        }

        public Event produce() {
            ParserImpl.this.marks.push(ParserImpl.this.scanner.getToken().getStartMark());
            return new ParseBlockMappingKey().produce();
        }
    }

    private class ParseBlockMappingKey implements Production {
        private ParseBlockMappingKey() {
        }

        public Event produce() {
            if (ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                Production unused = ParserImpl.this.state = new ParseBlockMappingKey();
                return ParserImpl.this.produceCommentEvent((CommentToken) ParserImpl.this.scanner.getToken());
            }
            if (ParserImpl.this.scanner.checkToken(Token.ID.Key)) {
                Token token = ParserImpl.this.scanner.getToken();
                if (!ParserImpl.this.scanner.checkToken(Token.ID.Key, Token.ID.Value, Token.ID.BlockEnd)) {
                    ParserImpl.this.states.push(new ParseBlockMappingValue());
                    return ParserImpl.this.parseBlockNodeOrIndentlessSequence();
                }
                Production unused2 = ParserImpl.this.state = new ParseBlockMappingValue();
                return ParserImpl.this.processEmptyScalar(token.getEndMark());
            }
            if (ParserImpl.this.scanner.checkToken(Token.ID.BlockEnd)) {
                Token token2 = ParserImpl.this.scanner.getToken();
                Event event = new MappingEndEvent(token2.getStartMark(), token2.getEndMark());
                Production unused3 = ParserImpl.this.state = (Production) ParserImpl.this.states.pop();
                ParserImpl.this.marks.pop();
                return event;
            }
            Token token3 = ParserImpl.this.scanner.peekToken();
            throw new ParserException("while parsing a block mapping", (Mark) ParserImpl.this.marks.pop(), "expected <block end>, but found '" + token3.getTokenId() + "'", token3.getStartMark());
        }
    }

    private class ParseBlockMappingValue implements Production {
        private ParseBlockMappingValue() {
        }

        public Event produce() {
            if (ParserImpl.this.scanner.checkToken(Token.ID.Value)) {
                Token token = ParserImpl.this.scanner.getToken();
                if (ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                    Production unused = ParserImpl.this.state = new ParseBlockMappingValueComment();
                    return ParserImpl.this.state.produce();
                }
                if (!ParserImpl.this.scanner.checkToken(Token.ID.Key, Token.ID.Value, Token.ID.BlockEnd)) {
                    ParserImpl.this.states.push(new ParseBlockMappingKey());
                    return ParserImpl.this.parseBlockNodeOrIndentlessSequence();
                }
                Production unused2 = ParserImpl.this.state = new ParseBlockMappingKey();
                return ParserImpl.this.processEmptyScalar(token.getEndMark());
            }
            if (ParserImpl.this.scanner.checkToken(Token.ID.Scalar)) {
                ParserImpl.this.states.push(new ParseBlockMappingKey());
                return ParserImpl.this.parseBlockNodeOrIndentlessSequence();
            }
            Production unused3 = ParserImpl.this.state = new ParseBlockMappingKey();
            return ParserImpl.this.processEmptyScalar(ParserImpl.this.scanner.peekToken().getStartMark());
        }
    }

    private class ParseBlockMappingValueComment implements Production {
        List<CommentToken> tokens;

        private ParseBlockMappingValueComment() {
            this.tokens = new LinkedList();
        }

        public Event produce() {
            if (ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                this.tokens.add((CommentToken) ParserImpl.this.scanner.getToken());
                return produce();
            }
            if (ParserImpl.this.scanner.checkToken(Token.ID.Key, Token.ID.Value, Token.ID.BlockEnd)) {
                Production unused = ParserImpl.this.state = new ParseBlockMappingValueCommentList(this.tokens);
                return ParserImpl.this.processEmptyScalar(ParserImpl.this.scanner.peekToken().getStartMark());
            } else if (!this.tokens.isEmpty()) {
                return ParserImpl.this.produceCommentEvent(this.tokens.remove(0));
            } else {
                ParserImpl.this.states.push(new ParseBlockMappingKey());
                return ParserImpl.this.parseBlockNodeOrIndentlessSequence();
            }
        }
    }

    private class ParseBlockMappingValueCommentList implements Production {
        List<CommentToken> tokens;

        public ParseBlockMappingValueCommentList(List<CommentToken> tokens2) {
            this.tokens = tokens2;
        }

        public Event produce() {
            if (!this.tokens.isEmpty()) {
                return ParserImpl.this.produceCommentEvent(this.tokens.remove(0));
            }
            return new ParseBlockMappingKey().produce();
        }
    }

    private class ParseFlowSequenceFirstEntry implements Production {
        private ParseFlowSequenceFirstEntry() {
        }

        public Event produce() {
            ParserImpl.this.marks.push(ParserImpl.this.scanner.getToken().getStartMark());
            return new ParseFlowSequenceEntry(true).produce();
        }
    }

    private class ParseFlowSequenceEntry implements Production {
        private final boolean first;

        public ParseFlowSequenceEntry(boolean first2) {
            this.first = first2;
        }

        public Event produce() {
            if (ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                Production unused = ParserImpl.this.state = new ParseFlowSequenceEntry(this.first);
                return ParserImpl.this.produceCommentEvent((CommentToken) ParserImpl.this.scanner.getToken());
            }
            if (!ParserImpl.this.scanner.checkToken(Token.ID.FlowSequenceEnd)) {
                if (!this.first) {
                    if (ParserImpl.this.scanner.checkToken(Token.ID.FlowEntry)) {
                        ParserImpl.this.scanner.getToken();
                        if (ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                            Production unused2 = ParserImpl.this.state = new ParseFlowSequenceEntry(true);
                            return ParserImpl.this.produceCommentEvent((CommentToken) ParserImpl.this.scanner.getToken());
                        }
                    } else {
                        Token token = ParserImpl.this.scanner.peekToken();
                        throw new ParserException("while parsing a flow sequence", (Mark) ParserImpl.this.marks.pop(), "expected ',' or ']', but got " + token.getTokenId(), token.getStartMark());
                    }
                }
                if (ParserImpl.this.scanner.checkToken(Token.ID.Key)) {
                    Token token2 = ParserImpl.this.scanner.peekToken();
                    Event event = new MappingStartEvent((String) null, (String) null, true, token2.getStartMark(), token2.getEndMark(), DumperOptions.FlowStyle.FLOW);
                    Production unused3 = ParserImpl.this.state = new ParseFlowSequenceEntryMappingKey();
                    return event;
                }
                if (!ParserImpl.this.scanner.checkToken(Token.ID.FlowSequenceEnd)) {
                    ParserImpl.this.states.push(new ParseFlowSequenceEntry(false));
                    return ParserImpl.this.parseFlowNode();
                }
            }
            Token token3 = ParserImpl.this.scanner.getToken();
            Event event2 = new SequenceEndEvent(token3.getStartMark(), token3.getEndMark());
            if (!ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                Production unused4 = ParserImpl.this.state = (Production) ParserImpl.this.states.pop();
            } else {
                Production unused5 = ParserImpl.this.state = new ParseFlowEndComment();
            }
            ParserImpl.this.marks.pop();
            return event2;
        }
    }

    private class ParseFlowEndComment implements Production {
        private ParseFlowEndComment() {
        }

        public Event produce() {
            Event event = ParserImpl.this.produceCommentEvent((CommentToken) ParserImpl.this.scanner.getToken());
            if (!ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                Production unused = ParserImpl.this.state = (Production) ParserImpl.this.states.pop();
            }
            return event;
        }
    }

    private class ParseFlowSequenceEntryMappingKey implements Production {
        private ParseFlowSequenceEntryMappingKey() {
        }

        public Event produce() {
            Token token = ParserImpl.this.scanner.getToken();
            if (!ParserImpl.this.scanner.checkToken(Token.ID.Value, Token.ID.FlowEntry, Token.ID.FlowSequenceEnd)) {
                ParserImpl.this.states.push(new ParseFlowSequenceEntryMappingValue());
                return ParserImpl.this.parseFlowNode();
            }
            Production unused = ParserImpl.this.state = new ParseFlowSequenceEntryMappingValue();
            return ParserImpl.this.processEmptyScalar(token.getEndMark());
        }
    }

    private class ParseFlowSequenceEntryMappingValue implements Production {
        private ParseFlowSequenceEntryMappingValue() {
        }

        public Event produce() {
            if (ParserImpl.this.scanner.checkToken(Token.ID.Value)) {
                Token token = ParserImpl.this.scanner.getToken();
                if (!ParserImpl.this.scanner.checkToken(Token.ID.FlowEntry, Token.ID.FlowSequenceEnd)) {
                    ParserImpl.this.states.push(new ParseFlowSequenceEntryMappingEnd());
                    return ParserImpl.this.parseFlowNode();
                }
                Production unused = ParserImpl.this.state = new ParseFlowSequenceEntryMappingEnd();
                return ParserImpl.this.processEmptyScalar(token.getEndMark());
            }
            Production unused2 = ParserImpl.this.state = new ParseFlowSequenceEntryMappingEnd();
            return ParserImpl.this.processEmptyScalar(ParserImpl.this.scanner.peekToken().getStartMark());
        }
    }

    private class ParseFlowSequenceEntryMappingEnd implements Production {
        private ParseFlowSequenceEntryMappingEnd() {
        }

        public Event produce() {
            Production unused = ParserImpl.this.state = new ParseFlowSequenceEntry(false);
            Token token = ParserImpl.this.scanner.peekToken();
            return new MappingEndEvent(token.getStartMark(), token.getEndMark());
        }
    }

    private class ParseFlowMappingFirstKey implements Production {
        private ParseFlowMappingFirstKey() {
        }

        public Event produce() {
            ParserImpl.this.marks.push(ParserImpl.this.scanner.getToken().getStartMark());
            return new ParseFlowMappingKey(true).produce();
        }
    }

    private class ParseFlowMappingKey implements Production {
        private final boolean first;

        public ParseFlowMappingKey(boolean first2) {
            this.first = first2;
        }

        public Event produce() {
            if (ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                Production unused = ParserImpl.this.state = new ParseFlowMappingKey(this.first);
                return ParserImpl.this.produceCommentEvent((CommentToken) ParserImpl.this.scanner.getToken());
            }
            if (!ParserImpl.this.scanner.checkToken(Token.ID.FlowMappingEnd)) {
                if (!this.first) {
                    if (ParserImpl.this.scanner.checkToken(Token.ID.FlowEntry)) {
                        ParserImpl.this.scanner.getToken();
                        if (ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                            Production unused2 = ParserImpl.this.state = new ParseFlowMappingKey(true);
                            return ParserImpl.this.produceCommentEvent((CommentToken) ParserImpl.this.scanner.getToken());
                        }
                    } else {
                        Token token = ParserImpl.this.scanner.peekToken();
                        throw new ParserException("while parsing a flow mapping", (Mark) ParserImpl.this.marks.pop(), "expected ',' or '}', but got " + token.getTokenId(), token.getStartMark());
                    }
                }
                if (ParserImpl.this.scanner.checkToken(Token.ID.Key)) {
                    Token token2 = ParserImpl.this.scanner.getToken();
                    if (!ParserImpl.this.scanner.checkToken(Token.ID.Value, Token.ID.FlowEntry, Token.ID.FlowMappingEnd)) {
                        ParserImpl.this.states.push(new ParseFlowMappingValue());
                        return ParserImpl.this.parseFlowNode();
                    }
                    Production unused3 = ParserImpl.this.state = new ParseFlowMappingValue();
                    return ParserImpl.this.processEmptyScalar(token2.getEndMark());
                }
                if (!ParserImpl.this.scanner.checkToken(Token.ID.FlowMappingEnd)) {
                    ParserImpl.this.states.push(new ParseFlowMappingEmptyValue());
                    return ParserImpl.this.parseFlowNode();
                }
            }
            Token token3 = ParserImpl.this.scanner.getToken();
            Event event = new MappingEndEvent(token3.getStartMark(), token3.getEndMark());
            ParserImpl.this.marks.pop();
            if (!ParserImpl.this.scanner.checkToken(Token.ID.Comment)) {
                Production unused4 = ParserImpl.this.state = (Production) ParserImpl.this.states.pop();
            } else {
                Production unused5 = ParserImpl.this.state = new ParseFlowEndComment();
            }
            return event;
        }
    }

    private class ParseFlowMappingValue implements Production {
        private ParseFlowMappingValue() {
        }

        public Event produce() {
            if (ParserImpl.this.scanner.checkToken(Token.ID.Value)) {
                Token token = ParserImpl.this.scanner.getToken();
                if (!ParserImpl.this.scanner.checkToken(Token.ID.FlowEntry, Token.ID.FlowMappingEnd)) {
                    ParserImpl.this.states.push(new ParseFlowMappingKey(false));
                    return ParserImpl.this.parseFlowNode();
                }
                Production unused = ParserImpl.this.state = new ParseFlowMappingKey(false);
                return ParserImpl.this.processEmptyScalar(token.getEndMark());
            }
            Production unused2 = ParserImpl.this.state = new ParseFlowMappingKey(false);
            return ParserImpl.this.processEmptyScalar(ParserImpl.this.scanner.peekToken().getStartMark());
        }
    }

    private class ParseFlowMappingEmptyValue implements Production {
        private ParseFlowMappingEmptyValue() {
        }

        public Event produce() {
            Production unused = ParserImpl.this.state = new ParseFlowMappingKey(false);
            return ParserImpl.this.processEmptyScalar(ParserImpl.this.scanner.peekToken().getStartMark());
        }
    }

    /* access modifiers changed from: private */
    public Event processEmptyScalar(Mark mark) {
        return new ScalarEvent((String) null, (String) null, new ImplicitTuple(true, false), "", mark, mark, DumperOptions.ScalarStyle.PLAIN);
    }
}
