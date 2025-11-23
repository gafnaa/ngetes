package org.yaml.snakeyaml.representer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.TypeDescription;
import org.yaml.snakeyaml.introspector.Property;
import org.yaml.snakeyaml.introspector.PropertyUtils;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeId;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.nodes.Tag;

public class Representer extends SafeRepresenter {
    protected Map<Class<? extends Object>, TypeDescription> typeDefinitions = Collections.emptyMap();

    public /* bridge */ /* synthetic */ Tag addClassTag(Class cls, Tag tag) {
        return super.addClassTag(cls, tag);
    }

    public /* bridge */ /* synthetic */ TimeZone getTimeZone() {
        return super.getTimeZone();
    }

    public /* bridge */ /* synthetic */ void setTimeZone(TimeZone timeZone) {
        super.setTimeZone(timeZone);
    }

    @Deprecated
    public Representer() {
        this.representers.put((Object) null, new RepresentJavaBean());
    }

    public Representer(DumperOptions options) {
        super(options);
        this.representers.put((Object) null, new RepresentJavaBean());
    }

    public TypeDescription addTypeDescription(TypeDescription td) {
        if (Collections.EMPTY_MAP == this.typeDefinitions) {
            this.typeDefinitions = new HashMap();
        }
        if (td.getTag() != null) {
            addClassTag(td.getType(), td.getTag());
        }
        td.setPropertyUtils(getPropertyUtils());
        return this.typeDefinitions.put(td.getType(), td);
    }

    public void setPropertyUtils(PropertyUtils propertyUtils) {
        super.setPropertyUtils(propertyUtils);
        for (TypeDescription typeDescription : this.typeDefinitions.values()) {
            typeDescription.setPropertyUtils(propertyUtils);
        }
    }

    protected class RepresentJavaBean implements Represent {
        protected RepresentJavaBean() {
        }

        public Node representData(Object data) {
            return Representer.this.representJavaBean(Representer.this.getProperties(data.getClass()), data);
        }
    }

    /* access modifiers changed from: protected */
    public MappingNode representJavaBean(Set<Property> properties, Object javaBean) {
        List<NodeTuple> value = new ArrayList<>(properties.size());
        Tag customTag = (Tag) this.classTags.get(javaBean.getClass());
        MappingNode node = new MappingNode(customTag != null ? customTag : new Tag((Class<? extends Object>) javaBean.getClass()), value, DumperOptions.FlowStyle.AUTO);
        this.representedObjects.put(javaBean, node);
        DumperOptions.FlowStyle bestStyle = DumperOptions.FlowStyle.FLOW;
        for (Property property : properties) {
            Object memberValue = property.get(javaBean);
            NodeTuple tuple = representJavaBeanProperty(javaBean, property, memberValue, memberValue == null ? null : (Tag) this.classTags.get(memberValue.getClass()));
            if (tuple != null) {
                if (!((ScalarNode) tuple.getKeyNode()).isPlain()) {
                    bestStyle = DumperOptions.FlowStyle.BLOCK;
                }
                Node nodeValue = tuple.getValueNode();
                if (!(nodeValue instanceof ScalarNode) || !((ScalarNode) nodeValue).isPlain()) {
                    bestStyle = DumperOptions.FlowStyle.BLOCK;
                }
                value.add(tuple);
            }
        }
        if (this.defaultFlowStyle != DumperOptions.FlowStyle.AUTO) {
            node.setFlowStyle(this.defaultFlowStyle);
        } else {
            node.setFlowStyle(bestStyle);
        }
        return node;
    }

    /* access modifiers changed from: protected */
    public NodeTuple representJavaBeanProperty(Object javaBean, Property property, Object propertyValue, Tag customTag) {
        ScalarNode nodeKey = (ScalarNode) representData(property.getName());
        boolean hasAlias = this.representedObjects.containsKey(propertyValue);
        Node nodeValue = representData(propertyValue);
        if (propertyValue != null && !hasAlias) {
            NodeId nodeId = nodeValue.getNodeId();
            if (customTag == null) {
                if (nodeId != NodeId.scalar) {
                    if (nodeId == NodeId.mapping && property.getType() == propertyValue.getClass() && !(propertyValue instanceof Map) && !nodeValue.getTag().equals(Tag.SET)) {
                        nodeValue.setTag(Tag.MAP);
                    }
                    checkGlobalTag(property, nodeValue, propertyValue);
                } else if (property.getType() != Enum.class && (propertyValue instanceof Enum)) {
                    nodeValue.setTag(Tag.STR);
                }
            }
        }
        return new NodeTuple(nodeKey, nodeValue);
    }

    /* access modifiers changed from: protected */
    public void checkGlobalTag(Property property, Node node, Object object) {
        Class<? extends Object>[] arguments;
        if ((object.getClass().isArray() && object.getClass().getComponentType().isPrimitive()) || (arguments = property.getActualTypeArguments()) == null) {
            return;
        }
        if (node.getNodeId() == NodeId.sequence) {
            Class<? extends Object> t = arguments[0];
            SequenceNode snode = (SequenceNode) node;
            Iterable<Object> memberList = Collections.EMPTY_LIST;
            if (object.getClass().isArray()) {
                memberList = Arrays.asList((Object[]) object);
            } else if (object instanceof Iterable) {
                memberList = (Iterable) object;
            }
            Iterator<Object> iter = memberList.iterator();
            if (iter.hasNext()) {
                for (Node childNode : snode.getValue()) {
                    Object member = iter.next();
                    if (member != null && t.equals(member.getClass()) && childNode.getNodeId() == NodeId.mapping) {
                        childNode.setTag(Tag.MAP);
                    }
                }
            }
        } else if (object instanceof Set) {
            Class<? extends Object> t2 = arguments[0];
            Iterator<NodeTuple> iter2 = ((MappingNode) node).getValue().iterator();
            for (Object member2 : (Set) object) {
                Node keyNode = iter2.next().getKeyNode();
                if (t2.equals(member2.getClass()) && keyNode.getNodeId() == NodeId.mapping) {
                    keyNode.setTag(Tag.MAP);
                }
            }
        } else if (object instanceof Map) {
            Class<? extends Object> keyType = arguments[0];
            Class<? extends Object> valueType = arguments[1];
            for (NodeTuple tuple : ((MappingNode) node).getValue()) {
                resetTag(keyType, tuple.getKeyNode());
                resetTag(valueType, tuple.getValueNode());
            }
        }
    }

    private void resetTag(Class<? extends Object> type, Node node) {
        if (!node.getTag().matches(type)) {
            return;
        }
        if (Enum.class.isAssignableFrom(type)) {
            node.setTag(Tag.STR);
        } else {
            node.setTag(Tag.MAP);
        }
    }

    /* access modifiers changed from: protected */
    public Set<Property> getProperties(Class<? extends Object> type) {
        if (this.typeDefinitions.containsKey(type)) {
            return this.typeDefinitions.get(type).getProperties();
        }
        return getPropertyUtils().getProperties(type);
    }
}
