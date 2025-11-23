package org.yaml.snakeyaml.introspector;

import java.beans.PropertyDescriptor;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.List;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.util.ArrayUtils;

public class MethodProperty extends GenericProperty {
    private final PropertyDescriptor property;
    private final boolean readable;
    private final boolean writable;

    private static Type discoverGenericType(PropertyDescriptor property2) {
        Method readMethod = property2.getReadMethod();
        if (readMethod != null) {
            return readMethod.getGenericReturnType();
        }
        Method writeMethod = property2.getWriteMethod();
        if (writeMethod == null) {
            return null;
        }
        Type[] paramTypes = writeMethod.getGenericParameterTypes();
        if (paramTypes.length > 0) {
            return paramTypes[0];
        }
        return null;
    }

    public MethodProperty(PropertyDescriptor property2) {
        super(property2.getName(), property2.getPropertyType(), discoverGenericType(property2));
        this.property = property2;
        boolean z = true;
        this.readable = property2.getReadMethod() != null;
        this.writable = property2.getWriteMethod() == null ? false : z;
    }

    public void set(Object object, Object value) throws Exception {
        if (this.writable) {
            this.property.getWriteMethod().invoke(object, new Object[]{value});
            return;
        }
        throw new YAMLException("No writable property '" + getName() + "' on class: " + object.getClass().getName());
    }

    public Object get(Object object) {
        try {
            this.property.getReadMethod().setAccessible(true);
            return this.property.getReadMethod().invoke(object, new Object[0]);
        } catch (Exception e) {
            throw new YAMLException("Unable to find getter for property '" + this.property.getName() + "' on object " + object + ":" + e);
        }
    }

    public List<Annotation> getAnnotations() {
        if (isReadable() && isWritable()) {
            return ArrayUtils.toUnmodifiableCompositeList(this.property.getReadMethod().getAnnotations(), this.property.getWriteMethod().getAnnotations());
        }
        if (isReadable()) {
            return ArrayUtils.toUnmodifiableList(this.property.getReadMethod().getAnnotations());
        }
        return ArrayUtils.toUnmodifiableList(this.property.getWriteMethod().getAnnotations());
    }

    public <A extends Annotation> A getAnnotation(Class<A> annotationType) {
        A annotation = null;
        if (isReadable()) {
            annotation = this.property.getReadMethod().getAnnotation(annotationType);
        }
        if (annotation != null || !isWritable()) {
            return annotation;
        }
        return this.property.getWriteMethod().getAnnotation(annotationType);
    }

    public boolean isWritable() {
        return this.writable;
    }

    public boolean isReadable() {
        return this.readable;
    }
}
