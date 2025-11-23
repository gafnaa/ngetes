package org.yaml.snakeyaml.resolver;

import java.util.regex.Pattern;
import org.yaml.snakeyaml.nodes.Tag;

final class ResolverTuple {
    private final int limit;
    private final Pattern regexp;
    private final Tag tag;

    public ResolverTuple(Tag tag2, Pattern regexp2, int limit2) {
        this.tag = tag2;
        this.regexp = regexp2;
        this.limit = limit2;
    }

    public Tag getTag() {
        return this.tag;
    }

    public Pattern getRegexp() {
        return this.regexp;
    }

    public int getLimit() {
        return this.limit;
    }

    public String toString() {
        return "Tuple tag=" + this.tag + " regexp=" + this.regexp + " limit=" + this.limit;
    }
}
