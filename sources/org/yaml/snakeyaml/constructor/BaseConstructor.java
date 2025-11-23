package org.yaml.snakeyaml.constructor;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.TypeDescription;
import org.yaml.snakeyaml.composer.Composer;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.introspector.PropertyUtils;
import org.yaml.snakeyaml.nodes.CollectionNode;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeId;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.nodes.Tag;

public abstract class BaseConstructor {
    protected static final Object NOT_INSTANTIATED_OBJECT = new Object();
    private boolean allowDuplicateKeys;
    protected Composer composer;
    final Map<Node, Object> constructedObjects;
    private boolean enumCaseSensitive;
    private boolean explicitPropertyUtils;
    protected LoaderOptions loadingConfig;
    private final ArrayList<RecursiveTuple<Map<Object, Object>, RecursiveTuple<Object, Object>>> maps2fill;
    private PropertyUtils propertyUtils;
    private final Set<Node> recursiveObjects;
    protected Tag rootTag;
    private final ArrayList<RecursiveTuple<Set<Object>, Object>> sets2fill;
    protected final Map<Class<? extends Object>, TypeDescription> typeDefinitions;
    protected final Map<Tag, Class<? extends Object>> typeTags;
    private boolean wrappedToRootException;
    protected final Map<NodeId, Construct> yamlClassConstructors;
    protected final Map<Tag, Construct> yamlConstructors;
    protected final Map<String, Construct> yamlMultiConstructors;

    @Deprecated
    public BaseConstructor() {
        this(new LoaderOptions());
    }

    public BaseConstructor(LoaderOptions loadingConfig2) {
        this.yamlClassConstructors = new EnumMap(NodeId.class);
        this.yamlConstructors = new HashMap();
        this.yamlMultiConstructors = new HashMap();
        this.allowDuplicateKeys = true;
        this.wrappedToRootException = false;
        this.enumCaseSensitive = false;
        this.constructedObjects = new HashMap();
        this.recursiveObjects = new HashSet();
        this.maps2fill = new ArrayList<>();
        this.sets2fill = new ArrayList<>();
        this.typeDefinitions = new HashMap();
        this.typeTags = new HashMap();
        this.rootTag = null;
        this.explicitPropertyUtils = false;
        this.typeDefinitions.put(SortedMap.class, new TypeDescription(SortedMap.class, Tag.OMAP, TreeMap.class));
        this.typeDefinitions.put(SortedSet.class, new TypeDescription(SortedSet.class, Tag.SET, TreeSet.class));
        this.loadingConfig = loadingConfig2;
    }

    public void setComposer(Composer composer2) {
        this.composer = composer2;
    }

    public boolean checkData() {
        return this.composer.checkNode();
    }

    public Object getData() throws NoSuchElementException {
        if (this.composer.checkNode()) {
            Node node = this.composer.getNode();
            if (this.rootTag != null) {
                node.setTag(this.rootTag);
            }
            return constructDocument(node);
        }
        throw new NoSuchElementException("No document is available.");
    }

    public Object getSingleData(Class<?> type) {
        Node node = this.composer.getSingleNode();
        if (node == null || Tag.NULL.equals(node.getTag())) {
            return this.yamlConstructors.get(Tag.NULL).construct(node);
        }
        if (Object.class != type) {
            node.setTag(new Tag((Class<? extends Object>) type));
        } else if (this.rootTag != null) {
            node.setTag(this.rootTag);
        }
        return constructDocument(node);
    }

    /* access modifiers changed from: protected */
    public final Object constructDocument(Node node) {
        try {
            Object data = constructObject(node);
            fillRecursive();
            this.constructedObjects.clear();
            this.recursiveObjects.clear();
            return data;
        } catch (RuntimeException e) {
            if (!this.wrappedToRootException || (e instanceof YAMLException)) {
                throw e;
            }
            throw new YAMLException((Throwable) e);
        } catch (Throwable th) {
            this.constructedObjects.clear();
            this.recursiveObjects.clear();
            throw th;
        }
    }

    private void fillRecursive() {
        if (!this.maps2fill.isEmpty()) {
            Iterator<RecursiveTuple<Map<Object, Object>, RecursiveTuple<Object, Object>>> it = this.maps2fill.iterator();
            while (it.hasNext()) {
                RecursiveTuple<Map<Object, Object>, RecursiveTuple<Object, Object>> entry = it.next();
                RecursiveTuple<Object, Object> key_value = entry._2();
                entry._1().put(key_value._1(), key_value._2());
            }
            this.maps2fill.clear();
        }
        if (!this.sets2fill.isEmpty()) {
            Iterator<RecursiveTuple<Set<Object>, Object>> it2 = this.sets2fill.iterator();
            while (it2.hasNext()) {
                RecursiveTuple<Set<Object>, Object> value = it2.next();
                value._1().add(value._2());
            }
            this.sets2fill.clear();
        }
    }

    /* access modifiers changed from: protected */
    public Object constructObject(Node node) {
        if (this.constructedObjects.containsKey(node)) {
            return this.constructedObjects.get(node);
        }
        return constructObjectNoCheck(node);
    }

    /* access modifiers changed from: protected */
    public Object constructObjectNoCheck(Node node) {
        Object data;
        if (!this.recursiveObjects.contains(node)) {
            this.recursiveObjects.add(node);
            Construct constructor = getConstructor(node);
            if (this.constructedObjects.containsKey(node)) {
                data = this.constructedObjects.get(node);
            } else {
                data = constructor.construct(node);
            }
            finalizeConstruction(node, data);
            this.constructedObjects.put(node, data);
            this.recursiveObjects.remove(node);
            if (node.isTwoStepsConstruction()) {
                constructor.construct2ndStep(node, data);
            }
            return data;
        }
        throw new ConstructorException((String) null, (Mark) null, "found unconstructable recursive node", node.getStartMark());
    }

    /* access modifiers changed from: protected */
    public Construct getConstructor(Node node) {
        if (node.useClassConstructor()) {
            return this.yamlClassConstructors.get(node.getNodeId());
        }
        Construct constructor = this.yamlConstructors.get(node.getTag());
        if (constructor != null) {
            return constructor;
        }
        for (String prefix : this.yamlMultiConstructors.keySet()) {
            if (node.getTag().startsWith(prefix)) {
                return this.yamlMultiConstructors.get(prefix);
            }
        }
        return this.yamlConstructors.get((Object) null);
    }

    /* access modifiers changed from: protected */
    public String constructScalar(ScalarNode node) {
        return node.getValue();
    }

    /* access modifiers changed from: protected */
    public List<Object> createDefaultList(int initSize) {
        return new ArrayList(initSize);
    }

    /* access modifiers changed from: protected */
    public Set<Object> createDefaultSet(int initSize) {
        return new LinkedHashSet(initSize);
    }

    /* access modifiers changed from: protected */
    public Map<Object, Object> createDefaultMap(int initSize) {
        return new LinkedHashMap(initSize);
    }

    /* access modifiers changed from: protected */
    public Object createArray(Class<?> type, int size) {
        return Array.newInstance(type.getComponentType(), size);
    }

    /* access modifiers changed from: protected */
    public Object finalizeConstruction(Node node, Object data) {
        Class<? extends Object> type = node.getType();
        if (this.typeDefinitions.containsKey(type)) {
            return this.typeDefinitions.get(type).finalizeConstruction(data);
        }
        return data;
    }

    /* access modifiers changed from: protected */
    public Object newInstance(Node node) {
        return newInstance(Object.class, node);
    }

    /* access modifiers changed from: protected */
    public final Object newInstance(Class<?> ancestor, Node node) {
        return newInstance(ancestor, node, true);
    }

    /* access modifiers changed from: protected */
    public Object newInstance(Class<?> ancestor, Node node, boolean tryDefault) {
        Object instance;
        try {
            Class<? extends Object> type = node.getType();
            if (this.typeDefinitions.containsKey(type) && (instance = this.typeDefinitions.get(type).newInstance(node)) != null) {
                return instance;
            }
            if (!tryDefault || !ancestor.isAssignableFrom(type) || Modifier.isAbstract(type.getModifiers())) {
                return NOT_INSTANTIATED_OBJECT;
            }
            Constructor<? extends Object> declaredConstructor = type.getDeclaredConstructor(new Class[0]);
            declaredConstructor.setAccessible(true);
            return declaredConstructor.newInstance(new Object[0]);
        } catch (Exception e) {
            throw new YAMLException((Throwable) e);
        }
    }

    /* access modifiers changed from: protected */
    public Set<Object> newSet(CollectionNode<?> node) {
        Object instance = newInstance(Set.class, node);
        if (instance != NOT_INSTANTIATED_OBJECT) {
            return (Set) instance;
        }
        return createDefaultSet(node.getValue().size());
    }

    /* access modifiers changed from: protected */
    public List<Object> newList(SequenceNode node) {
        Object instance = newInstance(List.class, node);
        if (instance != NOT_INSTANTIATED_OBJECT) {
            return (List) instance;
        }
        return createDefaultList(node.getValue().size());
    }

    /* access modifiers changed from: protected */
    public Map<Object, Object> newMap(MappingNode node) {
        Object instance = newInstance(Map.class, node);
        if (instance != NOT_INSTANTIATED_OBJECT) {
            return (Map) instance;
        }
        return createDefaultMap(node.getValue().size());
    }

    /* access modifiers changed from: protected */
    public List<? extends Object> constructSequence(SequenceNode node) {
        List<Object> result = newList(node);
        constructSequenceStep2(node, result);
        return result;
    }

    /* access modifiers changed from: protected */
    public Set<? extends Object> constructSet(SequenceNode node) {
        Set<Object> result = newSet(node);
        constructSequenceStep2(node, result);
        return result;
    }

    /* access modifiers changed from: protected */
    public Object constructArray(SequenceNode node) {
        return constructArrayStep2(node, createArray(node.getType(), node.getValue().size()));
    }

    /* access modifiers changed from: protected */
    public void constructSequenceStep2(SequenceNode node, Collection<Object> collection) {
        for (Node child : node.getValue()) {
            collection.add(constructObject(child));
        }
    }

    /* access modifiers changed from: protected */
    public Object constructArrayStep2(SequenceNode node, Object array) {
        Class<?> componentType = node.getType().getComponentType();
        int index = 0;
        for (Node child : node.getValue()) {
            if (child.getType() == Object.class) {
                child.setType(componentType);
            }
            Object value = constructObject(child);
            if (!componentType.isPrimitive()) {
                Array.set(array, index, value);
            } else if (value == null) {
                throw new NullPointerException("Unable to construct element value for " + child);
            } else if (Byte.TYPE.equals(componentType)) {
                Array.setByte(array, index, ((Number) value).byteValue());
            } else if (Short.TYPE.equals(componentType)) {
                Array.setShort(array, index, ((Number) value).shortValue());
            } else if (Integer.TYPE.equals(componentType)) {
                Array.setInt(array, index, ((Number) value).intValue());
            } else if (Long.TYPE.equals(componentType)) {
                Array.setLong(array, index, ((Number) value).longValue());
            } else if (Float.TYPE.equals(componentType)) {
                Array.setFloat(array, index, ((Number) value).floatValue());
            } else if (Double.TYPE.equals(componentType)) {
                Array.setDouble(array, index, ((Number) value).doubleValue());
            } else if (Character.TYPE.equals(componentType)) {
                Array.setChar(array, index, ((Character) value).charValue());
            } else if (Boolean.TYPE.equals(componentType)) {
                Array.setBoolean(array, index, ((Boolean) value).booleanValue());
            } else {
                throw new YAMLException("unexpected primitive type");
            }
            index++;
        }
        return array;
    }

    /* access modifiers changed from: protected */
    public Set<Object> constructSet(MappingNode node) {
        Set<Object> set = newSet(node);
        constructSet2ndStep(node, set);
        return set;
    }

    /* access modifiers changed from: protected */
    public Map<Object, Object> constructMapping(MappingNode node) {
        Map<Object, Object> mapping = newMap(node);
        constructMapping2ndStep(node, mapping);
        return mapping;
    }

    /* access modifiers changed from: protected */
    public void constructMapping2ndStep(MappingNode node, Map<Object, Object> mapping) {
        for (NodeTuple tuple : node.getValue()) {
            Node keyNode = tuple.getKeyNode();
            Node valueNode = tuple.getValueNode();
            Object key = constructObject(keyNode);
            if (key != null) {
                try {
                    key.hashCode();
                } catch (Exception e) {
                    throw new ConstructorException("while constructing a mapping", node.getStartMark(), "found unacceptable key " + key, tuple.getKeyNode().getStartMark(), e);
                }
            }
            Object value = constructObject(valueNode);
            if (!keyNode.isTwoStepsConstruction()) {
                mapping.put(key, value);
            } else if (this.loadingConfig.getAllowRecursiveKeys()) {
                postponeMapFilling(mapping, key, value);
            } else {
                throw new YAMLException("Recursive key for mapping is detected but it is not configured to be allowed.");
            }
        }
    }

    /* access modifiers changed from: protected */
    public void postponeMapFilling(Map<Object, Object> mapping, Object key, Object value) {
        this.maps2fill.add(0, new RecursiveTuple(mapping, new RecursiveTuple(key, value)));
    }

    /* access modifiers changed from: protected */
    public void constructSet2ndStep(MappingNode node, Set<Object> set) {
        for (NodeTuple tuple : node.getValue()) {
            Node keyNode = tuple.getKeyNode();
            Object key = constructObject(keyNode);
            if (key != null) {
                try {
                    key.hashCode();
                } catch (Exception e) {
                    throw new ConstructorException("while constructing a Set", node.getStartMark(), "found unacceptable key " + key, tuple.getKeyNode().getStartMark(), e);
                }
            }
            if (keyNode.isTwoStepsConstruction()) {
                postponeSetFilling(set, key);
            } else {
                set.add(key);
            }
        }
    }

    /* access modifiers changed from: protected */
    public void postponeSetFilling(Set<Object> set, Object key) {
        this.sets2fill.add(0, new RecursiveTuple(set, key));
    }

    public void setPropertyUtils(PropertyUtils propertyUtils2) {
        this.propertyUtils = propertyUtils2;
        this.explicitPropertyUtils = true;
        for (TypeDescription typeDescription : this.typeDefinitions.values()) {
            typeDescription.setPropertyUtils(propertyUtils2);
        }
    }

    public final PropertyUtils getPropertyUtils() {
        if (this.propertyUtils == null) {
            this.propertyUtils = new PropertyUtils();
        }
        return this.propertyUtils;
    }

    public TypeDescription addTypeDescription(TypeDescription definition) {
        if (definition != null) {
            this.typeTags.put(definition.getTag(), definition.getType());
            definition.setPropertyUtils(getPropertyUtils());
            return this.typeDefinitions.put(definition.getType(), definition);
        }
        throw new NullPointerException("TypeDescription is required.");
    }

    private static class RecursiveTuple<T, K> {
        private final T _1;
        private final K _2;

        public RecursiveTuple(T _12, K _22) {
            this._1 = _12;
            this._2 = _22;
        }

        public K _2() {
            return this._2;
        }

        public T _1() {
            return this._1;
        }
    }

    public final boolean isExplicitPropertyUtils() {
        return this.explicitPropertyUtils;
    }

    public boolean isAllowDuplicateKeys() {
        return this.allowDuplicateKeys;
    }

    public void setAllowDuplicateKeys(boolean allowDuplicateKeys2) {
        this.allowDuplicateKeys = allowDuplicateKeys2;
    }

    public boolean isWrappedToRootException() {
        return this.wrappedToRootException;
    }

    public void setWrappedToRootException(boolean wrappedToRootException2) {
        this.wrappedToRootException = wrappedToRootException2;
    }

    public boolean isEnumCaseSensitive() {
        return this.enumCaseSensitive;
    }

    public void setEnumCaseSensitive(boolean enumCaseSensitive2) {
        this.enumCaseSensitive = enumCaseSensitive2;
    }
}
