package org.yaml.snakeyaml.introspector;

import java.lang.annotation.Annotation;
import java.util.List;

public abstract class Property implements Comparable<Property> {
    private final String name;
    private final Class<?> type;

    public abstract Object get(Object obj);

    public abstract Class<?>[] getActualTypeArguments();

    public abstract <A extends Annotation> A getAnnotation(Class<A> cls);

    public abstract List<Annotation> getAnnotations();

    public abstract void set(Object obj, Object obj2) throws Exception;

    public Property(String name2, Class<?> type2) {
        this.name = name2;
        this.type = type2;
    }

    public Class<?> getType() {
        return this.type;
    }

    public String getName() {
        return this.name;
    }

    public String toString() {
        return getName() + " of " + getType();
    }

    public int compareTo(Property o) {
        return getName().compareTo(o.getName());
    }

    public boolean isWritable() {
        return true;
    }

    public boolean isReadable() {
        return true;
    }

    public int hashCode() {
        return getName().hashCode() + getType().hashCode();
    }

    public boolean equals(Object other) {
        if (!(other instanceof Property)) {
            return false;
        }
        Property p = (Property) other;
        if (!getName().equals(p.getName()) || !getType().equals(p.getType())) {
            return false;
        }
        return true;
    }
}
