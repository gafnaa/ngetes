package org.yaml.snakeyaml;

public class LoaderOptions {
    private boolean allowDuplicateKeys = true;
    private boolean allowRecursiveKeys = false;
    private int codePointLimit = 3145728;
    private boolean enumCaseSensitive = true;
    private int maxAliasesForCollections = 50;
    private int nestingDepthLimit = 50;
    private boolean processComments = false;
    private boolean wrappedToRootException = false;

    public final boolean isAllowDuplicateKeys() {
        return this.allowDuplicateKeys;
    }

    public void setAllowDuplicateKeys(boolean allowDuplicateKeys2) {
        this.allowDuplicateKeys = allowDuplicateKeys2;
    }

    public final boolean isWrappedToRootException() {
        return this.wrappedToRootException;
    }

    public void setWrappedToRootException(boolean wrappedToRootException2) {
        this.wrappedToRootException = wrappedToRootException2;
    }

    public final int getMaxAliasesForCollections() {
        return this.maxAliasesForCollections;
    }

    public void setMaxAliasesForCollections(int maxAliasesForCollections2) {
        this.maxAliasesForCollections = maxAliasesForCollections2;
    }

    public void setAllowRecursiveKeys(boolean allowRecursiveKeys2) {
        this.allowRecursiveKeys = allowRecursiveKeys2;
    }

    public final boolean getAllowRecursiveKeys() {
        return this.allowRecursiveKeys;
    }

    public LoaderOptions setProcessComments(boolean processComments2) {
        this.processComments = processComments2;
        return this;
    }

    public final boolean isProcessComments() {
        return this.processComments;
    }

    public final boolean isEnumCaseSensitive() {
        return this.enumCaseSensitive;
    }

    public void setEnumCaseSensitive(boolean enumCaseSensitive2) {
        this.enumCaseSensitive = enumCaseSensitive2;
    }

    public final int getNestingDepthLimit() {
        return this.nestingDepthLimit;
    }

    public void setNestingDepthLimit(int nestingDepthLimit2) {
        this.nestingDepthLimit = nestingDepthLimit2;
    }

    public final int getCodePointLimit() {
        return this.codePointLimit;
    }

    public void setCodePointLimit(int codePointLimit2) {
        this.codePointLimit = codePointLimit2;
    }
}
