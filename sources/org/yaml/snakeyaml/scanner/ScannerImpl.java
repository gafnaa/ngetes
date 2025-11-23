package org.yaml.snakeyaml.scanner;

import androidx.core.text.HtmlCompat;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import kotlin.text.Typography;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.comments.CommentType;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.reader.StreamReader;
import org.yaml.snakeyaml.tokens.AliasToken;
import org.yaml.snakeyaml.tokens.AnchorToken;
import org.yaml.snakeyaml.tokens.BlockEndToken;
import org.yaml.snakeyaml.tokens.BlockEntryToken;
import org.yaml.snakeyaml.tokens.BlockMappingStartToken;
import org.yaml.snakeyaml.tokens.BlockSequenceStartToken;
import org.yaml.snakeyaml.tokens.CommentToken;
import org.yaml.snakeyaml.tokens.DirectiveToken;
import org.yaml.snakeyaml.tokens.DocumentEndToken;
import org.yaml.snakeyaml.tokens.DocumentStartToken;
import org.yaml.snakeyaml.tokens.FlowEntryToken;
import org.yaml.snakeyaml.tokens.FlowMappingEndToken;
import org.yaml.snakeyaml.tokens.FlowMappingStartToken;
import org.yaml.snakeyaml.tokens.FlowSequenceEndToken;
import org.yaml.snakeyaml.tokens.FlowSequenceStartToken;
import org.yaml.snakeyaml.tokens.KeyToken;
import org.yaml.snakeyaml.tokens.ScalarToken;
import org.yaml.snakeyaml.tokens.StreamEndToken;
import org.yaml.snakeyaml.tokens.StreamStartToken;
import org.yaml.snakeyaml.tokens.TagToken;
import org.yaml.snakeyaml.tokens.TagTuple;
import org.yaml.snakeyaml.tokens.Token;
import org.yaml.snakeyaml.tokens.ValueToken;
import org.yaml.snakeyaml.util.ArrayStack;
import org.yaml.snakeyaml.util.UriEncoder;

public final class ScannerImpl implements Scanner {
    public static final Map<Character, Integer> ESCAPE_CODES = new HashMap();
    public static final Map<Character, String> ESCAPE_REPLACEMENTS = new HashMap();
    private static final Pattern NOT_HEXA = Pattern.compile("[^0-9A-Fa-f]");
    private boolean allowSimpleKey;
    private boolean done;
    private int flowLevel;
    private int indent;
    private final ArrayStack<Integer> indents;
    private Token lastToken;
    private final LoaderOptions loaderOptions;
    private boolean parseComments;
    private final Map<Integer, SimpleKey> possibleSimpleKeys;
    private final StreamReader reader;
    private final List<Token> tokens;
    private int tokensTaken;

    static {
        ESCAPE_REPLACEMENTS.put('0', "\u0000");
        ESCAPE_REPLACEMENTS.put('a', "\u0007");
        ESCAPE_REPLACEMENTS.put('b', "\b");
        ESCAPE_REPLACEMENTS.put('t', "\t");
        ESCAPE_REPLACEMENTS.put('n', "\n");
        ESCAPE_REPLACEMENTS.put('v', "\u000b");
        ESCAPE_REPLACEMENTS.put('f', "\f");
        ESCAPE_REPLACEMENTS.put('r', "\r");
        ESCAPE_REPLACEMENTS.put('e', "\u001b");
        ESCAPE_REPLACEMENTS.put(' ', " ");
        ESCAPE_REPLACEMENTS.put(Character.valueOf(Typography.quote), "\"");
        ESCAPE_REPLACEMENTS.put('\\', "\\");
        ESCAPE_REPLACEMENTS.put('N', "");
        ESCAPE_REPLACEMENTS.put('_', " ");
        ESCAPE_REPLACEMENTS.put('L', " ");
        ESCAPE_REPLACEMENTS.put('P', " ");
        ESCAPE_CODES.put('x', 2);
        ESCAPE_CODES.put('u', 4);
        ESCAPE_CODES.put('U', 8);
    }

    @Deprecated
    public ScannerImpl(StreamReader reader2) {
        this(reader2, new LoaderOptions());
    }

    public ScannerImpl(StreamReader reader2, LoaderOptions options) {
        this.done = false;
        this.flowLevel = 0;
        this.tokensTaken = 0;
        this.indent = -1;
        this.allowSimpleKey = true;
        this.parseComments = options.isProcessComments();
        this.reader = reader2;
        this.tokens = new ArrayList(100);
        this.indents = new ArrayStack<>(10);
        this.possibleSimpleKeys = new LinkedHashMap();
        this.loaderOptions = options;
        fetchStreamStart();
    }

    @Deprecated
    public ScannerImpl setParseComments(boolean parseComments2) {
        this.parseComments = parseComments2;
        return this;
    }

    @Deprecated
    public boolean isParseComments() {
        return this.parseComments;
    }

    public boolean checkToken(Token.ID... choices) {
        while (needMoreTokens()) {
            fetchMoreTokens();
        }
        if (!this.tokens.isEmpty()) {
            if (choices.length == 0) {
                return true;
            }
            Token.ID first = this.tokens.get(0).getTokenId();
            for (Token.ID id : choices) {
                if (first == id) {
                    return true;
                }
            }
        }
        return false;
    }

    public Token peekToken() {
        while (needMoreTokens()) {
            fetchMoreTokens();
        }
        return this.tokens.get(0);
    }

    public Token getToken() {
        this.tokensTaken++;
        return this.tokens.remove(0);
    }

    private void addToken(Token token) {
        this.lastToken = token;
        this.tokens.add(token);
    }

    private void addToken(int index, Token token) {
        if (index == this.tokens.size()) {
            this.lastToken = token;
        }
        this.tokens.add(index, token);
    }

    private void addAllTokens(List<Token> tokens2) {
        this.lastToken = tokens2.get(tokens2.size() - 1);
        this.tokens.addAll(tokens2);
    }

    private boolean needMoreTokens() {
        if (this.done) {
            return false;
        }
        if (this.tokens.isEmpty()) {
            return true;
        }
        stalePossibleSimpleKeys();
        if (nextPossibleSimpleKey() == this.tokensTaken) {
            return true;
        }
        return false;
    }

    private void fetchMoreTokens() {
        if (this.reader.getIndex() <= this.loaderOptions.getCodePointLimit()) {
            scanToNextToken();
            stalePossibleSimpleKeys();
            unwindIndent(this.reader.getColumn());
            int c = this.reader.peek();
            switch (c) {
                case 0:
                    fetchStreamEnd();
                    return;
                case 33:
                    fetchTag();
                    return;
                case 34:
                    fetchDouble();
                    return;
                case 37:
                    if (checkDirective()) {
                        fetchDirective();
                        return;
                    }
                    break;
                case 38:
                    fetchAnchor();
                    return;
                case 39:
                    fetchSingle();
                    return;
                case 42:
                    fetchAlias();
                    return;
                case 44:
                    fetchFlowEntry();
                    return;
                case 45:
                    if (checkDocumentStart()) {
                        fetchDocumentStart();
                        return;
                    } else if (checkBlockEntry()) {
                        fetchBlockEntry();
                        return;
                    }
                    break;
                case 46:
                    if (checkDocumentEnd()) {
                        fetchDocumentEnd();
                        return;
                    }
                    break;
                case 58:
                    if (checkValue()) {
                        fetchValue();
                        return;
                    }
                    break;
                case 62:
                    if (this.flowLevel == 0) {
                        fetchFolded();
                        return;
                    }
                    break;
                case HtmlCompat.FROM_HTML_MODE_COMPACT /*63*/:
                    if (checkKey()) {
                        fetchKey();
                        return;
                    }
                    break;
                case 91:
                    fetchFlowSequenceStart();
                    return;
                case 93:
                    fetchFlowSequenceEnd();
                    return;
                case 123:
                    fetchFlowMappingStart();
                    return;
                case 124:
                    if (this.flowLevel == 0) {
                        fetchLiteral();
                        return;
                    }
                    break;
                case 125:
                    fetchFlowMappingEnd();
                    return;
            }
            if (checkPlain()) {
                fetchPlain();
                return;
            }
            String chRepresentation = escapeChar(String.valueOf(Character.toChars(c)));
            if (c == 9) {
                chRepresentation = chRepresentation + "(TAB)";
            }
            throw new ScannerException("while scanning for the next token", (Mark) null, String.format("found character '%s' that cannot start any token. (Do not use %s for indentation)", new Object[]{chRepresentation, chRepresentation}), this.reader.getMark());
        }
        throw new YAMLException("The incoming YAML document exceeds the limit: " + this.loaderOptions.getCodePointLimit() + " code points.");
    }

    private String escapeChar(String chRepresentation) {
        for (Character s : ESCAPE_REPLACEMENTS.keySet()) {
            if (ESCAPE_REPLACEMENTS.get(s).equals(chRepresentation)) {
                return "\\" + s;
            }
        }
        return chRepresentation;
    }

    private int nextPossibleSimpleKey() {
        if (!this.possibleSimpleKeys.isEmpty()) {
            return this.possibleSimpleKeys.values().iterator().next().getTokenNumber();
        }
        return -1;
    }

    private void stalePossibleSimpleKeys() {
        if (!this.possibleSimpleKeys.isEmpty()) {
            Iterator<SimpleKey> iterator = this.possibleSimpleKeys.values().iterator();
            while (iterator.hasNext()) {
                SimpleKey key = iterator.next();
                if (key.getLine() != this.reader.getLine() || this.reader.getIndex() - key.getIndex() > 1024) {
                    if (!key.isRequired()) {
                        iterator.remove();
                    } else {
                        throw new ScannerException("while scanning a simple key", key.getMark(), "could not find expected ':'", this.reader.getMark());
                    }
                }
            }
        }
    }

    private void savePossibleSimpleKey() {
        boolean required = this.flowLevel == 0 && this.indent == this.reader.getColumn();
        if (!this.allowSimpleKey && required) {
            throw new YAMLException("A simple key is required only if it is the first token in the current line");
        } else if (this.allowSimpleKey) {
            removePossibleSimpleKey();
            this.possibleSimpleKeys.put(Integer.valueOf(this.flowLevel), new SimpleKey(this.tokensTaken + this.tokens.size(), required, this.reader.getIndex(), this.reader.getLine(), this.reader.getColumn(), this.reader.getMark()));
        }
    }

    private void removePossibleSimpleKey() {
        SimpleKey key = this.possibleSimpleKeys.remove(Integer.valueOf(this.flowLevel));
        if (key != null && key.isRequired()) {
            throw new ScannerException("while scanning a simple key", key.getMark(), "could not find expected ':'", this.reader.getMark());
        }
    }

    private void unwindIndent(int col) {
        if (this.flowLevel == 0) {
            while (this.indent > col) {
                Mark mark = this.reader.getMark();
                this.indent = this.indents.pop().intValue();
                addToken(new BlockEndToken(mark, mark));
            }
        }
    }

    private boolean addIndent(int column) {
        if (this.indent >= column) {
            return false;
        }
        this.indents.push(Integer.valueOf(this.indent));
        this.indent = column;
        return true;
    }

    private void fetchStreamStart() {
        Mark mark = this.reader.getMark();
        addToken(new StreamStartToken(mark, mark));
    }

    private void fetchStreamEnd() {
        unwindIndent(-1);
        removePossibleSimpleKey();
        this.allowSimpleKey = false;
        this.possibleSimpleKeys.clear();
        Mark mark = this.reader.getMark();
        addToken(new StreamEndToken(mark, mark));
        this.done = true;
    }

    private void fetchDirective() {
        unwindIndent(-1);
        removePossibleSimpleKey();
        this.allowSimpleKey = false;
        addAllTokens(scanDirective());
    }

    private void fetchDocumentStart() {
        fetchDocumentIndicator(true);
    }

    private void fetchDocumentEnd() {
        fetchDocumentIndicator(false);
    }

    private void fetchDocumentIndicator(boolean isDocumentStart) {
        Token token;
        unwindIndent(-1);
        removePossibleSimpleKey();
        this.allowSimpleKey = false;
        Mark startMark = this.reader.getMark();
        this.reader.forward(3);
        Mark endMark = this.reader.getMark();
        if (isDocumentStart) {
            token = new DocumentStartToken(startMark, endMark);
        } else {
            token = new DocumentEndToken(startMark, endMark);
        }
        addToken(token);
    }

    private void fetchFlowSequenceStart() {
        fetchFlowCollectionStart(false);
    }

    private void fetchFlowMappingStart() {
        fetchFlowCollectionStart(true);
    }

    private void fetchFlowCollectionStart(boolean isMappingStart) {
        Token token;
        savePossibleSimpleKey();
        this.flowLevel++;
        this.allowSimpleKey = true;
        Mark startMark = this.reader.getMark();
        this.reader.forward(1);
        Mark endMark = this.reader.getMark();
        if (isMappingStart) {
            token = new FlowMappingStartToken(startMark, endMark);
        } else {
            token = new FlowSequenceStartToken(startMark, endMark);
        }
        addToken(token);
    }

    private void fetchFlowSequenceEnd() {
        fetchFlowCollectionEnd(false);
    }

    private void fetchFlowMappingEnd() {
        fetchFlowCollectionEnd(true);
    }

    private void fetchFlowCollectionEnd(boolean isMappingEnd) {
        Token token;
        removePossibleSimpleKey();
        this.flowLevel--;
        this.allowSimpleKey = false;
        Mark startMark = this.reader.getMark();
        this.reader.forward();
        Mark endMark = this.reader.getMark();
        if (isMappingEnd) {
            token = new FlowMappingEndToken(startMark, endMark);
        } else {
            token = new FlowSequenceEndToken(startMark, endMark);
        }
        addToken(token);
    }

    private void fetchFlowEntry() {
        this.allowSimpleKey = true;
        removePossibleSimpleKey();
        Mark startMark = this.reader.getMark();
        this.reader.forward();
        addToken(new FlowEntryToken(startMark, this.reader.getMark()));
    }

    private void fetchBlockEntry() {
        if (this.flowLevel == 0) {
            if (!this.allowSimpleKey) {
                throw new ScannerException((String) null, (Mark) null, "sequence entries are not allowed here", this.reader.getMark());
            } else if (addIndent(this.reader.getColumn())) {
                Mark mark = this.reader.getMark();
                addToken(new BlockSequenceStartToken(mark, mark));
            }
        }
        this.allowSimpleKey = true;
        removePossibleSimpleKey();
        Mark startMark = this.reader.getMark();
        this.reader.forward();
        addToken(new BlockEntryToken(startMark, this.reader.getMark()));
    }

    private void fetchKey() {
        if (this.flowLevel == 0) {
            if (!this.allowSimpleKey) {
                throw new ScannerException((String) null, (Mark) null, "mapping keys are not allowed here", this.reader.getMark());
            } else if (addIndent(this.reader.getColumn())) {
                Mark mark = this.reader.getMark();
                addToken(new BlockMappingStartToken(mark, mark));
            }
        }
        this.allowSimpleKey = this.flowLevel == 0;
        removePossibleSimpleKey();
        Mark startMark = this.reader.getMark();
        this.reader.forward();
        addToken(new KeyToken(startMark, this.reader.getMark()));
    }

    private void fetchValue() {
        SimpleKey key = this.possibleSimpleKeys.remove(Integer.valueOf(this.flowLevel));
        boolean z = false;
        if (key != null) {
            addToken(key.getTokenNumber() - this.tokensTaken, new KeyToken(key.getMark(), key.getMark()));
            if (this.flowLevel == 0 && addIndent(key.getColumn())) {
                addToken(key.getTokenNumber() - this.tokensTaken, new BlockMappingStartToken(key.getMark(), key.getMark()));
            }
            this.allowSimpleKey = false;
        } else if (this.flowLevel != 0 || this.allowSimpleKey) {
            if (this.flowLevel == 0 && addIndent(this.reader.getColumn())) {
                Mark mark = this.reader.getMark();
                addToken(new BlockMappingStartToken(mark, mark));
            }
            if (this.flowLevel == 0) {
                z = true;
            }
            this.allowSimpleKey = z;
            removePossibleSimpleKey();
        } else {
            throw new ScannerException((String) null, (Mark) null, "mapping values are not allowed here", this.reader.getMark());
        }
        Mark startMark = this.reader.getMark();
        this.reader.forward();
        addToken(new ValueToken(startMark, this.reader.getMark()));
    }

    private void fetchAlias() {
        savePossibleSimpleKey();
        this.allowSimpleKey = false;
        addToken(scanAnchor(false));
    }

    private void fetchAnchor() {
        savePossibleSimpleKey();
        this.allowSimpleKey = false;
        addToken(scanAnchor(true));
    }

    private void fetchTag() {
        savePossibleSimpleKey();
        this.allowSimpleKey = false;
        addToken(scanTag());
    }

    private void fetchLiteral() {
        fetchBlockScalar('|');
    }

    private void fetchFolded() {
        fetchBlockScalar(Typography.greater);
    }

    private void fetchBlockScalar(char style) {
        this.allowSimpleKey = true;
        removePossibleSimpleKey();
        addAllTokens(scanBlockScalar(style));
    }

    private void fetchSingle() {
        fetchFlowScalar('\'');
    }

    private void fetchDouble() {
        fetchFlowScalar(Typography.quote);
    }

    private void fetchFlowScalar(char style) {
        savePossibleSimpleKey();
        this.allowSimpleKey = false;
        addToken(scanFlowScalar(style));
    }

    private void fetchPlain() {
        savePossibleSimpleKey();
        this.allowSimpleKey = false;
        addToken(scanPlain());
    }

    private boolean checkDirective() {
        return this.reader.getColumn() == 0;
    }

    private boolean checkDocumentStart() {
        if (this.reader.getColumn() != 0 || !"---".equals(this.reader.prefix(3)) || !Constant.NULL_BL_T_LINEBR.has(this.reader.peek(3))) {
            return false;
        }
        return true;
    }

    private boolean checkDocumentEnd() {
        if (this.reader.getColumn() != 0 || !"...".equals(this.reader.prefix(3)) || !Constant.NULL_BL_T_LINEBR.has(this.reader.peek(3))) {
            return false;
        }
        return true;
    }

    private boolean checkBlockEntry() {
        return Constant.NULL_BL_T_LINEBR.has(this.reader.peek(1));
    }

    private boolean checkKey() {
        if (this.flowLevel != 0) {
            return true;
        }
        return Constant.NULL_BL_T_LINEBR.has(this.reader.peek(1));
    }

    private boolean checkValue() {
        if (this.flowLevel != 0) {
            return true;
        }
        return Constant.NULL_BL_T_LINEBR.has(this.reader.peek(1));
    }

    private boolean checkPlain() {
        int c = this.reader.peek();
        if (Constant.NULL_BL_T_LINEBR.hasNo(c, "-?:,[]{}#&*!|>'\"%@`")) {
            return true;
        }
        if (Constant.NULL_BL_T_LINEBR.hasNo(this.reader.peek(1))) {
            if (c == 45) {
                return true;
            }
            if (this.flowLevel != 0 || "?:".indexOf(c) == -1) {
                return false;
            }
            return true;
        }
        return false;
    }

    private void scanToNextToken() {
        CommentType type;
        if (this.reader.getIndex() == 0 && this.reader.peek() == 65279) {
            this.reader.forward();
        }
        boolean found = false;
        int inlineStartColumn = -1;
        while (!found) {
            Mark startMark = this.reader.getMark();
            int columnBeforeComment = this.reader.getColumn();
            boolean commentSeen = false;
            int ff = 0;
            while (this.reader.peek(ff) == 32) {
                ff++;
            }
            if (ff > 0) {
                this.reader.forward(ff);
            }
            if (this.reader.peek() == 35) {
                commentSeen = true;
                if (columnBeforeComment != 0 && (this.lastToken == null || this.lastToken.getTokenId() != Token.ID.BlockEntry)) {
                    type = CommentType.IN_LINE;
                    inlineStartColumn = this.reader.getColumn();
                } else if (inlineStartColumn == this.reader.getColumn()) {
                    type = CommentType.IN_LINE;
                } else {
                    inlineStartColumn = -1;
                    type = CommentType.BLOCK;
                }
                CommentToken token = scanComment(type);
                if (this.parseComments) {
                    addToken(token);
                }
            }
            String breaks = scanLineBreak();
            if (breaks.length() != 0) {
                if (this.parseComments && !commentSeen && columnBeforeComment == 0) {
                    addToken(new CommentToken(CommentType.BLANK_LINE, breaks, startMark, this.reader.getMark()));
                }
                if (this.flowLevel == 0) {
                    this.allowSimpleKey = true;
                }
            } else {
                found = true;
            }
        }
    }

    private CommentToken scanComment(CommentType type) {
        Mark startMark = this.reader.getMark();
        this.reader.forward();
        int length = 0;
        while (Constant.NULL_OR_LINEBR.hasNo(this.reader.peek(length))) {
            length++;
        }
        return new CommentToken(type, this.reader.prefixForward(length), startMark, this.reader.getMark());
    }

    private List<Token> scanDirective() {
        Mark endMark;
        Mark startMark = this.reader.getMark();
        this.reader.forward();
        String name = scanDirectiveName(startMark);
        List list = null;
        if ("YAML".equals(name)) {
            list = scanYamlDirectiveValue(startMark);
            endMark = this.reader.getMark();
        } else if ("TAG".equals(name)) {
            list = scanTagDirectiveValue(startMark);
            endMark = this.reader.getMark();
        } else {
            endMark = this.reader.getMark();
            int ff = 0;
            while (Constant.NULL_OR_LINEBR.hasNo(this.reader.peek(ff))) {
                ff++;
            }
            if (ff > 0) {
                this.reader.forward(ff);
            }
        }
        return makeTokenList(new DirectiveToken(name, list, startMark, endMark), scanDirectiveIgnoredLine(startMark));
    }

    private String scanDirectiveName(Mark startMark) {
        int length = 0;
        int c = this.reader.peek(0);
        while (Constant.ALPHA.has(c)) {
            length++;
            c = this.reader.peek(length);
        }
        if (length != 0) {
            String value = this.reader.prefixForward(length);
            int c2 = this.reader.peek();
            if (!Constant.NULL_BL_LINEBR.hasNo(c2)) {
                return value;
            }
            throw new ScannerException("while scanning a directive", startMark, "expected alphabetic or numeric character, but found " + String.valueOf(Character.toChars(c2)) + "(" + c2 + ")", this.reader.getMark());
        }
        throw new ScannerException("while scanning a directive", startMark, "expected alphabetic or numeric character, but found " + String.valueOf(Character.toChars(c)) + "(" + c + ")", this.reader.getMark());
    }

    private List<Integer> scanYamlDirectiveValue(Mark startMark) {
        while (this.reader.peek() == 32) {
            this.reader.forward();
        }
        Integer major = scanYamlDirectiveNumber(startMark);
        int c = this.reader.peek();
        if (c == 46) {
            this.reader.forward();
            Integer minor = scanYamlDirectiveNumber(startMark);
            int c2 = this.reader.peek();
            if (!Constant.NULL_BL_LINEBR.hasNo(c2)) {
                List<Integer> result = new ArrayList<>(2);
                result.add(major);
                result.add(minor);
                return result;
            }
            throw new ScannerException("while scanning a directive", startMark, "expected a digit or ' ', but found " + String.valueOf(Character.toChars(c2)) + "(" + c2 + ")", this.reader.getMark());
        }
        throw new ScannerException("while scanning a directive", startMark, "expected a digit or '.', but found " + String.valueOf(Character.toChars(c)) + "(" + c + ")", this.reader.getMark());
    }

    private Integer scanYamlDirectiveNumber(Mark startMark) {
        int c = this.reader.peek();
        if (Character.isDigit(c)) {
            int length = 0;
            while (Character.isDigit(this.reader.peek(length))) {
                length++;
            }
            return Integer.valueOf(Integer.parseInt(this.reader.prefixForward(length)));
        }
        throw new ScannerException("while scanning a directive", startMark, "expected a digit, but found " + String.valueOf(Character.toChars(c)) + "(" + c + ")", this.reader.getMark());
    }

    private List<String> scanTagDirectiveValue(Mark startMark) {
        while (this.reader.peek() == 32) {
            this.reader.forward();
        }
        String handle = scanTagDirectiveHandle(startMark);
        while (this.reader.peek() == 32) {
            this.reader.forward();
        }
        String prefix = scanTagDirectivePrefix(startMark);
        List<String> result = new ArrayList<>(2);
        result.add(handle);
        result.add(prefix);
        return result;
    }

    private String scanTagDirectiveHandle(Mark startMark) {
        String value = scanTagHandle("directive", startMark);
        int c = this.reader.peek();
        if (c == 32) {
            return value;
        }
        throw new ScannerException("while scanning a directive", startMark, "expected ' ', but found " + String.valueOf(Character.toChars(c)) + "(" + c + ")", this.reader.getMark());
    }

    private String scanTagDirectivePrefix(Mark startMark) {
        String value = scanTagUri("directive", startMark);
        int c = this.reader.peek();
        if (!Constant.NULL_BL_LINEBR.hasNo(c)) {
            return value;
        }
        throw new ScannerException("while scanning a directive", startMark, "expected ' ', but found " + String.valueOf(Character.toChars(c)) + "(" + c + ")", this.reader.getMark());
    }

    private CommentToken scanDirectiveIgnoredLine(Mark startMark) {
        while (this.reader.peek() == 32) {
            this.reader.forward();
        }
        CommentToken commentToken = null;
        if (this.reader.peek() == 35) {
            CommentToken comment = scanComment(CommentType.IN_LINE);
            if (this.parseComments) {
                commentToken = comment;
            }
        }
        int c = this.reader.peek();
        if (scanLineBreak().length() != 0 || c == 0) {
            return commentToken;
        }
        throw new ScannerException("while scanning a directive", startMark, "expected a comment or a line break, but found " + String.valueOf(Character.toChars(c)) + "(" + c + ")", this.reader.getMark());
    }

    private Token scanAnchor(boolean isAnchor) {
        Mark startMark = this.reader.getMark();
        String name = this.reader.peek() == 42 ? "alias" : "anchor";
        this.reader.forward();
        int length = 0;
        int c = this.reader.peek(0);
        while (Constant.NULL_BL_T_LINEBR.hasNo(c, ":,[]{}/.*&")) {
            length++;
            c = this.reader.peek(length);
        }
        if (length != 0) {
            String value = this.reader.prefixForward(length);
            int c2 = this.reader.peek();
            if (!Constant.NULL_BL_T_LINEBR.hasNo(c2, "?:,]}%@`")) {
                Mark endMark = this.reader.getMark();
                if (isAnchor) {
                    return new AnchorToken(value, startMark, endMark);
                }
                return new AliasToken(value, startMark, endMark);
            }
            throw new ScannerException("while scanning an " + name, startMark, "unexpected character found " + String.valueOf(Character.toChars(c2)) + "(" + c2 + ")", this.reader.getMark());
        }
        throw new ScannerException("while scanning an " + name, startMark, "unexpected character found " + String.valueOf(Character.toChars(c)) + "(" + c + ")", this.reader.getMark());
    }

    private Token scanTag() {
        String suffix;
        Mark startMark = this.reader.getMark();
        int c = this.reader.peek(1);
        String handle = null;
        if (c == 60) {
            this.reader.forward(2);
            suffix = scanTagUri("tag", startMark);
            int c2 = this.reader.peek();
            if (c2 == 62) {
                this.reader.forward();
            } else {
                throw new ScannerException("while scanning a tag", startMark, "expected '>', but found '" + String.valueOf(Character.toChars(c2)) + "' (" + c2 + ")", this.reader.getMark());
            }
        } else if (Constant.NULL_BL_T_LINEBR.has(c)) {
            suffix = "!";
            this.reader.forward();
        } else {
            int length = 1;
            boolean useHandle = false;
            while (true) {
                if (!Constant.NULL_BL_LINEBR.hasNo(c)) {
                    break;
                } else if (c == 33) {
                    useHandle = true;
                    break;
                } else {
                    length++;
                    c = this.reader.peek(length);
                }
            }
            if (useHandle) {
                handle = scanTagHandle("tag", startMark);
            } else {
                handle = "!";
                this.reader.forward();
            }
            suffix = scanTagUri("tag", startMark);
        }
        int c3 = this.reader.peek();
        if (!Constant.NULL_BL_LINEBR.hasNo(c3)) {
            return new TagToken(new TagTuple(handle, suffix), startMark, this.reader.getMark());
        }
        throw new ScannerException("while scanning a tag", startMark, "expected ' ', but found '" + String.valueOf(Character.toChars(c3)) + "' (" + c3 + ")", this.reader.getMark());
    }

    /* JADX DEBUG: Multi-variable search result rejected for TypeSearchVarInfo{r2v0, resolved type: boolean} */
    /* JADX DEBUG: Multi-variable search result rejected for TypeSearchVarInfo{r3v0, resolved type: boolean} */
    /* JADX DEBUG: Multi-variable search result rejected for TypeSearchVarInfo{r3v1, resolved type: boolean} */
    /* JADX DEBUG: Multi-variable search result rejected for TypeSearchVarInfo{r2v1, resolved type: boolean} */
    /* JADX DEBUG: Multi-variable search result rejected for TypeSearchVarInfo{r1v13, resolved type: java.lang.Object[]} */
    /* JADX DEBUG: Multi-variable search result rejected for TypeSearchVarInfo{r2v11, resolved type: boolean} */
    /* JADX DEBUG: Multi-variable search result rejected for TypeSearchVarInfo{r3v7, resolved type: boolean} */
    /* JADX WARNING: type inference failed for: r8v4 */
    /* JADX WARNING: type inference failed for: r8v5 */
    /* JADX WARNING: Multi-variable type inference failed */
    /* Code decompiled incorrectly, please refer to instructions dump. */
    private java.util.List<org.yaml.snakeyaml.tokens.Token> scanBlockScalar(char r22) {
        /*
            r21 = this;
            r0 = r21
            r1 = 62
            r2 = 0
            r3 = 1
            r4 = r22
            if (r4 != r1) goto L_0x000c
            r1 = r3
            goto L_0x000d
        L_0x000c:
            r1 = r2
        L_0x000d:
            java.lang.StringBuilder r5 = new java.lang.StringBuilder
            r5.<init>()
            org.yaml.snakeyaml.reader.StreamReader r6 = r0.reader
            org.yaml.snakeyaml.error.Mark r10 = r6.getMark()
            org.yaml.snakeyaml.reader.StreamReader r6 = r0.reader
            r6.forward()
            org.yaml.snakeyaml.scanner.ScannerImpl$Chomping r6 = r0.scanBlockScalarIndicators(r10)
            int r13 = r6.getIncrement()
            org.yaml.snakeyaml.tokens.CommentToken r14 = r0.scanBlockScalarIgnoredLine(r10)
            int r7 = r0.indent
            int r7 = r7 + r3
            if (r7 >= r3) goto L_0x0031
            r7 = 1
            r15 = r7
            goto L_0x0032
        L_0x0031:
            r15 = r7
        L_0x0032:
            r7 = 2
            r8 = -1
            if (r13 != r8) goto L_0x004f
            java.lang.Object[] r9 = r0.scanBlockScalarIndentation()
            r11 = r9[r2]
            java.lang.String r11 = (java.lang.String) r11
            r12 = r9[r3]
            java.lang.Integer r12 = (java.lang.Integer) r12
            int r12 = r12.intValue()
            r16 = r9[r7]
            org.yaml.snakeyaml.error.Mark r16 = (org.yaml.snakeyaml.error.Mark) r16
            int r9 = java.lang.Math.max(r15, r12)
            goto L_0x005f
        L_0x004f:
            int r9 = r15 + r13
            int r9 = r9 - r3
            java.lang.Object[] r11 = r0.scanBlockScalarBreaks(r9)
            r12 = r11[r2]
            java.lang.String r12 = (java.lang.String) r12
            r16 = r11[r3]
            org.yaml.snakeyaml.error.Mark r16 = (org.yaml.snakeyaml.error.Mark) r16
            r11 = r12
        L_0x005f:
            java.lang.String r12 = ""
        L_0x0061:
            r17 = r2
            org.yaml.snakeyaml.reader.StreamReader r2 = r0.reader
            int r2 = r2.getColumn()
            if (r2 != r9) goto L_0x0103
            org.yaml.snakeyaml.reader.StreamReader r2 = r0.reader
            int r2 = r2.peek()
            if (r2 == 0) goto L_0x0103
            r5.append(r11)
            org.yaml.snakeyaml.reader.StreamReader r2 = r0.reader
            int r2 = r2.peek()
            r18 = r3
            java.lang.String r3 = " \t"
            int r2 = r3.indexOf(r2)
            if (r2 != r8) goto L_0x0089
            r2 = r18
            goto L_0x008b
        L_0x0089:
            r2 = r17
        L_0x008b:
            r19 = 0
            r7 = r19
        L_0x008f:
            org.yaml.snakeyaml.scanner.Constant r8 = org.yaml.snakeyaml.scanner.Constant.NULL_OR_LINEBR
            r20 = r1
            org.yaml.snakeyaml.reader.StreamReader r1 = r0.reader
            int r1 = r1.peek(r7)
            boolean r1 = r8.hasNo(r1)
            if (r1 == 0) goto L_0x00a5
            int r7 = r7 + 1
            r1 = r20
            r8 = -1
            goto L_0x008f
        L_0x00a5:
            org.yaml.snakeyaml.reader.StreamReader r1 = r0.reader
            java.lang.String r1 = r1.prefixForward(r7)
            r5.append(r1)
            java.lang.String r12 = r0.scanLineBreak()
            java.lang.Object[] r1 = r0.scanBlockScalarBreaks(r9)
            r8 = r1[r17]
            r11 = r8
            java.lang.String r11 = (java.lang.String) r11
            r8 = r1[r18]
            r16 = r8
            org.yaml.snakeyaml.error.Mark r16 = (org.yaml.snakeyaml.error.Mark) r16
            org.yaml.snakeyaml.reader.StreamReader r8 = r0.reader
            int r8 = r8.getColumn()
            if (r8 != r9) goto L_0x0107
            org.yaml.snakeyaml.reader.StreamReader r8 = r0.reader
            int r8 = r8.peek()
            if (r8 == 0) goto L_0x0107
            if (r20 == 0) goto L_0x00f6
            java.lang.String r8 = "\n"
            boolean r8 = r8.equals(r12)
            if (r8 == 0) goto L_0x00f6
            if (r2 == 0) goto L_0x00f6
            org.yaml.snakeyaml.reader.StreamReader r8 = r0.reader
            int r8 = r8.peek()
            int r3 = r3.indexOf(r8)
            r8 = -1
            if (r3 != r8) goto L_0x00f7
            int r3 = r11.length()
            if (r3 != 0) goto L_0x00fa
            java.lang.String r3 = " "
            r5.append(r3)
            goto L_0x00fa
        L_0x00f6:
            r8 = -1
        L_0x00f7:
            r5.append(r12)
        L_0x00fa:
            r2 = r17
            r3 = r18
            r1 = r20
            r7 = 2
            goto L_0x0061
        L_0x0103:
            r20 = r1
            r18 = r3
        L_0x0107:
            r1 = r11
            r2 = r12
            r11 = r16
            boolean r3 = r6.chompTailIsNotFalse()
            if (r3 == 0) goto L_0x0114
            r5.append(r2)
        L_0x0114:
            boolean r3 = r6.chompTailIsTrue()
            if (r3 == 0) goto L_0x011d
            r5.append(r1)
        L_0x011d:
            org.yaml.snakeyaml.tokens.ScalarToken r7 = new org.yaml.snakeyaml.tokens.ScalarToken
            java.lang.String r8 = r5.toString()
            java.lang.Character r3 = java.lang.Character.valueOf(r4)
            org.yaml.snakeyaml.DumperOptions$ScalarStyle r12 = org.yaml.snakeyaml.DumperOptions.ScalarStyle.createStyle(r3)
            r3 = r9
            r9 = 0
            r16 = r1
            r1 = 2
            r7.<init>(r8, r9, r10, r11, r12)
            org.yaml.snakeyaml.tokens.Token[] r1 = new org.yaml.snakeyaml.tokens.Token[r1]
            r1[r17] = r14
            r1[r18] = r7
            java.util.List r1 = r0.makeTokenList(r1)
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: org.yaml.snakeyaml.scanner.ScannerImpl.scanBlockScalar(char):java.util.List");
    }

    private Chomping scanBlockScalarIndicators(Mark startMark) {
        Boolean chomping;
        Boolean chomping2 = null;
        int increment = -1;
        int c = this.reader.peek();
        if (c == 45 || c == 43) {
            if (c == 43) {
                chomping = Boolean.TRUE;
            } else {
                chomping = Boolean.FALSE;
            }
            this.reader.forward();
            int c2 = this.reader.peek();
            if (Character.isDigit(c2)) {
                increment = Integer.parseInt(String.valueOf(Character.toChars(c2)));
                if (increment != 0) {
                    this.reader.forward();
                } else {
                    throw new ScannerException("while scanning a block scalar", startMark, "expected indentation indicator in the range 1-9, but found 0", this.reader.getMark());
                }
            }
        } else if (Character.isDigit(c)) {
            increment = Integer.parseInt(String.valueOf(Character.toChars(c)));
            if (increment != 0) {
                this.reader.forward();
                int c3 = this.reader.peek();
                if (c3 == 45 || c3 == 43) {
                    if (c3 == 43) {
                        chomping2 = Boolean.TRUE;
                    } else {
                        chomping2 = Boolean.FALSE;
                    }
                    this.reader.forward();
                }
            } else {
                throw new ScannerException("while scanning a block scalar", startMark, "expected indentation indicator in the range 1-9, but found 0", this.reader.getMark());
            }
        }
        int c4 = this.reader.peek();
        if (!Constant.NULL_BL_LINEBR.hasNo(c4)) {
            return new Chomping(chomping2, increment);
        }
        throw new ScannerException("while scanning a block scalar", startMark, "expected chomping or indentation indicators, but found " + String.valueOf(Character.toChars(c4)) + "(" + c4 + ")", this.reader.getMark());
    }

    private CommentToken scanBlockScalarIgnoredLine(Mark startMark) {
        while (this.reader.peek() == 32) {
            this.reader.forward();
        }
        CommentToken commentToken = null;
        if (this.reader.peek() == 35) {
            commentToken = scanComment(CommentType.IN_LINE);
        }
        int c = this.reader.peek();
        if (scanLineBreak().length() != 0 || c == 0) {
            return commentToken;
        }
        throw new ScannerException("while scanning a block scalar", startMark, "expected a comment or a line break, but found " + String.valueOf(Character.toChars(c)) + "(" + c + ")", this.reader.getMark());
    }

    private Object[] scanBlockScalarIndentation() {
        StringBuilder chunks = new StringBuilder();
        int maxIndent = 0;
        Mark endMark = this.reader.getMark();
        while (Constant.LINEBR.has(this.reader.peek(), " \r")) {
            if (this.reader.peek() != 32) {
                chunks.append(scanLineBreak());
                endMark = this.reader.getMark();
            } else {
                this.reader.forward();
                if (this.reader.getColumn() > maxIndent) {
                    maxIndent = this.reader.getColumn();
                }
            }
        }
        return new Object[]{chunks.toString(), Integer.valueOf(maxIndent), endMark};
    }

    private Object[] scanBlockScalarBreaks(int indent2) {
        StringBuilder chunks = new StringBuilder();
        Mark endMark = this.reader.getMark();
        for (int col = this.reader.getColumn(); col < indent2 && this.reader.peek() == 32; col++) {
            this.reader.forward();
        }
        while (true) {
            String scanLineBreak = scanLineBreak();
            String lineBreak = scanLineBreak;
            if (scanLineBreak.length() == 0) {
                return new Object[]{chunks.toString(), endMark};
            }
            chunks.append(lineBreak);
            endMark = this.reader.getMark();
            for (int col2 = this.reader.getColumn(); col2 < indent2 && this.reader.peek() == 32; col2++) {
                this.reader.forward();
            }
        }
    }

    private Token scanFlowScalar(char style) {
        boolean _double = style == '\"';
        StringBuilder chunks = new StringBuilder();
        Mark startMark = this.reader.getMark();
        int quote = this.reader.peek();
        this.reader.forward();
        chunks.append(scanFlowScalarNonSpaces(_double, startMark));
        while (this.reader.peek() != quote) {
            chunks.append(scanFlowScalarSpaces(startMark));
            chunks.append(scanFlowScalarNonSpaces(_double, startMark));
        }
        this.reader.forward();
        return new ScalarToken(chunks.toString(), false, startMark, this.reader.getMark(), DumperOptions.ScalarStyle.createStyle(Character.valueOf(style)));
    }

    private String scanFlowScalarNonSpaces(boolean doubleQuoted, Mark startMark) {
        StringBuilder chunks = new StringBuilder();
        while (true) {
            int length = 0;
            while (Constant.NULL_BL_T_LINEBR.hasNo(this.reader.peek(length), "'\"\\")) {
                length++;
            }
            if (length != 0) {
                chunks.append(this.reader.prefixForward(length));
            }
            int c = this.reader.peek();
            if (!doubleQuoted && c == 39 && this.reader.peek(1) == 39) {
                chunks.append("'");
                this.reader.forward(2);
            } else if ((doubleQuoted && c == 39) || (!doubleQuoted && "\"\\".indexOf(c) != -1)) {
                chunks.appendCodePoint(c);
                this.reader.forward();
            } else if (doubleQuoted && c == 92) {
                this.reader.forward();
                int c2 = this.reader.peek();
                if (!Character.isSupplementaryCodePoint(c2) && ESCAPE_REPLACEMENTS.containsKey(Character.valueOf((char) c2))) {
                    chunks.append(ESCAPE_REPLACEMENTS.get(Character.valueOf((char) c2)));
                    this.reader.forward();
                } else if (!Character.isSupplementaryCodePoint(c2) && ESCAPE_CODES.containsKey(Character.valueOf((char) c2))) {
                    int length2 = ESCAPE_CODES.get(Character.valueOf((char) c2)).intValue();
                    this.reader.forward();
                    String hex = this.reader.prefix(length2);
                    if (!NOT_HEXA.matcher(hex).find()) {
                        chunks.append(new String(Character.toChars(Integer.parseInt(hex, 16))));
                        this.reader.forward(length2);
                    } else {
                        throw new ScannerException("while scanning a double-quoted scalar", startMark, "expected escape sequence of " + length2 + " hexadecimal numbers, but found: " + hex, this.reader.getMark());
                    }
                } else if (scanLineBreak().length() != 0) {
                    chunks.append(scanFlowScalarBreaks(startMark));
                } else {
                    throw new ScannerException("while scanning a double-quoted scalar", startMark, "found unknown escape character " + String.valueOf(Character.toChars(c2)) + "(" + c2 + ")", this.reader.getMark());
                }
            }
        }
        return chunks.toString();
    }

    private String scanFlowScalarSpaces(Mark startMark) {
        StringBuilder chunks = new StringBuilder();
        int length = 0;
        while (" \t".indexOf(this.reader.peek(length)) != -1) {
            length++;
        }
        String whitespaces = this.reader.prefixForward(length);
        if (this.reader.peek() != 0) {
            String lineBreak = scanLineBreak();
            if (lineBreak.length() != 0) {
                String breaks = scanFlowScalarBreaks(startMark);
                if (!"\n".equals(lineBreak)) {
                    chunks.append(lineBreak);
                } else if (breaks.length() == 0) {
                    chunks.append(" ");
                }
                chunks.append(breaks);
            } else {
                chunks.append(whitespaces);
            }
            return chunks.toString();
        }
        throw new ScannerException("while scanning a quoted scalar", startMark, "found unexpected end of stream", this.reader.getMark());
    }

    private String scanFlowScalarBreaks(Mark startMark) {
        StringBuilder chunks = new StringBuilder();
        while (true) {
            String prefix = this.reader.prefix(3);
            if (("---".equals(prefix) || "...".equals(prefix)) && Constant.NULL_BL_T_LINEBR.has(this.reader.peek(3))) {
                throw new ScannerException("while scanning a quoted scalar", startMark, "found unexpected document separator", this.reader.getMark());
            }
            while (" \t".indexOf(this.reader.peek()) != -1) {
                this.reader.forward();
            }
            String lineBreak = scanLineBreak();
            if (lineBreak.length() == 0) {
                return chunks.toString();
            }
            chunks.append(lineBreak);
        }
    }

    private Token scanPlain() {
        StringBuilder chunks = new StringBuilder();
        Mark startMark = this.reader.getMark();
        Mark endMark = startMark;
        int indent2 = this.indent + 1;
        String spaces = "";
        while (true) {
            int length = 0;
            if (this.reader.peek() != 35) {
                while (true) {
                    int c = this.reader.peek(length);
                    if (!Constant.NULL_BL_T_LINEBR.has(c)) {
                        if (c == 58) {
                            if (Constant.NULL_BL_T_LINEBR.has(this.reader.peek(length + 1), this.flowLevel != 0 ? ",[]{}" : "")) {
                                break;
                            }
                        }
                        if (this.flowLevel != 0 && ",?[]{}".indexOf(c) != -1) {
                            break;
                        }
                        length++;
                    } else {
                        break;
                    }
                }
                if (length != 0) {
                    this.allowSimpleKey = false;
                    chunks.append(spaces);
                    chunks.append(this.reader.prefixForward(length));
                    endMark = this.reader.getMark();
                    spaces = scanPlainSpaces();
                    if (spaces.length() == 0 || this.reader.peek() == 35 || (this.flowLevel == 0 && this.reader.getColumn() < indent2)) {
                        break;
                    }
                } else {
                    break;
                }
            } else {
                break;
            }
        }
        return new ScalarToken(chunks.toString(), startMark, endMark, true);
    }

    private boolean atEndOfPlain() {
        int wsLength = 0;
        int wsColumn = this.reader.getColumn();
        while (true) {
            int peek = this.reader.peek(wsLength);
            int c = peek;
            if (peek != 0 && Constant.NULL_BL_T_LINEBR.has(c)) {
                wsLength++;
                if (Constant.LINEBR.has(c) || ((c == 13 && this.reader.peek(wsLength + 1) == 10) || c == 65279)) {
                    wsColumn = 0;
                } else {
                    wsColumn++;
                }
            }
        }
        if (this.reader.peek(wsLength) == 35 || this.reader.peek(wsLength + 1) == 0 || (this.flowLevel == 0 && wsColumn < this.indent)) {
            return true;
        }
        if (this.flowLevel != 0) {
            return false;
        }
        int extra = 1;
        while (true) {
            int peek2 = this.reader.peek(wsLength + extra);
            int c2 = peek2;
            if (peek2 == 0 || Constant.NULL_BL_T_LINEBR.has(c2)) {
                return false;
            }
            if (c2 == 58 && Constant.NULL_BL_T_LINEBR.has(this.reader.peek(wsLength + extra + 1))) {
                return true;
            }
            extra++;
        }
    }

    private String scanPlainSpaces() {
        int length = 0;
        while (true) {
            if (this.reader.peek(length) != 32 && this.reader.peek(length) != 9) {
                break;
            }
            length++;
        }
        String whitespaces = this.reader.prefixForward(length);
        String lineBreak = scanLineBreak();
        if (lineBreak.length() == 0) {
            return whitespaces;
        }
        this.allowSimpleKey = true;
        String prefix = this.reader.prefix(3);
        if ("---".equals(prefix) || ("...".equals(prefix) && Constant.NULL_BL_T_LINEBR.has(this.reader.peek(3)))) {
            return "";
        }
        if (this.parseComments && atEndOfPlain()) {
            return "";
        }
        StringBuilder breaks = new StringBuilder();
        while (true) {
            if (this.reader.peek() == 32) {
                this.reader.forward();
            } else {
                String lb = scanLineBreak();
                if (lb.length() != 0) {
                    breaks.append(lb);
                    String prefix2 = this.reader.prefix(3);
                    if ("---".equals(prefix2) || ("...".equals(prefix2) && Constant.NULL_BL_T_LINEBR.has(this.reader.peek(3)))) {
                        return "";
                    }
                } else if (!"\n".equals(lineBreak)) {
                    return lineBreak + breaks;
                } else {
                    if (breaks.length() == 0) {
                        return " ";
                    }
                    return breaks.toString();
                }
            }
        }
        return "";
    }

    private String scanTagHandle(String name, Mark startMark) {
        int c = this.reader.peek();
        if (c == 33) {
            int length = 1;
            int c2 = this.reader.peek(1);
            if (c2 != 32) {
                while (Constant.ALPHA.has(c2)) {
                    length++;
                    c2 = this.reader.peek(length);
                }
                if (c2 == 33) {
                    length++;
                } else {
                    this.reader.forward(length);
                    throw new ScannerException("while scanning a " + name, startMark, "expected '!', but found " + String.valueOf(Character.toChars(c2)) + "(" + c2 + ")", this.reader.getMark());
                }
            }
            return this.reader.prefixForward(length);
        }
        throw new ScannerException("while scanning a " + name, startMark, "expected '!', but found " + String.valueOf(Character.toChars(c)) + "(" + c + ")", this.reader.getMark());
    }

    private String scanTagUri(String name, Mark startMark) {
        StringBuilder chunks = new StringBuilder();
        int length = 0;
        int c = this.reader.peek(0);
        while (Constant.URI_CHARS.has(c)) {
            if (c == 37) {
                chunks.append(this.reader.prefixForward(length));
                length = 0;
                chunks.append(scanUriEscapes(name, startMark));
            } else {
                length++;
            }
            c = this.reader.peek(length);
        }
        if (length != 0) {
            chunks.append(this.reader.prefixForward(length));
        }
        if (chunks.length() != 0) {
            return chunks.toString();
        }
        throw new ScannerException("while scanning a " + name, startMark, "expected URI, but found " + String.valueOf(Character.toChars(c)) + "(" + c + ")", this.reader.getMark());
    }

    private String scanUriEscapes(String name, Mark startMark) {
        int length = 1;
        while (this.reader.peek(length * 3) == 37) {
            length++;
        }
        Mark beginningMark = this.reader.getMark();
        ByteBuffer buff = ByteBuffer.allocate(length);
        while (this.reader.peek() == 37) {
            this.reader.forward();
            try {
                buff.put((byte) Integer.parseInt(this.reader.prefix(2), 16));
                this.reader.forward(2);
            } catch (NumberFormatException e) {
                int c1 = this.reader.peek();
                String s1 = String.valueOf(Character.toChars(c1));
                int c2 = this.reader.peek(1);
                throw new ScannerException("while scanning a " + name, startMark, "expected URI escape sequence of 2 hexadecimal numbers, but found " + s1 + "(" + c1 + ") and " + String.valueOf(Character.toChars(c2)) + "(" + c2 + ")", this.reader.getMark());
            }
        }
        buff.flip();
        try {
            return UriEncoder.decode(buff);
        } catch (CharacterCodingException e2) {
            throw new ScannerException("while scanning a " + name, startMark, "expected URI in UTF-8: " + e2.getMessage(), beginningMark);
        }
    }

    private String scanLineBreak() {
        int c = this.reader.peek();
        if (c == 13 || c == 10 || c == 133) {
            if (c == 13 && 10 == this.reader.peek(1)) {
                this.reader.forward(2);
                return "\n";
            }
            this.reader.forward();
            return "\n";
        } else if (c != 8232 && c != 8233) {
            return "";
        } else {
            this.reader.forward();
            return String.valueOf(Character.toChars(c));
        }
    }

    private List<Token> makeTokenList(Token... tokens2) {
        List<Token> tokenList = new ArrayList<>();
        for (int ix = 0; ix < tokens2.length; ix++) {
            if (tokens2[ix] != null && (this.parseComments || !(tokens2[ix] instanceof CommentToken))) {
                tokenList.add(tokens2[ix]);
            }
        }
        return tokenList;
    }

    private static class Chomping {
        private final int increment;
        private final Boolean value;

        public Chomping(Boolean value2, int increment2) {
            this.value = value2;
            this.increment = increment2;
        }

        public boolean chompTailIsNotFalse() {
            return this.value == null || this.value.booleanValue();
        }

        public boolean chompTailIsTrue() {
            return this.value != null && this.value.booleanValue();
        }

        public int getIncrement() {
            return this.increment;
        }
    }
}
