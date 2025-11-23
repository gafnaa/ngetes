package org.yaml.snakeyaml.parser;

import java.util.Map;
import org.yaml.snakeyaml.DumperOptions;

class VersionTagsTuple {
    private final Map<String, String> tags;
    private final DumperOptions.Version version;

    public VersionTagsTuple(DumperOptions.Version version2, Map<String, String> tags2) {
        this.version = version2;
        this.tags = tags2;
    }

    public DumperOptions.Version getVersion() {
        return this.version;
    }

    public Map<String, String> getTags() {
        return this.tags;
    }

    public String toString() {
        return String.format("VersionTagsTuple<%s, %s>", new Object[]{this.version, this.tags});
    }
}
