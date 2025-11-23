package org.yaml.snakeyaml.introspector;

import java.beans.FeatureDescriptor;
import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.util.PlatformFeatureDetector;

public class PropertyUtils {
    private static final String TRANSIENT = "transient";
    private boolean allowReadOnlyProperties;
    private BeanAccess beanAccess;
    private final PlatformFeatureDetector platformFeatureDetector;
    private final Map<Class<?>, Map<String, Property>> propertiesCache;
    private final Map<Class<?>, Set<Property>> readableProperties;
    private boolean skipMissingProperties;

    public PropertyUtils() {
        this(new PlatformFeatureDetector());
    }

    PropertyUtils(PlatformFeatureDetector platformFeatureDetector2) {
        this.propertiesCache = new HashMap();
        this.readableProperties = new HashMap();
        this.beanAccess = BeanAccess.DEFAULT;
        this.allowReadOnlyProperties = false;
        this.skipMissingProperties = false;
        this.platformFeatureDetector = platformFeatureDetector2;
        if (platformFeatureDetector2.isRunningOnAndroid()) {
            this.beanAccess = BeanAccess.FIELD;
        }
    }

    /* access modifiers changed from: protected */
    public Map<String, Property> getPropertiesMap(Class<?> type, BeanAccess bAccess) {
        if (this.propertiesCache.containsKey(type)) {
            return this.propertiesCache.get(type);
        }
        Map<String, Property> properties = new LinkedHashMap<>();
        boolean inaccessableFieldsExist = false;
        if (bAccess == BeanAccess.FIELD) {
            for (Class<?> c = type; c != null; c = c.getSuperclass()) {
                for (Field field : c.getDeclaredFields()) {
                    int modifiers = field.getModifiers();
                    if (!Modifier.isStatic(modifiers) && !Modifier.isTransient(modifiers) && !properties.containsKey(field.getName())) {
                        properties.put(field.getName(), new FieldProperty(field));
                    }
                }
            }
        } else {
            try {
                for (PropertyDescriptor property : Introspector.getBeanInfo(type).getPropertyDescriptors()) {
                    Method readMethod = property.getReadMethod();
                    if ((readMethod == null || !readMethod.getName().equals("getClass")) && !isTransient(property)) {
                        properties.put(property.getName(), new MethodProperty(property));
                    }
                }
                for (Class<?> c2 = type; c2 != null; c2 = c2.getSuperclass()) {
                    for (Field field2 : c2.getDeclaredFields()) {
                        int modifiers2 = field2.getModifiers();
                        if (!Modifier.isStatic(modifiers2) && !Modifier.isTransient(modifiers2)) {
                            if (Modifier.isPublic(modifiers2)) {
                                properties.put(field2.getName(), new FieldProperty(field2));
                            } else {
                                inaccessableFieldsExist = true;
                            }
                        }
                    }
                }
            } catch (IntrospectionException e) {
                throw new YAMLException((Throwable) e);
            }
        }
        if (!properties.isEmpty() || !inaccessableFieldsExist) {
            this.propertiesCache.put(type, properties);
            return properties;
        }
        throw new YAMLException("No JavaBean properties found in " + type.getName());
    }

    private boolean isTransient(FeatureDescriptor fd) {
        return Boolean.TRUE.equals(fd.getValue(TRANSIENT));
    }

    public Set<Property> getProperties(Class<? extends Object> type) {
        return getProperties(type, this.beanAccess);
    }

    public Set<Property> getProperties(Class<? extends Object> type, BeanAccess bAccess) {
        if (this.readableProperties.containsKey(type)) {
            return this.readableProperties.get(type);
        }
        Set<Property> properties = createPropertySet(type, bAccess);
        this.readableProperties.put(type, properties);
        return properties;
    }

    /* access modifiers changed from: protected */
    public Set<Property> createPropertySet(Class<? extends Object> type, BeanAccess bAccess) {
        Set<Property> properties = new TreeSet<>();
        for (Property property : getPropertiesMap(type, bAccess).values()) {
            if (property.isReadable() && (this.allowReadOnlyProperties || property.isWritable())) {
                properties.add(property);
            }
        }
        return properties;
    }

    public Property getProperty(Class<? extends Object> type, String name) {
        return getProperty(type, name, this.beanAccess);
    }

    public Property getProperty(Class<? extends Object> type, String name, BeanAccess bAccess) {
        Property property = getPropertiesMap(type, bAccess).get(name);
        if (property == null && this.skipMissingProperties) {
            property = new MissingProperty(name);
        }
        if (property != null) {
            return property;
        }
        throw new YAMLException("Unable to find property '" + name + "' on class: " + type.getName());
    }

    public void setBeanAccess(BeanAccess beanAccess2) {
        if (this.platformFeatureDetector.isRunningOnAndroid() && beanAccess2 != BeanAccess.FIELD) {
            throw new IllegalArgumentException("JVM is Android - only BeanAccess.FIELD is available");
        } else if (this.beanAccess != beanAccess2) {
            this.beanAccess = beanAccess2;
            this.propertiesCache.clear();
            this.readableProperties.clear();
        }
    }

    public void setAllowReadOnlyProperties(boolean allowReadOnlyProperties2) {
        if (this.allowReadOnlyProperties != allowReadOnlyProperties2) {
            this.allowReadOnlyProperties = allowReadOnlyProperties2;
            this.readableProperties.clear();
        }
    }

    public boolean isAllowReadOnlyProperties() {
        return this.allowReadOnlyProperties;
    }

    public void setSkipMissingProperties(boolean skipMissingProperties2) {
        if (this.skipMissingProperties != skipMissingProperties2) {
            this.skipMissingProperties = skipMissingProperties2;
            this.readableProperties.clear();
        }
    }

    public boolean isSkipMissingProperties() {
        return this.skipMissingProperties;
    }
}
