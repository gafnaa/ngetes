package org.yaml.snakeyaml.extensions.compactnotation;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.constructor.Construct;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.introspector.Property;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;

public class CompactConstructor extends Constructor {
    private static final Pattern FIRST_PATTERN = Pattern.compile("(\\p{Alpha}.*)(\\s*)\\((.*?)\\)");
    private static final Pattern GUESS_COMPACT = Pattern.compile("\\p{Alpha}.*\\s*\\((?:,?\\s*(?:(?:\\w*)|(?:\\p{Alpha}\\w*\\s*=.+))\\s*)+\\)");
    private static final Pattern PROPERTY_NAME_PATTERN = Pattern.compile("\\s*(\\p{Alpha}\\w*)\\s*=(.+)");
    private Construct compactConstruct;

    public CompactConstructor(LoaderOptions loadingConfig) {
        super(loadingConfig);
    }

    public CompactConstructor() {
        super(new LoaderOptions());
    }

    /* access modifiers changed from: protected */
    public Object constructCompactFormat(ScalarNode node, CompactData data) {
        try {
            Object obj = createInstance(node, data);
            setProperties(obj, new HashMap<>(data.getProperties()));
            return obj;
        } catch (Exception e) {
            throw new YAMLException((Throwable) e);
        }
    }

    /* access modifiers changed from: protected */
    public Object createInstance(ScalarNode node, CompactData data) throws Exception {
        Class<?> clazz = getClassForName(data.getPrefix());
        Class[] clsArr = new Class[data.getArguments().size()];
        for (int i = 0; i < clsArr.length; i++) {
            clsArr[i] = String.class;
        }
        java.lang.reflect.Constructor<?> c = clazz.getDeclaredConstructor(clsArr);
        c.setAccessible(true);
        return c.newInstance(data.getArguments().toArray());
    }

    /* access modifiers changed from: protected */
    public void setProperties(Object bean, Map<String, Object> data) throws Exception {
        if (data != null) {
            for (Map.Entry<String, Object> entry : data.entrySet()) {
                String key = entry.getKey();
                try {
                    getPropertyUtils().getProperty(bean.getClass(), key).set(bean, entry.getValue());
                } catch (IllegalArgumentException e) {
                    throw new YAMLException("Cannot set property='" + key + "' with value='" + data.get(key) + "' (" + data.get(key).getClass() + ") in " + bean);
                }
            }
            return;
        }
        throw new NullPointerException("Data for Compact Object Notation cannot be null.");
    }

    public CompactData getCompactData(String scalar) {
        if (!scalar.endsWith(")") || scalar.indexOf(40) < 0) {
            return null;
        }
        Matcher m = FIRST_PATTERN.matcher(scalar);
        if (!m.matches()) {
            return null;
        }
        String tag = m.group(1).trim();
        String content = m.group(3);
        CompactData data = new CompactData(tag);
        if (content.length() == 0) {
            return data;
        }
        String[] names = content.split("\\s*,\\s*");
        for (String section : names) {
            if (section.indexOf(61) < 0) {
                data.getArguments().add(section);
            } else {
                Matcher sm = PROPERTY_NAME_PATTERN.matcher(section);
                if (!sm.matches()) {
                    return null;
                }
                data.getProperties().put(sm.group(1), sm.group(2).trim());
            }
        }
        return data;
    }

    private Construct getCompactConstruct() {
        if (this.compactConstruct == null) {
            this.compactConstruct = createCompactConstruct();
        }
        return this.compactConstruct;
    }

    /* access modifiers changed from: protected */
    public Construct createCompactConstruct() {
        return new ConstructCompactObject();
    }

    /* access modifiers changed from: protected */
    public Construct getConstructor(Node node) {
        if (node instanceof MappingNode) {
            List<NodeTuple> list = ((MappingNode) node).getValue();
            if (list.size() == 1) {
                Node key = list.get(0).getKeyNode();
                if ((key instanceof ScalarNode) && GUESS_COMPACT.matcher(((ScalarNode) key).getValue()).matches()) {
                    return getCompactConstruct();
                }
            }
        } else if ((node instanceof ScalarNode) && GUESS_COMPACT.matcher(((ScalarNode) node).getValue()).matches()) {
            return getCompactConstruct();
        }
        return super.getConstructor(node);
    }

    public class ConstructCompactObject extends Constructor.ConstructMapping {
        public ConstructCompactObject() {
            super();
        }

        public void construct2ndStep(Node node, Object object) {
            Node valueNode = ((MappingNode) node).getValue().iterator().next().getValueNode();
            if (valueNode instanceof MappingNode) {
                valueNode.setType(object.getClass());
                constructJavaBean2ndStep((MappingNode) valueNode, object);
                return;
            }
            CompactConstructor.this.applySequence(object, CompactConstructor.this.constructSequence((SequenceNode) valueNode));
        }

        /* JADX WARNING: type inference failed for: r2v6, types: [org.yaml.snakeyaml.nodes.Node] */
        /* JADX WARNING: Multi-variable type inference failed */
        /* Code decompiled incorrectly, please refer to instructions dump. */
        public java.lang.Object construct(org.yaml.snakeyaml.nodes.Node r4) {
            /*
                r3 = this;
                boolean r0 = r4 instanceof org.yaml.snakeyaml.nodes.MappingNode
                if (r0 == 0) goto L_0x0021
                r0 = r4
                org.yaml.snakeyaml.nodes.MappingNode r0 = (org.yaml.snakeyaml.nodes.MappingNode) r0
                java.util.List r1 = r0.getValue()
                java.util.Iterator r1 = r1.iterator()
                java.lang.Object r1 = r1.next()
                org.yaml.snakeyaml.nodes.NodeTuple r1 = (org.yaml.snakeyaml.nodes.NodeTuple) r1
                r2 = 1
                r4.setTwoStepsConstruction(r2)
                org.yaml.snakeyaml.nodes.Node r2 = r1.getKeyNode()
                r0 = r2
                org.yaml.snakeyaml.nodes.ScalarNode r0 = (org.yaml.snakeyaml.nodes.ScalarNode) r0
                goto L_0x0024
            L_0x0021:
                r0 = r4
                org.yaml.snakeyaml.nodes.ScalarNode r0 = (org.yaml.snakeyaml.nodes.ScalarNode) r0
            L_0x0024:
                org.yaml.snakeyaml.extensions.compactnotation.CompactConstructor r1 = org.yaml.snakeyaml.extensions.compactnotation.CompactConstructor.this
                java.lang.String r2 = r0.getValue()
                org.yaml.snakeyaml.extensions.compactnotation.CompactData r1 = r1.getCompactData(r2)
                if (r1 != 0) goto L_0x0037
                org.yaml.snakeyaml.extensions.compactnotation.CompactConstructor r2 = org.yaml.snakeyaml.extensions.compactnotation.CompactConstructor.this
                java.lang.String r2 = r2.constructScalar(r0)
                return r2
            L_0x0037:
                org.yaml.snakeyaml.extensions.compactnotation.CompactConstructor r2 = org.yaml.snakeyaml.extensions.compactnotation.CompactConstructor.this
                java.lang.Object r2 = r2.constructCompactFormat(r0, r1)
                return r2
            */
            throw new UnsupportedOperationException("Method not decompiled: org.yaml.snakeyaml.extensions.compactnotation.CompactConstructor.ConstructCompactObject.construct(org.yaml.snakeyaml.nodes.Node):java.lang.Object");
        }
    }

    /* access modifiers changed from: protected */
    public void applySequence(Object bean, List<?> value) {
        try {
            getPropertyUtils().getProperty(bean.getClass(), getSequencePropertyName(bean.getClass())).set(bean, value);
        } catch (Exception e) {
            throw new YAMLException((Throwable) e);
        }
    }

    /* access modifiers changed from: protected */
    public String getSequencePropertyName(Class<?> bean) {
        Set<Property> properties = getPropertyUtils().getProperties(bean);
        Iterator<Property> iterator = properties.iterator();
        while (iterator.hasNext()) {
            if (!List.class.isAssignableFrom(iterator.next().getType())) {
                iterator.remove();
            }
        }
        if (properties.size() == 0) {
            throw new YAMLException("No list property found in " + bean);
        } else if (properties.size() <= 1) {
            return properties.iterator().next().getName();
        } else {
            throw new YAMLException("Many list properties found in " + bean + "; Please override getSequencePropertyName() to specify which property to use.");
        }
    }
}
