package org.yaml.snakeyaml.introspector;

import java.lang.annotation.Annotation;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.yaml.snakeyaml.error.YAMLException;

public class PropertySubstitute extends Property {
    private static final Logger log = Logger.getLogger(PropertySubstitute.class.getPackage().getName());
    private Property delegate;
    private Field field;
    private boolean filler;
    protected Class<?>[] parameters;
    private transient Method read;
    private final String readMethod;
    protected Class<?> targetType;
    private transient Method write;
    private final String writeMethod;

    public PropertySubstitute(String name, Class<?> type, String readMethod2, String writeMethod2, Class<?>... params) {
        super(name, type);
        this.readMethod = readMethod2;
        this.writeMethod = writeMethod2;
        setActualTypeArguments(params);
        this.filler = false;
    }

    public PropertySubstitute(String name, Class<?> type, Class<?>... params) {
        this(name, type, (String) null, (String) null, params);
    }

    public Class<?>[] getActualTypeArguments() {
        if (this.parameters != null || this.delegate == null) {
            return this.parameters;
        }
        return this.delegate.getActualTypeArguments();
    }

    public void setActualTypeArguments(Class<?>... args) {
        if (args == null || args.length <= 0) {
            this.parameters = null;
        } else {
            this.parameters = args;
        }
    }

    public void set(Object object, Object value) throws Exception {
        if (this.write != null) {
            if (!this.filler) {
                this.write.invoke(object, new Object[]{value});
            } else if (value == null) {
            } else {
                if (value instanceof Collection) {
                    for (Object val : (Collection) value) {
                        this.write.invoke(object, new Object[]{val});
                    }
                } else if (value instanceof Map) {
                    for (Map.Entry<?, ?> entry : ((Map) value).entrySet()) {
                        this.write.invoke(object, new Object[]{entry.getKey(), entry.getValue()});
                    }
                } else if (value.getClass().isArray()) {
                    int len = Array.getLength(value);
                    for (int i = 0; i < len; i++) {
                        this.write.invoke(object, new Object[]{Array.get(value, i)});
                    }
                }
            }
        } else if (this.field != null) {
            this.field.set(object, value);
        } else if (this.delegate != null) {
            this.delegate.set(object, value);
        } else {
            log.warning("No setter/delegate for '" + getName() + "' on object " + object);
        }
    }

    public Object get(Object object) {
        try {
            if (this.read != null) {
                return this.read.invoke(object, new Object[0]);
            }
            if (this.field != null) {
                return this.field.get(object);
            }
            if (this.delegate != null) {
                return this.delegate.get(object);
            }
            throw new YAMLException("No getter or delegate for property '" + getName() + "' on object " + object);
        } catch (Exception e) {
            throw new YAMLException("Unable to find getter for property '" + getName() + "' on object " + object + ":" + e);
        }
    }

    public List<Annotation> getAnnotations() {
        Annotation[] annotations = null;
        if (this.read != null) {
            annotations = this.read.getAnnotations();
        } else if (this.field != null) {
            annotations = this.field.getAnnotations();
        }
        return annotations != null ? Arrays.asList(annotations) : this.delegate.getAnnotations();
    }

    public <A extends Annotation> A getAnnotation(Class<A> annotationType) {
        if (this.read != null) {
            return this.read.getAnnotation(annotationType);
        }
        if (this.field != null) {
            return this.field.getAnnotation(annotationType);
        }
        return this.delegate.getAnnotation(annotationType);
    }

    public void setTargetType(Class<?> targetType2) {
        if (this.targetType != targetType2) {
            this.targetType = targetType2;
            String name = getName();
            Class<?> c = targetType2;
            while (true) {
                int modifiers = 0;
                if (c == null) {
                    break;
                }
                Field[] declaredFields = c.getDeclaredFields();
                int length = declaredFields.length;
                while (true) {
                    if (modifiers >= length) {
                        break;
                    }
                    Field f = declaredFields[modifiers];
                    if (f.getName().equals(name)) {
                        int modifiers2 = f.getModifiers();
                        if (!Modifier.isStatic(modifiers2) && !Modifier.isTransient(modifiers2)) {
                            f.setAccessible(true);
                            this.field = f;
                        }
                    } else {
                        modifiers++;
                    }
                }
                c = c.getSuperclass();
            }
            if (this.field == null && log.isLoggable(Level.FINE)) {
                log.fine(String.format("Failed to find field for %s.%s", new Object[]{targetType2.getName(), getName()}));
            }
            if (this.readMethod != null) {
                this.read = discoverMethod(targetType2, this.readMethod, new Class[0]);
            }
            if (this.writeMethod != null) {
                this.filler = false;
                this.write = discoverMethod(targetType2, this.writeMethod, getType());
                if (this.write == null && this.parameters != null) {
                    this.filler = true;
                    this.write = discoverMethod(targetType2, this.writeMethod, this.parameters);
                }
            }
        }
    }

    private Method discoverMethod(Class<?> type, String name, Class<?>... params) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            for (Method method : c.getDeclaredMethods()) {
                if (name.equals(method.getName())) {
                    Class<?>[] parameterTypes = method.getParameterTypes();
                    if (parameterTypes.length != params.length) {
                        continue;
                    } else {
                        boolean found = true;
                        for (int i = 0; i < parameterTypes.length; i++) {
                            if (!parameterTypes[i].isAssignableFrom(params[i])) {
                                found = false;
                            }
                        }
                        if (found) {
                            method.setAccessible(true);
                            return method;
                        }
                    }
                }
            }
        }
        if (!log.isLoggable(Level.FINE)) {
            return null;
        }
        log.fine(String.format("Failed to find [%s(%d args)] for %s.%s", new Object[]{name, Integer.valueOf(params.length), this.targetType.getName(), getName()}));
        return null;
    }

    public String getName() {
        String n = super.getName();
        if (n != null) {
            return n;
        }
        if (this.delegate != null) {
            return this.delegate.getName();
        }
        return null;
    }

    public Class<?> getType() {
        Class<?> t = super.getType();
        if (t != null) {
            return t;
        }
        if (this.delegate != null) {
            return this.delegate.getType();
        }
        return null;
    }

    public boolean isReadable() {
        return (this.read == null && this.field == null && (this.delegate == null || !this.delegate.isReadable())) ? false : true;
    }

    public boolean isWritable() {
        return (this.write == null && this.field == null && (this.delegate == null || !this.delegate.isWritable())) ? false : true;
    }

    public void setDelegate(Property delegate2) {
        this.delegate = delegate2;
        if (this.writeMethod != null && this.write == null && !this.filler) {
            this.filler = true;
            this.write = discoverMethod(this.targetType, this.writeMethod, getActualTypeArguments());
        }
    }
}
