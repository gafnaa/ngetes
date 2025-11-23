package org.yaml.snakeyaml.constructor;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.TypeDescription;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.introspector.Property;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeId;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.util.EnumUtils;

public class Constructor extends SafeConstructor {
    @Deprecated
    public Constructor() {
        this((Class<? extends Object>) Object.class);
    }

    public Constructor(LoaderOptions loadingConfig) {
        this((Class<? extends Object>) Object.class, loadingConfig);
    }

    public Constructor(Class<? extends Object> theRoot) {
        this(new TypeDescription(checkRoot(theRoot)));
    }

    public Constructor(Class<? extends Object> theRoot, LoaderOptions loadingConfig) {
        this(new TypeDescription(checkRoot(theRoot)), (Collection<TypeDescription>) null, loadingConfig);
    }

    private static Class<? extends Object> checkRoot(Class<? extends Object> theRoot) {
        if (theRoot != null) {
            return theRoot;
        }
        throw new NullPointerException("Root class must be provided.");
    }

    @Deprecated
    public Constructor(TypeDescription theRoot) {
        this(theRoot, (Collection<TypeDescription>) null, new LoaderOptions());
    }

    public Constructor(TypeDescription theRoot, LoaderOptions loadingConfig) {
        this(theRoot, (Collection<TypeDescription>) null, loadingConfig);
    }

    public Constructor(TypeDescription theRoot, Collection<TypeDescription> moreTDs, LoaderOptions loadingConfig) {
        super(loadingConfig);
        if (theRoot != null) {
            this.yamlConstructors.put((Object) null, new ConstructYamlObject());
            if (!Object.class.equals(theRoot.getType())) {
                this.rootTag = new Tag(theRoot.getType());
            }
            this.yamlClassConstructors.put(NodeId.scalar, new ConstructScalar());
            this.yamlClassConstructors.put(NodeId.mapping, new ConstructMapping());
            this.yamlClassConstructors.put(NodeId.sequence, new ConstructSequence());
            addTypeDescription(theRoot);
            if (moreTDs != null) {
                for (TypeDescription td : moreTDs) {
                    addTypeDescription(td);
                }
                return;
            }
            return;
        }
        throw new NullPointerException("Root type must be provided.");
    }

    public Constructor(String theRoot) throws ClassNotFoundException {
        this((Class<? extends Object>) Class.forName(check(theRoot)));
    }

    public Constructor(String theRoot, LoaderOptions loadingConfig) throws ClassNotFoundException {
        this((Class<? extends Object>) Class.forName(check(theRoot)), loadingConfig);
    }

    private static final String check(String s) {
        if (s == null) {
            throw new NullPointerException("Root type must be provided.");
        } else if (s.trim().length() != 0) {
            return s;
        } else {
            throw new YAMLException("Root type must be provided.");
        }
    }

    protected class ConstructMapping implements Construct {
        protected ConstructMapping() {
        }

        public Object construct(Node node) {
            MappingNode mnode = (MappingNode) node;
            if (Map.class.isAssignableFrom(node.getType())) {
                if (node.isTwoStepsConstruction()) {
                    return Constructor.this.newMap(mnode);
                }
                return Constructor.this.constructMapping(mnode);
            } else if (!Collection.class.isAssignableFrom(node.getType())) {
                Object obj = Constructor.this.newInstance(mnode);
                if (obj == BaseConstructor.NOT_INSTANTIATED_OBJECT) {
                    throw new ConstructorException((String) null, (Mark) null, "Can't create an instance for " + mnode.getTag(), node.getStartMark());
                } else if (node.isTwoStepsConstruction()) {
                    return obj;
                } else {
                    return constructJavaBean2ndStep(mnode, obj);
                }
            } else if (node.isTwoStepsConstruction()) {
                return Constructor.this.newSet(mnode);
            } else {
                return Constructor.this.constructSet(mnode);
            }
        }

        public void construct2ndStep(Node node, Object object) {
            if (Map.class.isAssignableFrom(node.getType())) {
                Constructor.this.constructMapping2ndStep((MappingNode) node, (Map) object);
            } else if (Set.class.isAssignableFrom(node.getType())) {
                Constructor.this.constructSet2ndStep((MappingNode) node, (Set) object);
            } else {
                constructJavaBean2ndStep((MappingNode) node, object);
            }
        }

        /* JADX DEBUG: Multi-variable search result rejected for TypeSearchVarInfo{r0v15, resolved type: java.lang.String} */
        /* JADX DEBUG: Multi-variable search result rejected for TypeSearchVarInfo{r0v16, resolved type: java.lang.Float} */
        /* JADX WARNING: type inference failed for: r16v3 */
        /* access modifiers changed from: protected */
        /* JADX WARNING: Multi-variable type inference failed */
        /* JADX WARNING: Unknown variable types count: 1 */
        /* Code decompiled incorrectly, please refer to instructions dump. */
        public java.lang.Object constructJavaBean2ndStep(org.yaml.snakeyaml.nodes.MappingNode r21, java.lang.Object r22) {
            /*
                r20 = this;
                r1 = r20
                r2 = r22
                org.yaml.snakeyaml.constructor.Constructor r0 = org.yaml.snakeyaml.constructor.Constructor.this
                r3 = 1
                java.lang.Boolean r4 = java.lang.Boolean.valueOf(r3)
                r5 = r21
                r0.flattenMapping(r5, r3)
                java.lang.Class r6 = r5.getType()
                java.util.List r7 = r5.getValue()
                java.util.Iterator r0 = r7.iterator()
            L_0x001c:
                boolean r8 = r0.hasNext()
                if (r8 == 0) goto L_0x0194
                java.lang.Object r8 = r0.next()
                org.yaml.snakeyaml.nodes.NodeTuple r8 = (org.yaml.snakeyaml.nodes.NodeTuple) r8
                org.yaml.snakeyaml.nodes.Node r9 = r8.getValueNode()
                org.yaml.snakeyaml.constructor.Constructor r10 = org.yaml.snakeyaml.constructor.Constructor.this
                org.yaml.snakeyaml.nodes.Node r11 = r8.getKeyNode()
                java.lang.Object r10 = r10.constructObject(r11)
                java.lang.String r10 = (java.lang.String) r10
                org.yaml.snakeyaml.constructor.Constructor r11 = org.yaml.snakeyaml.constructor.Constructor.this     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                java.util.Map r11 = r11.typeDefinitions     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                java.lang.Object r11 = r11.get(r6)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                org.yaml.snakeyaml.TypeDescription r11 = (org.yaml.snakeyaml.TypeDescription) r11     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r11 != 0) goto L_0x0049
                org.yaml.snakeyaml.introspector.Property r12 = r1.getProperty(r6, r10)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                goto L_0x004d
            L_0x0049:
                org.yaml.snakeyaml.introspector.Property r12 = r11.getProperty(r10)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
            L_0x004d:
                boolean r13 = r12.isWritable()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r13 == 0) goto L_0x0139
                java.lang.Class r13 = r12.getType()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r9.setType(r13)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r11 == 0) goto L_0x0065
                boolean r14 = r11.setupPropertyType(r10, r9)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r14 == 0) goto L_0x0065
                r14 = r3
                goto L_0x0066
            L_0x0065:
                r14 = 0
            L_0x0066:
                if (r14 != 0) goto L_0x00d2
                org.yaml.snakeyaml.nodes.NodeId r15 = r9.getNodeId()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r16 = r3
                org.yaml.snakeyaml.nodes.NodeId r3 = org.yaml.snakeyaml.nodes.NodeId.scalar     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r15 == r3) goto L_0x00cf
                java.lang.Class[] r3 = r12.getActualTypeArguments()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r3 == 0) goto L_0x00cc
                int r15 = r3.length     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r15 <= 0) goto L_0x00cc
                org.yaml.snakeyaml.nodes.NodeId r15 = r9.getNodeId()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r17 = 0
                org.yaml.snakeyaml.nodes.NodeId r13 = org.yaml.snakeyaml.nodes.NodeId.sequence     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r15 != r13) goto L_0x0090
                r13 = r3[r17]     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r15 = r9
                org.yaml.snakeyaml.nodes.SequenceNode r15 = (org.yaml.snakeyaml.nodes.SequenceNode) r15     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r15.setListType(r13)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r19 = r0
                goto L_0x00d6
            L_0x0090:
                java.lang.Class<java.util.Map> r13 = java.util.Map.class
                java.lang.Class r15 = r9.getType()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                boolean r13 = r13.isAssignableFrom(r15)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r13 == 0) goto L_0x00b1
                r13 = r3[r17]     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r15 = r3[r16]     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r17 = r9
                org.yaml.snakeyaml.nodes.MappingNode r17 = (org.yaml.snakeyaml.nodes.MappingNode) r17     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r18 = r17
                r19 = r0
                r0 = r18
                r0.setTypes(r13, r15)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r0.setUseClassConstructor(r4)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                goto L_0x00cb
            L_0x00b1:
                r19 = r0
                java.lang.Class<java.util.Collection> r0 = java.util.Collection.class
                java.lang.Class r13 = r9.getType()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                boolean r0 = r0.isAssignableFrom(r13)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r0 == 0) goto L_0x00cb
                r0 = r3[r17]     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r13 = r9
                org.yaml.snakeyaml.nodes.MappingNode r13 = (org.yaml.snakeyaml.nodes.MappingNode) r13     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r13.setOnlyKeyType(r0)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r13.setUseClassConstructor(r4)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                goto L_0x00d6
            L_0x00cb:
                goto L_0x00d6
            L_0x00cc:
                r19 = r0
                goto L_0x00d6
            L_0x00cf:
                r19 = r0
                goto L_0x00d6
            L_0x00d2:
                r19 = r0
                r16 = r3
            L_0x00d6:
                if (r11 == 0) goto L_0x00dd
                java.lang.Object r0 = r1.newInstance(r11, r10, r9)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                goto L_0x00e3
            L_0x00dd:
                org.yaml.snakeyaml.constructor.Constructor r0 = org.yaml.snakeyaml.constructor.Constructor.this     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                java.lang.Object r0 = r0.constructObject(r9)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
            L_0x00e3:
                java.lang.Class r3 = r12.getType()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                java.lang.Class r13 = java.lang.Float.TYPE     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r3 == r13) goto L_0x00f4
                java.lang.Class r3 = r12.getType()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                java.lang.Class<java.lang.Float> r13 = java.lang.Float.class
                if (r3 != r13) goto L_0x0104
            L_0x00f4:
                boolean r3 = r0 instanceof java.lang.Double     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r3 == 0) goto L_0x0104
                r3 = r0
                java.lang.Double r3 = (java.lang.Double) r3     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                float r3 = r3.floatValue()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                java.lang.Float r3 = java.lang.Float.valueOf(r3)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r0 = r3
            L_0x0104:
                java.lang.Class r3 = r12.getType()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                java.lang.Class<java.lang.String> r13 = java.lang.String.class
                if (r3 != r13) goto L_0x0127
                org.yaml.snakeyaml.nodes.Tag r3 = org.yaml.snakeyaml.nodes.Tag.BINARY     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                org.yaml.snakeyaml.nodes.Tag r13 = r9.getTag()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                boolean r3 = r3.equals(r13)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r3 == 0) goto L_0x0127
                boolean r3 = r0 instanceof byte[]     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r3 == 0) goto L_0x0127
                java.lang.String r3 = new java.lang.String     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r13 = r0
                byte[] r13 = (byte[]) r13     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                byte[] r13 = (byte[]) r13     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r3.<init>(r13)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r0 = r3
            L_0x0127:
                if (r11 == 0) goto L_0x012f
                boolean r3 = r11.setProperty(r2, r10, r0)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                if (r3 != 0) goto L_0x0132
            L_0x012f:
                r12.set(r2, r0)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
            L_0x0132:
                r3 = r16
                r0 = r19
                goto L_0x001c
            L_0x0139:
                org.yaml.snakeyaml.error.YAMLException r0 = new org.yaml.snakeyaml.error.YAMLException     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                java.lang.StringBuilder r3 = new java.lang.StringBuilder     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r3.<init>()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                java.lang.String r4 = "No writable property '"
                java.lang.StringBuilder r3 = r3.append(r4)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                java.lang.StringBuilder r3 = r3.append(r10)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                java.lang.String r4 = "' on class: "
                java.lang.StringBuilder r3 = r3.append(r4)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                java.lang.String r4 = r6.getName()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                java.lang.StringBuilder r3 = r3.append(r4)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                java.lang.String r3 = r3.toString()     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                r0.<init>((java.lang.String) r3)     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
                throw r0     // Catch:{ DuplicateKeyException -> 0x0192, Exception -> 0x0160 }
            L_0x0160:
                r0 = move-exception
                r16 = r0
                org.yaml.snakeyaml.constructor.ConstructorException r11 = new org.yaml.snakeyaml.constructor.ConstructorException
                java.lang.StringBuilder r0 = new java.lang.StringBuilder
                r0.<init>()
                java.lang.String r3 = "Cannot create property="
                java.lang.StringBuilder r0 = r0.append(r3)
                java.lang.StringBuilder r0 = r0.append(r10)
                java.lang.String r3 = " for JavaBean="
                java.lang.StringBuilder r0 = r0.append(r3)
                java.lang.StringBuilder r0 = r0.append(r2)
                java.lang.String r12 = r0.toString()
                org.yaml.snakeyaml.error.Mark r13 = r5.getStartMark()
                java.lang.String r14 = r16.getMessage()
                org.yaml.snakeyaml.error.Mark r15 = r9.getStartMark()
                r11.<init>(r12, r13, r14, r15, r16)
                throw r11
            L_0x0192:
                r0 = move-exception
                throw r0
            L_0x0194:
                return r2
            */
            throw new UnsupportedOperationException("Method not decompiled: org.yaml.snakeyaml.constructor.Constructor.ConstructMapping.constructJavaBean2ndStep(org.yaml.snakeyaml.nodes.MappingNode, java.lang.Object):java.lang.Object");
        }

        private Object newInstance(TypeDescription memberDescription, String propertyName, Node node) {
            Object newInstance = memberDescription.newInstance(propertyName, node);
            if (newInstance == null) {
                return Constructor.this.constructObject(node);
            }
            Constructor.this.constructedObjects.put(node, newInstance);
            return Constructor.this.constructObjectNoCheck(node);
        }

        /* access modifiers changed from: protected */
        public Property getProperty(Class<? extends Object> type, String name) {
            return Constructor.this.getPropertyUtils().getProperty(type, name);
        }
    }

    protected class ConstructYamlObject implements Construct {
        protected ConstructYamlObject() {
        }

        private Construct getConstructor(Node node) {
            node.setType(Constructor.this.getClassForNode(node));
            return (Construct) Constructor.this.yamlClassConstructors.get(node.getNodeId());
        }

        public Object construct(Node node) {
            try {
                return getConstructor(node).construct(node);
            } catch (ConstructorException e) {
                throw e;
            } catch (Exception e2) {
                Exception e3 = e2;
                throw new ConstructorException((String) null, (Mark) null, "Can't construct a java object for " + node.getTag() + "; exception=" + e3.getMessage(), node.getStartMark(), e3);
            }
        }

        public void construct2ndStep(Node node, Object object) {
            try {
                getConstructor(node).construct2ndStep(node, object);
            } catch (Exception e) {
                Exception e2 = e;
                throw new ConstructorException((String) null, (Mark) null, "Can't construct a second step for a java object for " + node.getTag() + "; exception=" + e2.getMessage(), node.getStartMark(), e2);
            }
        }
    }

    protected class ConstructScalar extends AbstractConstruct {
        protected ConstructScalar() {
        }

        public Object construct(Node nnode) {
            Object argument;
            ScalarNode node = (ScalarNode) nnode;
            Class<? extends Object> type = node.getType();
            Object instance = Constructor.this.newInstance(type, node, false);
            if (instance != BaseConstructor.NOT_INSTANTIATED_OBJECT) {
                return instance;
            }
            if (type.isPrimitive() || type == String.class || Number.class.isAssignableFrom(type) || type == Boolean.class || Date.class.isAssignableFrom(type) || type == Character.class || type == BigInteger.class || type == BigDecimal.class || Enum.class.isAssignableFrom(type) || Tag.BINARY.equals(node.getTag()) || Calendar.class.isAssignableFrom(type) || type == UUID.class) {
                return constructStandardJavaInstance(type, node);
            }
            java.lang.reflect.Constructor<?> javaConstructor = null;
            int oneArgCount = 0;
            for (java.lang.reflect.Constructor<?> c : type.getDeclaredConstructors()) {
                if (c.getParameterTypes().length == 1) {
                    oneArgCount++;
                    javaConstructor = c;
                }
            }
            if (javaConstructor != null) {
                if (oneArgCount == 1) {
                    argument = constructStandardJavaInstance(javaConstructor.getParameterTypes()[0], node);
                } else {
                    argument = Constructor.this.constructScalar(node);
                    try {
                        javaConstructor = type.getDeclaredConstructor(new Class[]{String.class});
                    } catch (Exception e) {
                        throw new YAMLException("Can't construct a java object for scalar " + node.getTag() + "; No String constructor found. Exception=" + e.getMessage(), e);
                    }
                }
                try {
                    javaConstructor.setAccessible(true);
                    return javaConstructor.newInstance(new Object[]{argument});
                } catch (Exception e2) {
                    Exception e3 = e2;
                    throw new ConstructorException((String) null, (Mark) null, "Can't construct a java object for scalar " + node.getTag() + "; exception=" + e3.getMessage(), node.getStartMark(), e3);
                }
            } else {
                throw new YAMLException("No single argument constructor found for " + type);
            }
        }

        private Object constructStandardJavaInstance(Class type, ScalarNode node) {
            Object result;
            if (type == String.class) {
                return ((Construct) Constructor.this.yamlConstructors.get(Tag.STR)).construct(node);
            }
            if (type == Boolean.class || type == Boolean.TYPE) {
                return ((Construct) Constructor.this.yamlConstructors.get(Tag.BOOL)).construct(node);
            }
            if (type == Character.class || type == Character.TYPE) {
                String ch = (String) ((Construct) Constructor.this.yamlConstructors.get(Tag.STR)).construct(node);
                if (ch.length() == 0) {
                    return null;
                }
                if (ch.length() == 1) {
                    return Character.valueOf(ch.charAt(0));
                }
                throw new YAMLException("Invalid node Character: '" + ch + "'; length: " + ch.length());
            } else if (Date.class.isAssignableFrom(type)) {
                Date date = (Date) ((Construct) Constructor.this.yamlConstructors.get(Tag.TIMESTAMP)).construct(node);
                if (type == Date.class) {
                    return date;
                }
                try {
                    return type.getConstructor(new Class[]{Long.TYPE}).newInstance(new Object[]{Long.valueOf(date.getTime())});
                } catch (RuntimeException e) {
                    throw e;
                } catch (Exception e2) {
                    throw new YAMLException("Cannot construct: '" + type + "'");
                }
            } else if (type == Float.class || type == Double.class || type == Float.TYPE || type == Double.TYPE || type == BigDecimal.class) {
                if (type == BigDecimal.class) {
                    return new BigDecimal(node.getValue());
                }
                Object result2 = ((Construct) Constructor.this.yamlConstructors.get(Tag.FLOAT)).construct(node);
                if (type == Float.class || type == Float.TYPE) {
                    return Float.valueOf(((Double) result2).floatValue());
                }
                return result2;
            } else if (type == Byte.class || type == Short.class || type == Integer.class || type == Long.class || type == BigInteger.class || type == Byte.TYPE || type == Short.TYPE || type == Integer.TYPE || type == Long.TYPE) {
                Object result3 = ((Construct) Constructor.this.yamlConstructors.get(Tag.INT)).construct(node);
                if (type == Byte.class || type == Byte.TYPE) {
                    return Byte.valueOf(Integer.valueOf(result3.toString()).byteValue());
                }
                if (type == Short.class || type == Short.TYPE) {
                    return Short.valueOf(Integer.valueOf(result3.toString()).shortValue());
                }
                if (type == Integer.class || type == Integer.TYPE) {
                    return Integer.valueOf(Integer.parseInt(result3.toString()));
                }
                if (type == Long.class || type == Long.TYPE) {
                    return Long.valueOf(result3.toString());
                }
                return new BigInteger(result3.toString());
            } else if (Enum.class.isAssignableFrom(type)) {
                String enumValueName = node.getValue();
                try {
                    if (Constructor.this.loadingConfig.isEnumCaseSensitive()) {
                        result = Enum.valueOf(type, enumValueName);
                    } else {
                        result = EnumUtils.findEnumInsensitiveCase(type, enumValueName);
                    }
                    return result;
                } catch (Exception e3) {
                    throw new YAMLException("Unable to find enum value '" + enumValueName + "' for enum class: " + type.getName());
                }
            } else if (Calendar.class.isAssignableFrom(type)) {
                SafeConstructor.ConstructYamlTimestamp contr = new SafeConstructor.ConstructYamlTimestamp();
                contr.construct(node);
                return contr.getCalendar();
            } else if (Number.class.isAssignableFrom(type)) {
                return new SafeConstructor.ConstructYamlFloat().construct(node);
            } else {
                if (UUID.class == type) {
                    return UUID.fromString(node.getValue());
                }
                if (Constructor.this.yamlConstructors.containsKey(node.getTag())) {
                    return ((Construct) Constructor.this.yamlConstructors.get(node.getTag())).construct(node);
                }
                throw new YAMLException("Unsupported class: " + type);
            }
        }
    }

    protected class ConstructSequence implements Construct {
        protected ConstructSequence() {
        }

        public Object construct(Node node) {
            SequenceNode snode = (SequenceNode) node;
            if (Set.class.isAssignableFrom(node.getType())) {
                if (!node.isTwoStepsConstruction()) {
                    return Constructor.this.constructSet(snode);
                }
                throw new YAMLException("Set cannot be recursive.");
            } else if (Collection.class.isAssignableFrom(node.getType())) {
                if (node.isTwoStepsConstruction()) {
                    return Constructor.this.newList(snode);
                }
                return Constructor.this.constructSequence(snode);
            } else if (!node.getType().isArray()) {
                List<java.lang.reflect.Constructor<?>> possibleConstructors = new ArrayList<>(snode.getValue().size());
                for (java.lang.reflect.Constructor<?> constructor : node.getType().getDeclaredConstructors()) {
                    if (snode.getValue().size() == constructor.getParameterTypes().length) {
                        possibleConstructors.add(constructor);
                    }
                }
                if (!possibleConstructors.isEmpty()) {
                    if (possibleConstructors.size() == 1) {
                        Object[] argumentList = new Object[snode.getValue().size()];
                        java.lang.reflect.Constructor<?> c = possibleConstructors.get(0);
                        int index = 0;
                        for (Node argumentNode : snode.getValue()) {
                            argumentNode.setType(c.getParameterTypes()[index]);
                            argumentList[index] = Constructor.this.constructObject(argumentNode);
                            index++;
                        }
                        try {
                            c.setAccessible(true);
                            return c.newInstance(argumentList);
                        } catch (Exception e) {
                            throw new YAMLException((Throwable) e);
                        }
                    } else {
                        List<? extends Object> constructSequence = Constructor.this.constructSequence(snode);
                        Class<?>[] parameterTypes = new Class[constructSequence.size()];
                        int index2 = 0;
                        for (Object parameter : constructSequence) {
                            parameterTypes[index2] = parameter.getClass();
                            index2++;
                        }
                        for (java.lang.reflect.Constructor<?> c2 : possibleConstructors) {
                            Class<?>[] argTypes = c2.getParameterTypes();
                            boolean foundConstructor = true;
                            int i = 0;
                            while (true) {
                                if (i >= argTypes.length) {
                                    break;
                                } else if (!wrapIfPrimitive(argTypes[i]).isAssignableFrom(parameterTypes[i])) {
                                    foundConstructor = false;
                                    continue;
                                    break;
                                } else {
                                    i++;
                                }
                            }
                            if (foundConstructor) {
                                try {
                                    c2.setAccessible(true);
                                    return c2.newInstance(constructSequence.toArray());
                                } catch (Exception e2) {
                                    throw new YAMLException((Throwable) e2);
                                }
                            }
                        }
                    }
                }
                throw new YAMLException("No suitable constructor with " + snode.getValue().size() + " arguments found for " + node.getType());
            } else if (node.isTwoStepsConstruction()) {
                return Constructor.this.createArray(node.getType(), snode.getValue().size());
            } else {
                return Constructor.this.constructArray(snode);
            }
        }

        private final Class<? extends Object> wrapIfPrimitive(Class<?> clazz) {
            if (!clazz.isPrimitive()) {
                return clazz;
            }
            if (clazz == Integer.TYPE) {
                return Integer.class;
            }
            if (clazz == Float.TYPE) {
                return Float.class;
            }
            if (clazz == Double.TYPE) {
                return Double.class;
            }
            if (clazz == Boolean.TYPE) {
                return Boolean.class;
            }
            if (clazz == Long.TYPE) {
                return Long.class;
            }
            if (clazz == Character.TYPE) {
                return Character.class;
            }
            if (clazz == Short.TYPE) {
                return Short.class;
            }
            if (clazz == Byte.TYPE) {
                return Byte.class;
            }
            throw new YAMLException("Unexpected primitive " + clazz);
        }

        public void construct2ndStep(Node node, Object object) {
            SequenceNode snode = (SequenceNode) node;
            if (List.class.isAssignableFrom(node.getType())) {
                Constructor.this.constructSequenceStep2(snode, (List) object);
            } else if (node.getType().isArray()) {
                Constructor.this.constructArrayStep2(snode, object);
            } else {
                throw new YAMLException("Immutable objects cannot be recursive.");
            }
        }
    }

    /* access modifiers changed from: protected */
    public Class<?> getClassForNode(Node node) {
        Class<? extends Object> classForTag = (Class) this.typeTags.get(node.getTag());
        if (classForTag != null) {
            return classForTag;
        }
        String name = node.getTag().getClassName();
        try {
            Class<?> cl = getClassForName(name);
            this.typeTags.put(node.getTag(), cl);
            return cl;
        } catch (ClassNotFoundException e) {
            throw new YAMLException("Class not found: " + name);
        }
    }

    /* access modifiers changed from: protected */
    public Class<?> getClassForName(String name) throws ClassNotFoundException {
        try {
            return Class.forName(name, true, Thread.currentThread().getContextClassLoader());
        } catch (ClassNotFoundException e) {
            return Class.forName(name);
        }
    }
}
