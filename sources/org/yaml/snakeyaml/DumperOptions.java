package org.yaml.snakeyaml;

import java.util.Map;
import java.util.TimeZone;
import kotlin.text.Typography;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.serializer.AnchorGenerator;
import org.yaml.snakeyaml.serializer.NumberAnchorGenerator;

public class DumperOptions {
    private boolean allowReadOnlyProperties = false;
    private boolean allowUnicode = true;
    private AnchorGenerator anchorGenerator = new NumberAnchorGenerator(0);
    private int bestWidth = 80;
    private boolean canonical = false;
    private FlowStyle defaultFlowStyle = FlowStyle.AUTO;
    private ScalarStyle defaultStyle = ScalarStyle.PLAIN;
    private boolean explicitEnd = false;
    private boolean explicitStart = false;
    private int indent = 2;
    private boolean indentWithIndicator = false;
    private int indicatorIndent = 0;
    private LineBreak lineBreak = LineBreak.UNIX;
    private int maxSimpleKeyLength = 128;
    private NonPrintableStyle nonPrintableStyle = NonPrintableStyle.BINARY;
    private Boolean prettyFlow = false;
    private boolean processComments = false;
    private boolean splitLines = true;
    private Map<String, String> tags = null;
    private TimeZone timeZone = null;
    private Version version = null;

    public enum NonPrintableStyle {
        BINARY,
        ESCAPE
    }

    public enum ScalarStyle {
        DOUBLE_QUOTED(Character.valueOf(Typography.quote)),
        SINGLE_QUOTED('\''),
        LITERAL('|'),
        FOLDED(Character.valueOf(Typography.greater)),
        PLAIN((String) null);
        
        private final Character styleChar;

        private ScalarStyle(Character style) {
            this.styleChar = style;
        }

        public Character getChar() {
            return this.styleChar;
        }

        public String toString() {
            return "Scalar style: '" + this.styleChar + "'";
        }

        public static ScalarStyle createStyle(Character style) {
            if (style == null) {
                return PLAIN;
            }
            switch (style.charValue()) {
                case '\"':
                    return DOUBLE_QUOTED;
                case '\'':
                    return SINGLE_QUOTED;
                case '>':
                    return FOLDED;
                case '|':
                    return LITERAL;
                default:
                    throw new YAMLException("Unknown scalar style character: " + style);
            }
        }
    }

    public enum FlowStyle {
        FLOW(Boolean.TRUE),
        BLOCK(Boolean.FALSE),
        AUTO((String) null);
        
        private final Boolean styleBoolean;

        private FlowStyle(Boolean flowStyle) {
            this.styleBoolean = flowStyle;
        }

        @Deprecated
        public static FlowStyle fromBoolean(Boolean flowStyle) {
            if (flowStyle == null) {
                return AUTO;
            }
            return flowStyle.booleanValue() ? FLOW : BLOCK;
        }

        @Deprecated
        public Boolean getStyleBoolean() {
            return this.styleBoolean;
        }

        public String toString() {
            return "Flow style: '" + this.styleBoolean + "'";
        }
    }

    public enum LineBreak {
        WIN("\r\n"),
        MAC("\r"),
        UNIX("\n");
        
        private final String lineBreak;

        private LineBreak(String lineBreak2) {
            this.lineBreak = lineBreak2;
        }

        public String getString() {
            return this.lineBreak;
        }

        public String toString() {
            return "Line break: " + name();
        }

        public static LineBreak getPlatformLineBreak() {
            String platformLineBreak = System.getProperty("line.separator");
            for (LineBreak lb : values()) {
                if (lb.lineBreak.equals(platformLineBreak)) {
                    return lb;
                }
            }
            return UNIX;
        }
    }

    public enum Version {
        V1_0(new Integer[]{1, 0}),
        V1_1(new Integer[]{1, 1});
        
        private final Integer[] version;

        private Version(Integer[] version2) {
            this.version = version2;
        }

        public int major() {
            return this.version[0].intValue();
        }

        public int minor() {
            return this.version[1].intValue();
        }

        public String getRepresentation() {
            return this.version[0] + "." + this.version[1];
        }

        public String toString() {
            return "Version: " + getRepresentation();
        }
    }

    public boolean isAllowUnicode() {
        return this.allowUnicode;
    }

    public void setAllowUnicode(boolean allowUnicode2) {
        this.allowUnicode = allowUnicode2;
    }

    public ScalarStyle getDefaultScalarStyle() {
        return this.defaultStyle;
    }

    public void setDefaultScalarStyle(ScalarStyle defaultStyle2) {
        if (defaultStyle2 != null) {
            this.defaultStyle = defaultStyle2;
            return;
        }
        throw new NullPointerException("Use ScalarStyle enum.");
    }

    public void setIndent(int indent2) {
        if (indent2 < 1) {
            throw new YAMLException("Indent must be at least 1");
        } else if (indent2 <= 10) {
            this.indent = indent2;
        } else {
            throw new YAMLException("Indent must be at most 10");
        }
    }

    public int getIndent() {
        return this.indent;
    }

    public void setIndicatorIndent(int indicatorIndent2) {
        if (indicatorIndent2 < 0) {
            throw new YAMLException("Indicator indent must be non-negative.");
        } else if (indicatorIndent2 <= 9) {
            this.indicatorIndent = indicatorIndent2;
        } else {
            throw new YAMLException("Indicator indent must be at most Emitter.MAX_INDENT-1: 9");
        }
    }

    public int getIndicatorIndent() {
        return this.indicatorIndent;
    }

    public boolean getIndentWithIndicator() {
        return this.indentWithIndicator;
    }

    public void setIndentWithIndicator(boolean indentWithIndicator2) {
        this.indentWithIndicator = indentWithIndicator2;
    }

    public void setVersion(Version version2) {
        this.version = version2;
    }

    public Version getVersion() {
        return this.version;
    }

    public void setCanonical(boolean canonical2) {
        this.canonical = canonical2;
    }

    public boolean isCanonical() {
        return this.canonical;
    }

    public void setPrettyFlow(boolean prettyFlow2) {
        this.prettyFlow = Boolean.valueOf(prettyFlow2);
    }

    public boolean isPrettyFlow() {
        return this.prettyFlow.booleanValue();
    }

    public void setWidth(int bestWidth2) {
        this.bestWidth = bestWidth2;
    }

    public int getWidth() {
        return this.bestWidth;
    }

    public void setSplitLines(boolean splitLines2) {
        this.splitLines = splitLines2;
    }

    public boolean getSplitLines() {
        return this.splitLines;
    }

    public LineBreak getLineBreak() {
        return this.lineBreak;
    }

    public void setDefaultFlowStyle(FlowStyle defaultFlowStyle2) {
        if (defaultFlowStyle2 != null) {
            this.defaultFlowStyle = defaultFlowStyle2;
            return;
        }
        throw new NullPointerException("Use FlowStyle enum.");
    }

    public FlowStyle getDefaultFlowStyle() {
        return this.defaultFlowStyle;
    }

    public void setLineBreak(LineBreak lineBreak2) {
        if (lineBreak2 != null) {
            this.lineBreak = lineBreak2;
            return;
        }
        throw new NullPointerException("Specify line break.");
    }

    public boolean isExplicitStart() {
        return this.explicitStart;
    }

    public void setExplicitStart(boolean explicitStart2) {
        this.explicitStart = explicitStart2;
    }

    public boolean isExplicitEnd() {
        return this.explicitEnd;
    }

    public void setExplicitEnd(boolean explicitEnd2) {
        this.explicitEnd = explicitEnd2;
    }

    public Map<String, String> getTags() {
        return this.tags;
    }

    public void setTags(Map<String, String> tags2) {
        this.tags = tags2;
    }

    public boolean isAllowReadOnlyProperties() {
        return this.allowReadOnlyProperties;
    }

    public void setAllowReadOnlyProperties(boolean allowReadOnlyProperties2) {
        this.allowReadOnlyProperties = allowReadOnlyProperties2;
    }

    public TimeZone getTimeZone() {
        return this.timeZone;
    }

    public void setTimeZone(TimeZone timeZone2) {
        this.timeZone = timeZone2;
    }

    public AnchorGenerator getAnchorGenerator() {
        return this.anchorGenerator;
    }

    public void setAnchorGenerator(AnchorGenerator anchorGenerator2) {
        this.anchorGenerator = anchorGenerator2;
    }

    public int getMaxSimpleKeyLength() {
        return this.maxSimpleKeyLength;
    }

    public void setMaxSimpleKeyLength(int maxSimpleKeyLength2) {
        if (maxSimpleKeyLength2 <= 1024) {
            this.maxSimpleKeyLength = maxSimpleKeyLength2;
            return;
        }
        throw new YAMLException("The simple key must not span more than 1024 stream characters. See https://yaml.org/spec/1.1/#id934537");
    }

    public void setProcessComments(boolean processComments2) {
        this.processComments = processComments2;
    }

    public boolean isProcessComments() {
        return this.processComments;
    }

    public NonPrintableStyle getNonPrintableStyle() {
        return this.nonPrintableStyle;
    }

    public void setNonPrintableStyle(NonPrintableStyle style) {
        this.nonPrintableStyle = style;
    }
}
