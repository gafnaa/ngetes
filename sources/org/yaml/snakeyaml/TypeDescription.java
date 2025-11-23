package org.yaml.snakeyaml;

import java.lang.reflect.Constructor;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.introspector.BeanAccess;
import org.yaml.snakeyaml.introspector.Property;
import org.yaml.snakeyaml.introspector.PropertySubstitute;
import org.yaml.snakeyaml.introspector.PropertyUtils;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.Tag;

public class TypeDescription {
    private static final Logger log = Logger.getLogger(TypeDescription.class.getPackage().getName());
    protected BeanAccess beanAccess;
    private transient boolean delegatesChecked;
    private transient Set<Property> dumpProperties;
    protected Set<String> excludes;
    private Class<?> impl;
    protected String[] includes;
    private Map<String, PropertySubstitute> properties;
    private transient PropertyUtils propertyUtils;
    private final Tag tag;
    private final Class<? extends Object> type;

    public TypeDescription(Class<? extends Object> clazz, Tag tag2) {
        this(clazz, tag2, (Class<?>) null);
    }

    public TypeDescription(Class<? extends Object> clazz, Tag tag2, Class<?> impl2) {
        this.properties = Collections.emptyMap();
        this.excludes = Collections.emptySet();
        this.includes = null;
        this.type = clazz;
        this.tag = tag2;
        this.impl = impl2;
        this.beanAccess = null;
    }

    public TypeDescription(Class<? extends Object> clazz, String tag2) {
        this(clazz, new Tag(tag2), (Class<?>) null);
    }

    public TypeDescription(Class<? extends Object> clazz) {
        this(clazz, new Tag(clazz), (Class<?>) null);
    }

    public TypeDescription(Class<? extends Object> clazz, Class<?> impl2) {
        this(clazz, new Tag(clazz), impl2);
    }

    public Tag getTag() {
        return this.tag;
    }

    public Class<? extends Object> getType() {
        return this.type;
    }

    @Deprecated
    public void putListPropertyType(String property, Class<? extends Object> type2) {
        addPropertyParameters(property, type2);
    }

    @Deprecated
    public Class<? extends Object> getListPropertyType(String property) {
        Class<?>[] typeArguments;
        if (!this.properties.containsKey(property) || (typeArguments = this.properties.get(property).getActualTypeArguments()) == null || typeArguments.length <= 0) {
            return null;
        }
        return typeArguments[0];
    }

    @Deprecated
    public void putMapPropertyType(String property, Class<? extends Object> key, Class<? extends Object> value) {
        addPropertyParameters(property, key, value);
    }

    @Deprecated
    public Class<? extends Object> getMapKeyType(String property) {
        Class<?>[] typeArguments;
        if (!this.properties.containsKey(property) || (typeArguments = this.properties.get(property).getActualTypeArguments()) == null || typeArguments.length <= 0) {
            return null;
        }
        return typeArguments[0];
    }

    @Deprecated
    public Class<? extends Object> getMapValueType(String property) {
        Class<?>[] typeArguments;
        if (!this.properties.containsKey(property) || (typeArguments = this.properties.get(property).getActualTypeArguments()) == null || typeArguments.length <= 1) {
            return null;
        }
        return typeArguments[1];
    }

    public void addPropertyParameters(String pName, Class<?>... classes) {
        if (!this.properties.containsKey(pName)) {
            substituteProperty(pName, (Class<?>) null, (String) null, (String) null, classes);
            return;
        }
        this.properties.get(pName).setActualTypeArguments(classes);
    }

    public String toString() {
        return "TypeDescription for " + getType() + " (tag='" + getTag() + "')";
    }

    private void checkDelegates() {
        for (PropertySubstitute p : this.properties.values()) {
            try {
                p.setDelegate(discoverProperty(p.getName()));
            } catch (YAMLException e) {
            }
        }
        this.delegatesChecked = true;
    }

    private Property discoverProperty(String name) {
        if (this.propertyUtils == null) {
            return null;
        }
        if (this.beanAccess == null) {
            return this.propertyUtils.getProperty(this.type, name);
        }
        return this.propertyUtils.getProperty(this.type, name, this.beanAccess);
    }

    public Property getProperty(String name) {
        if (!this.delegatesChecked) {
            checkDelegates();
        }
        return this.properties.containsKey(name) ? this.properties.get(name) : discoverProperty(name);
    }

    public void substituteProperty(String pName, Class<?> pType, String getter, String setter, Class<?>... argParams) {
        substituteProperty(new PropertySubstitute(pName, pType, getter, setter, argParams));
    }

    public void substituteProperty(PropertySubstitute substitute) {
        if (Collections.EMPTY_MAP == this.properties) {
            this.properties = new LinkedHashMap();
        }
        substitute.setTargetType(this.type);
        this.properties.put(substitute.getName(), substitute);
    }

    public void setPropertyUtils(PropertyUtils propertyUtils2) {
        this.propertyUtils = propertyUtils2;
    }

    public void setIncludes(String... propNames) {
        this.includes = (propNames == null || propNames.length <= 0) ? null : propNames;
    }

    public void setExcludes(String... propNames) {
        if (propNames == null || propNames.length <= 0) {
            this.excludes = Collections.emptySet();
            return;
        }
        this.excludes = new HashSet();
        Collections.addAll(this.excludes, propNames);
    }

    public Set<Property> getProperties() {
        Set<Property> readableProps;
        if (this.dumpProperties != null) {
            return this.dumpProperties;
        }
        if (this.propertyUtils == null) {
            return null;
        }
        if (this.includes != null) {
            this.dumpProperties = new LinkedHashSet();
            for (String propertyName : this.includes) {
                if (!this.excludes.contains(propertyName)) {
                    this.dumpProperties.add(getProperty(propertyName));
                }
            }
            return this.dumpProperties;
        }
        if (this.beanAccess == null) {
            readableProps = this.propertyUtils.getProperties(this.type);
        } else {
            readableProps = this.propertyUtils.getProperties(this.type, this.beanAccess);
        }
        if (!this.properties.isEmpty()) {
            if (!this.delegatesChecked) {
                checkDelegates();
            }
            this.dumpProperties = new LinkedHashSet();
            for (Property property : this.properties.values()) {
                if (!this.excludes.contains(property.getName()) && property.isReadable()) {
                    this.dumpProperties.add(property);
                }
            }
            for (Property property2 : readableProps) {
                if (!this.excludes.contains(property2.getName())) {
                    this.dumpProperties.add(property2);
                }
            }
            return this.dumpProperties;
        } else if (this.excludes.isEmpty()) {
            this.dumpProperties = readableProps;
            return readableProps;
        } else {
            this.dumpProperties = new LinkedHashSet();
            for (Property property3 : readableProps) {
                if (!this.excludes.contains(property3.getName())) {
                    this.dumpProperties.add(property3);
                }
            }
            return this.dumpProperties;
        }
    }

    public boolean setupPropertyType(String key, Node valueNode) {
        return false;
    }

    public boolean setProperty(Object targetBean, String propertyName, Object value) throws Exception {
        return false;
    }

    public Object newInstance(Node node) {
        if (this.impl != null) {
            try {
                Constructor<?> c = this.impl.getDeclaredConstructor(new Class[0]);
                c.setAccessible(true);
                return c.newInstance(new Object[0]);
            } catch (Exception e) {
                log.fine(e.getLocalizedMessage());
                this.impl = null;
            }
        }
        return null;
    }

    public Object newInstance(String propertyName, Node node) {
        return null;
    }

    public Object finalizeConstruction(Object obj) {
        return obj;
    }
}
