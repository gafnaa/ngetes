package org.yaml.snakeyaml.constructor;

import java.lang.reflect.Array;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import kotlinx.coroutines.DebugKt;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.external.biz.base64Coder.Base64Coder;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeId;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.nodes.Tag;

public class SafeConstructor extends BaseConstructor {
    /* access modifiers changed from: private */
    public static final Map<String, Boolean> BOOL_VALUES = new HashMap();
    private static final int[][] RADIX_MAX;
    /* access modifiers changed from: private */
    public static final Pattern TIMESTAMP_REGEXP = Pattern.compile("^([0-9][0-9][0-9][0-9])-([0-9][0-9]?)-([0-9][0-9]?)(?:(?:[Tt]|[ \t]+)([0-9][0-9]?):([0-9][0-9]):([0-9][0-9])(?:\\.([0-9]*))?(?:[ \t]*(?:Z|([-+][0-9][0-9]?)(?::([0-9][0-9])?)?))?)?$");
    /* access modifiers changed from: private */
    public static final Pattern YMD_REGEXP = Pattern.compile("^([0-9][0-9][0-9][0-9])-([0-9][0-9]?)-([0-9][0-9]?)$");
    public static final ConstructUndefined undefinedConstructor = new ConstructUndefined();

    static {
        BOOL_VALUES.put("yes", Boolean.TRUE);
        BOOL_VALUES.put("no", Boolean.FALSE);
        BOOL_VALUES.put("true", Boolean.TRUE);
        BOOL_VALUES.put("false", Boolean.FALSE);
        BOOL_VALUES.put(DebugKt.DEBUG_PROPERTY_VALUE_ON, Boolean.TRUE);
        BOOL_VALUES.put(DebugKt.DEBUG_PROPERTY_VALUE_OFF, Boolean.FALSE);
        int[] iArr = new int[2];
        iArr[1] = 2;
        iArr[0] = 17;
        RADIX_MAX = (int[][]) Array.newInstance(Integer.TYPE, iArr);
        for (int radix : new int[]{2, 8, 10, 16}) {
            RADIX_MAX[radix] = new int[]{maxLen(Integer.MAX_VALUE, radix), maxLen(Long.MAX_VALUE, radix)};
        }
    }

    @Deprecated
    public SafeConstructor() {
        this(new LoaderOptions());
    }

    public SafeConstructor(LoaderOptions loadingConfig) {
        super(loadingConfig);
        this.yamlConstructors.put(Tag.NULL, new ConstructYamlNull());
        this.yamlConstructors.put(Tag.BOOL, new ConstructYamlBool());
        this.yamlConstructors.put(Tag.INT, new ConstructYamlInt());
        this.yamlConstructors.put(Tag.FLOAT, new ConstructYamlFloat());
        this.yamlConstructors.put(Tag.BINARY, new ConstructYamlBinary());
        this.yamlConstructors.put(Tag.TIMESTAMP, new ConstructYamlTimestamp());
        this.yamlConstructors.put(Tag.OMAP, new ConstructYamlOmap());
        this.yamlConstructors.put(Tag.PAIRS, new ConstructYamlPairs());
        this.yamlConstructors.put(Tag.SET, new ConstructYamlSet());
        this.yamlConstructors.put(Tag.STR, new ConstructYamlStr());
        this.yamlConstructors.put(Tag.SEQ, new ConstructYamlSeq());
        this.yamlConstructors.put(Tag.MAP, new ConstructYamlMap());
        this.yamlConstructors.put((Object) null, undefinedConstructor);
        this.yamlClassConstructors.put(NodeId.scalar, undefinedConstructor);
        this.yamlClassConstructors.put(NodeId.sequence, undefinedConstructor);
        this.yamlClassConstructors.put(NodeId.mapping, undefinedConstructor);
    }

    /* access modifiers changed from: protected */
    public void flattenMapping(MappingNode node) {
        flattenMapping(node, false);
    }

    /* access modifiers changed from: protected */
    public void flattenMapping(MappingNode node, boolean forceStringKeys) {
        processDuplicateKeys(node, forceStringKeys);
        if (node.isMerged()) {
            MappingNode node2 = node;
            node2.setValue(mergeNode(node2, true, new HashMap(), new ArrayList(), forceStringKeys));
            return;
        }
        boolean z = forceStringKeys;
    }

    /* access modifiers changed from: protected */
    public void processDuplicateKeys(MappingNode node) {
        processDuplicateKeys(node, false);
    }

    /* access modifiers changed from: protected */
    public void processDuplicateKeys(MappingNode node, boolean forceStringKeys) {
        List<NodeTuple> nodeValue = node.getValue();
        Map<Object, Integer> keys = new HashMap<>(nodeValue.size());
        TreeSet treeSet = new TreeSet();
        int i = 0;
        for (NodeTuple tuple : nodeValue) {
            Node keyNode = tuple.getKeyNode();
            if (!keyNode.getTag().equals(Tag.MERGE)) {
                if (forceStringKeys) {
                    if (keyNode instanceof ScalarNode) {
                        keyNode.setType(String.class);
                        keyNode.setTag(Tag.STR);
                    } else {
                        throw new YAMLException("Keys must be scalars but found: " + keyNode);
                    }
                }
                Object key = constructObject(keyNode);
                if (key != null && !forceStringKeys && keyNode.isTwoStepsConstruction()) {
                    if (this.loadingConfig.getAllowRecursiveKeys()) {
                        try {
                            key.hashCode();
                        } catch (Exception e) {
                            throw new ConstructorException("while constructing a mapping", node.getStartMark(), "found unacceptable key " + key, tuple.getKeyNode().getStartMark(), e);
                        }
                    } else {
                        throw new YAMLException("Recursive key for mapping is detected but it is not configured to be allowed.");
                    }
                }
                Integer prevIndex = keys.put(key, Integer.valueOf(i));
                if (prevIndex == null) {
                    continue;
                } else if (isAllowDuplicateKeys()) {
                    treeSet.add(prevIndex);
                } else {
                    throw new DuplicateKeyException(node.getStartMark(), key, tuple.getKeyNode().getStartMark());
                }
            }
            i++;
        }
        Iterator<Integer> indices2remove = treeSet.descendingIterator();
        while (indices2remove.hasNext()) {
            nodeValue.remove(indices2remove.next().intValue());
        }
    }

    private List<NodeTuple> mergeNode(MappingNode node, boolean isPreffered, Map<Object, Integer> key2index, List<NodeTuple> values, boolean forceStringKeys) {
        Iterator<NodeTuple> iter = node.getValue().iterator();
        while (iter.hasNext()) {
            NodeTuple nodeTuple = iter.next();
            Node keyNode = nodeTuple.getKeyNode();
            Node valueNode = nodeTuple.getValueNode();
            if (keyNode.getTag().equals(Tag.MERGE)) {
                iter.remove();
                switch (valueNode.getNodeId()) {
                    case mapping:
                        mergeNode((MappingNode) valueNode, false, key2index, values, forceStringKeys);
                        break;
                    case sequence:
                        for (Node subnode : ((SequenceNode) valueNode).getValue()) {
                            if (subnode instanceof MappingNode) {
                                mergeNode((MappingNode) subnode, false, key2index, values, forceStringKeys);
                            } else {
                                throw new ConstructorException("while constructing a mapping", node.getStartMark(), "expected a mapping for merging, but found " + subnode.getNodeId(), subnode.getStartMark());
                            }
                        }
                        Map<Object, Integer> map = key2index;
                        List<NodeTuple> list = values;
                        break;
                    default:
                        Map<Object, Integer> map2 = key2index;
                        List<NodeTuple> list2 = values;
                        throw new ConstructorException("while constructing a mapping", node.getStartMark(), "expected a mapping or list of mappings for merging, but found " + valueNode.getNodeId(), valueNode.getStartMark());
                }
            } else {
                Map<Object, Integer> map3 = key2index;
                List<NodeTuple> list3 = values;
                if (forceStringKeys) {
                    if (keyNode instanceof ScalarNode) {
                        keyNode.setType(String.class);
                        keyNode.setTag(Tag.STR);
                    } else {
                        throw new YAMLException("Keys must be scalars but found: " + keyNode);
                    }
                }
                Object key = constructObject(keyNode);
                if (!map3.containsKey(key)) {
                    list3.add(nodeTuple);
                    map3.put(key, Integer.valueOf(list3.size() - 1));
                } else if (isPreffered) {
                    list3.set(map3.get(key).intValue(), nodeTuple);
                }
            }
        }
        Map<Object, Integer> map4 = key2index;
        return values;
    }

    /* access modifiers changed from: protected */
    public void constructMapping2ndStep(MappingNode node, Map<Object, Object> mapping) {
        flattenMapping(node);
        super.constructMapping2ndStep(node, mapping);
    }

    /* access modifiers changed from: protected */
    public void constructSet2ndStep(MappingNode node, Set<Object> set) {
        flattenMapping(node);
        super.constructSet2ndStep(node, set);
    }

    public class ConstructYamlNull extends AbstractConstruct {
        public ConstructYamlNull() {
        }

        public Object construct(Node node) {
            if (node == null) {
                return null;
            }
            SafeConstructor.this.constructScalar((ScalarNode) node);
            return null;
        }
    }

    public class ConstructYamlBool extends AbstractConstruct {
        public ConstructYamlBool() {
        }

        public Object construct(Node node) {
            return SafeConstructor.BOOL_VALUES.get(SafeConstructor.this.constructScalar((ScalarNode) node).toLowerCase());
        }
    }

    public class ConstructYamlInt extends AbstractConstruct {
        public ConstructYamlInt() {
        }

        public Object construct(Node node) {
            int base;
            String value;
            String value2 = SafeConstructor.this.constructScalar((ScalarNode) node).replaceAll("_", "");
            if (!value2.isEmpty()) {
                int sign = 1;
                char first = value2.charAt(0);
                if (first == '-') {
                    sign = -1;
                    value2 = value2.substring(1);
                } else if (first == '+') {
                    value2 = value2.substring(1);
                }
                if ("0".equals(value2)) {
                    return 0;
                }
                if (value2.startsWith("0b")) {
                    value = value2.substring(2);
                    base = 2;
                } else if (value2.startsWith("0x")) {
                    value = value2.substring(2);
                    base = 16;
                } else if (value2.startsWith("0") != 0) {
                    value = value2.substring(1);
                    base = 8;
                } else if (value2.indexOf(58) == -1) {
                    return SafeConstructor.this.createNumber(sign, value2, 10);
                } else {
                    String[] digits = value2.split(":");
                    int bes = 1;
                    int val = 0;
                    int j = digits.length;
                    for (int i = 0; i < j; i++) {
                        int i2 = val;
                        val = (int) (((long) val) + (Long.parseLong(digits[(j - i) - 1]) * ((long) bes)));
                        bes *= 60;
                    }
                    return SafeConstructor.this.createNumber(sign, String.valueOf(val), 10);
                }
                return SafeConstructor.this.createNumber(sign, value, base);
            }
            throw new ConstructorException("while constructing an int", node.getStartMark(), "found empty value", node.getStartMark());
        }
    }

    private static int maxLen(int max, int radix) {
        return Integer.toString(max, radix).length();
    }

    private static int maxLen(long max, int radix) {
        return Long.toString(max, radix).length();
    }

    /* access modifiers changed from: private */
    public Number createNumber(int sign, String number, int radix) {
        boolean gtInt = false;
        int len = number != null ? number.length() : 0;
        if (sign < 0) {
            number = "-" + number;
        }
        int[] maxArr = radix < RADIX_MAX.length ? RADIX_MAX[radix] : null;
        if (maxArr != null) {
            if (len > maxArr[0]) {
                gtInt = true;
            }
            if (gtInt) {
                if (len > maxArr[1]) {
                    return new BigInteger(number, radix);
                }
                return createLongOrBigInteger(number, radix);
            }
        }
        try {
            return Integer.valueOf(number, radix);
        } catch (NumberFormatException e) {
            return createLongOrBigInteger(number, radix);
        }
    }

    protected static Number createLongOrBigInteger(String number, int radix) {
        try {
            return Long.valueOf(number, radix);
        } catch (NumberFormatException e) {
            return new BigInteger(number, radix);
        }
    }

    public class ConstructYamlFloat extends AbstractConstruct {
        public ConstructYamlFloat() {
        }

        public Object construct(Node node) {
            String value = SafeConstructor.this.constructScalar((ScalarNode) node).replaceAll("_", "");
            if (!value.isEmpty()) {
                int sign = 1;
                char first = value.charAt(0);
                if (first == '-') {
                    sign = -1;
                    value = value.substring(1);
                } else if (first == '+') {
                    value = value.substring(1);
                }
                String valLower = value.toLowerCase();
                if (".inf".equals(valLower)) {
                    return Double.valueOf(sign == -1 ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY);
                } else if (".nan".equals(valLower)) {
                    return Double.valueOf(Double.NaN);
                } else {
                    if (value.indexOf(58) == -1) {
                        return Double.valueOf(Double.valueOf(value).doubleValue() * ((double) sign));
                    }
                    String[] digits = value.split(":");
                    int bes = 1;
                    double val = 0.0d;
                    int j = digits.length;
                    for (int i = 0; i < j; i++) {
                        val += Double.parseDouble(digits[(j - i) - 1]) * ((double) bes);
                        bes *= 60;
                    }
                    return Double.valueOf(((double) sign) * val);
                }
            } else {
                throw new ConstructorException("while constructing a float", node.getStartMark(), "found empty value", node.getStartMark());
            }
        }
    }

    public class ConstructYamlBinary extends AbstractConstruct {
        public ConstructYamlBinary() {
        }

        public Object construct(Node node) {
            return Base64Coder.decode(SafeConstructor.this.constructScalar((ScalarNode) node).replaceAll("\\s", "").toCharArray());
        }
    }

    public static class ConstructYamlTimestamp extends AbstractConstruct {
        private Calendar calendar;

        public Calendar getCalendar() {
            return this.calendar;
        }

        public Object construct(Node node) {
            TimeZone timeZone;
            ScalarNode scalar = (ScalarNode) node;
            String nodeValue = scalar.getValue();
            Matcher match = SafeConstructor.YMD_REGEXP.matcher(nodeValue);
            if (match.matches()) {
                String year_s = match.group(1);
                String month_s = match.group(2);
                String day_s = match.group(3);
                this.calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
                this.calendar.clear();
                this.calendar.set(1, Integer.parseInt(year_s));
                this.calendar.set(2, Integer.parseInt(month_s) - 1);
                this.calendar.set(5, Integer.parseInt(day_s));
                return this.calendar.getTime();
            }
            Matcher match2 = SafeConstructor.TIMESTAMP_REGEXP.matcher(nodeValue);
            if (match2.matches()) {
                String year_s2 = match2.group(1);
                String month_s2 = match2.group(2);
                String day_s2 = match2.group(3);
                String hour_s = match2.group(4);
                String min_s = match2.group(5);
                String seconds = match2.group(6);
                String millis = match2.group(7);
                if (millis != null) {
                    seconds = seconds + "." + millis;
                }
                double fractions = Double.parseDouble(seconds);
                int sec_s = (int) Math.round(Math.floor(fractions));
                String year_s3 = year_s2;
                String str = "UTC";
                int usec = (int) Math.round((fractions - ((double) sec_s)) * 1000.0d);
                String timezoneh_s = match2.group(8);
                String timezonem_s = match2.group(9);
                if (timezoneh_s != null) {
                    ScalarNode scalarNode = scalar;
                    timeZone = TimeZone.getTimeZone("GMT" + timezoneh_s + (timezonem_s != null ? ":" + timezonem_s : "00"));
                } else {
                    timeZone = TimeZone.getTimeZone(str);
                }
                this.calendar = Calendar.getInstance(timeZone);
                TimeZone timeZone2 = timeZone;
                this.calendar.set(1, Integer.parseInt(year_s3));
                this.calendar.set(2, Integer.parseInt(month_s2) - 1);
                this.calendar.set(5, Integer.parseInt(day_s2));
                this.calendar.set(11, Integer.parseInt(hour_s));
                this.calendar.set(12, Integer.parseInt(min_s));
                this.calendar.set(13, sec_s);
                this.calendar.set(14, usec);
                return this.calendar.getTime();
            }
            throw new YAMLException("Unexpected timestamp: " + nodeValue);
        }
    }

    public class ConstructYamlOmap extends AbstractConstruct {
        public ConstructYamlOmap() {
        }

        public Object construct(Node node) {
            Map<Object, Object> omap = new LinkedHashMap<>();
            if (node instanceof SequenceNode) {
                for (Node subnode : ((SequenceNode) node).getValue()) {
                    if (subnode instanceof MappingNode) {
                        MappingNode mnode = (MappingNode) subnode;
                        if (mnode.getValue().size() == 1) {
                            omap.put(SafeConstructor.this.constructObject(mnode.getValue().get(0).getKeyNode()), SafeConstructor.this.constructObject(mnode.getValue().get(0).getValueNode()));
                        } else {
                            throw new ConstructorException("while constructing an ordered map", node.getStartMark(), "expected a single mapping item, but found " + mnode.getValue().size() + " items", mnode.getStartMark());
                        }
                    } else {
                        throw new ConstructorException("while constructing an ordered map", node.getStartMark(), "expected a mapping of length 1, but found " + subnode.getNodeId(), subnode.getStartMark());
                    }
                }
                return omap;
            }
            throw new ConstructorException("while constructing an ordered map", node.getStartMark(), "expected a sequence, but found " + node.getNodeId(), node.getStartMark());
        }
    }

    public class ConstructYamlPairs extends AbstractConstruct {
        public ConstructYamlPairs() {
        }

        public Object construct(Node node) {
            if (node instanceof SequenceNode) {
                SequenceNode snode = (SequenceNode) node;
                List<Object[]> pairs = new ArrayList<>(snode.getValue().size());
                for (Node subnode : snode.getValue()) {
                    if (subnode instanceof MappingNode) {
                        MappingNode mnode = (MappingNode) subnode;
                        if (mnode.getValue().size() == 1) {
                            pairs.add(new Object[]{SafeConstructor.this.constructObject(mnode.getValue().get(0).getKeyNode()), SafeConstructor.this.constructObject(mnode.getValue().get(0).getValueNode())});
                        } else {
                            throw new ConstructorException("while constructing pairs", node.getStartMark(), "expected a single mapping item, but found " + mnode.getValue().size() + " items", mnode.getStartMark());
                        }
                    } else {
                        throw new ConstructorException("while constructingpairs", node.getStartMark(), "expected a mapping of length 1, but found " + subnode.getNodeId(), subnode.getStartMark());
                    }
                }
                return pairs;
            }
            throw new ConstructorException("while constructing pairs", node.getStartMark(), "expected a sequence, but found " + node.getNodeId(), node.getStartMark());
        }
    }

    public class ConstructYamlSet implements Construct {
        public ConstructYamlSet() {
        }

        public Object construct(Node node) {
            if (!node.isTwoStepsConstruction()) {
                return SafeConstructor.this.constructSet((MappingNode) node);
            }
            if (SafeConstructor.this.constructedObjects.containsKey(node)) {
                return SafeConstructor.this.constructedObjects.get(node);
            }
            return SafeConstructor.this.createDefaultSet(((MappingNode) node).getValue().size());
        }

        public void construct2ndStep(Node node, Object object) {
            if (node.isTwoStepsConstruction()) {
                SafeConstructor.this.constructSet2ndStep((MappingNode) node, (Set) object);
                return;
            }
            throw new YAMLException("Unexpected recursive set structure. Node: " + node);
        }
    }

    public class ConstructYamlStr extends AbstractConstruct {
        public ConstructYamlStr() {
        }

        public Object construct(Node node) {
            return SafeConstructor.this.constructScalar((ScalarNode) node);
        }
    }

    public class ConstructYamlSeq implements Construct {
        public ConstructYamlSeq() {
        }

        public Object construct(Node node) {
            SequenceNode seqNode = (SequenceNode) node;
            if (node.isTwoStepsConstruction()) {
                return SafeConstructor.this.newList(seqNode);
            }
            return SafeConstructor.this.constructSequence(seqNode);
        }

        public void construct2ndStep(Node node, Object data) {
            if (node.isTwoStepsConstruction()) {
                SafeConstructor.this.constructSequenceStep2((SequenceNode) node, (List) data);
                return;
            }
            throw new YAMLException("Unexpected recursive sequence structure. Node: " + node);
        }
    }

    public class ConstructYamlMap implements Construct {
        public ConstructYamlMap() {
        }

        public Object construct(Node node) {
            MappingNode mnode = (MappingNode) node;
            if (node.isTwoStepsConstruction()) {
                return SafeConstructor.this.createDefaultMap(mnode.getValue().size());
            }
            return SafeConstructor.this.constructMapping(mnode);
        }

        public void construct2ndStep(Node node, Object object) {
            if (node.isTwoStepsConstruction()) {
                SafeConstructor.this.constructMapping2ndStep((MappingNode) node, (Map) object);
                return;
            }
            throw new YAMLException("Unexpected recursive mapping structure. Node: " + node);
        }
    }

    public static final class ConstructUndefined extends AbstractConstruct {
        public Object construct(Node node) {
            throw new ConstructorException((String) null, (Mark) null, "could not determine a constructor for the tag " + node.getTag(), node.getStartMark());
        }
    }
}
