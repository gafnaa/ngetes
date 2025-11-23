package org.yaml.snakeyaml.error;

import java.io.Serializable;
import org.yaml.snakeyaml.scanner.Constant;

public final class Mark implements Serializable {
    private final int[] buffer;
    private final int column;
    private final int index;
    private final int line;
    private final String name;
    private final int pointer;

    private static int[] toCodePoints(char[] str) {
        int[] codePoints = new int[Character.codePointCount(str, 0, str.length)];
        int i = 0;
        int c = 0;
        while (i < str.length) {
            int cp = Character.codePointAt(str, i);
            codePoints[c] = cp;
            i += Character.charCount(cp);
            c++;
        }
        return codePoints;
    }

    public Mark(String name2, int index2, int line2, int column2, char[] str, int pointer2) {
        this(name2, index2, line2, column2, toCodePoints(str), pointer2);
    }

    @Deprecated
    public Mark(String name2, int index2, int line2, int column2, String buffer2, int pointer2) {
        this(name2, index2, line2, column2, buffer2.toCharArray(), pointer2);
    }

    public Mark(String name2, int index2, int line2, int column2, int[] buffer2, int pointer2) {
        this.name = name2;
        this.index = index2;
        this.line = line2;
        this.column = column2;
        this.buffer = buffer2;
        this.pointer = pointer2;
    }

    private boolean isLineBreak(int c) {
        return Constant.NULL_OR_LINEBR.has(c);
    }

    public String get_snippet(int indent, int max_length) {
        float half = (((float) max_length) / 2.0f) - 1.0f;
        int start = this.pointer;
        String head = "";
        while (true) {
            if (start <= 0 || isLineBreak(this.buffer[start - 1])) {
                break;
            }
            start--;
            if (((float) (this.pointer - start)) > half) {
                head = " ... ";
                start += 5;
                break;
            }
        }
        String tail = "";
        int end = this.pointer;
        while (true) {
            if (end >= this.buffer.length || isLineBreak(this.buffer[end])) {
                break;
            }
            end++;
            if (((float) (end - this.pointer)) > half) {
                tail = " ... ";
                end -= 5;
                break;
            }
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < indent; i++) {
            result.append(" ");
        }
        result.append(head);
        for (int i2 = start; i2 < end; i2++) {
            result.appendCodePoint(this.buffer[i2]);
        }
        result.append(tail);
        result.append("\n");
        for (int i3 = 0; i3 < ((this.pointer + indent) - start) + head.length(); i3++) {
            result.append(" ");
        }
        result.append("^");
        return result.toString();
    }

    public String get_snippet() {
        return get_snippet(4, 75);
    }

    public String toString() {
        return " in " + this.name + ", line " + (this.line + 1) + ", column " + (this.column + 1) + ":\n" + get_snippet();
    }

    public String getName() {
        return this.name;
    }

    public int getLine() {
        return this.line;
    }

    public int getColumn() {
        return this.column;
    }

    public int getIndex() {
        return this.index;
    }

    public int[] getBuffer() {
        return this.buffer;
    }

    public int getPointer() {
        return this.pointer;
    }
}
