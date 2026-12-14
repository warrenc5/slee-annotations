package mobi.mofokom.slee;

import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toSet;
import static mobi.mofokom.slee.CaseUtility.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import mobi.mofokom.javax.slee.annotation.Collator;
import mobi.mofokom.javax.slee.annotation.ProfileCMPField;
import mobi.mofokom.javax.slee.annotation.ProfileSpec;
import mobi.mofokom.slee.visitor.ActivityContextVisitor;
import mobi.mofokom.slee.visitor.AttributeNamesVisitor;
import mobi.mofokom.slee.visitor.ElementInfoVisitor;

import java.text.FieldPosition;
import java.text.MessageFormat;
import javax.lang.model.util.ElementFilter;
import org.w3c.dom.DocumentFragment;
import org.w3c.dom.Node;

/**
 * Builds the DOM node describing a single annotation mirror -
 * extracted from
 * {@link SleeAnnotationProcessor#createNode(Element, AnnotationMirror)}.
 * Creates the "annotation" node, collects annotation values and applies
 * annotation specific processing (EnvEntry, CMPField, ProfileSpec,
 * StaticQuery, ...).
 *
 * @author wozza
 */
public class AnnotationSupport {

    private final SleeAnnotationProcessor processor;
    private final List<String> eventTypeLibraryRefs = new ArrayList<String>();

    public AnnotationSupport(SleeAnnotationProcessor processor) {
        this.processor = processor;
    }

    public Node createNode(Element e2, AnnotationMirror a)
      throws ClassNotFoundException, NoSuchMethodException {
        org.w3c.dom.Element node = processor.doc.createElement("annotation");
        String name = a.getAnnotationType().asElement().asType().toString();
        node.setAttribute("name", name.trim());
        String query = collectAnnotationValues(node, a);

        //PROCESSED ELEMENTS
        processPackage(node, a, e2);

        applyEnvEntry(e2, a, node);
        applyActivityContextAttributeAlias(e2, a, node);
        applyChildRelation(e2, a, node);
        applyCmpField(e2, a, node);
        applyProfileCmpField(e2, a, node);
        applyUsageParameter(e2, a, node);
        applyUsageParametersInterface(e2, a, node);
        applyEventFiring(e2, a, node);
        new BaseTypeResolver(processor, e2, a, node).resolve();
        applyEventHandler(e2, a, node);
        applyProfileSpec(e2, a, node);

        return applyStaticQuery(query, e2, a, node);
    }

    public org.w3c.dom.Element createNode(Element e2, TypeElement type) {
        final org.w3c.dom.Element node = processor.doc.createElement("classtype");

        node.setAttribute("name", type.getQualifiedName().toString());
        node.setAttribute(
          "interface",
          ((Boolean) type.getKind().isInterface()).toString()
        );
        node.setAttribute("enclosing", e2.toString());
        node.setAttribute("simple-name", e2.getSimpleName().toString());
        return node;
    }

    Node createNode(Element e) {
        final org.w3c.dom.Element node = processor.doc.createElement("element");

        node.setAttribute("kind", e.getKind().toString());
        e.accept(new ElementInfoVisitor(node), e);
        return node;
    }

    private Node createNode(AnnotationValue v) {
        org.w3c.dom.Element node = processor.doc.createElement("annotation-value");
        String name = v.getValue().toString();
        node.setAttribute("value", name);
        return node;
    }

    private Node createNode(Element e2, java.lang.reflect.Method m) {
        final org.w3c.dom.Element node = processor.doc.createElement("method");

        node.setAttribute("name", m.getName().trim());
        node.setAttribute("enclosing", e2.toString());
        return node;
    }

    public Node createNode(TypeElement e, ExecutableElement ee) {
        org.w3c.dom.Element node = processor.doc.createElement("method");
        node.setAttribute("name", processor.joinpointSynthesizer.formatMethodImpl(e, ee));
        return node;
    }

    private String collectAnnotationValues(org.w3c.dom.Element node, AnnotationMirror a)
      throws ClassNotFoundException, NoSuchMethodException {
        String name = a.getAnnotationType().asElement().asType().toString();
        String query = null;

        for (Entry<
            ? extends ExecutableElement, ? extends AnnotationValue> e : processor.getProcessingEnv()
          .getElementUtils()
          .getElementValuesWithDefaults(a)
          .entrySet()) {
            Node n = createNode(e.getKey());
            node.appendChild(n);

            Object o = e.getValue().getValue();
            if (e.getKey().getSimpleName().toString().equals("query")) {
                query = o.toString();
            }

            appendValue(n, e.getKey(), o, name);
            appendDefaultValue(n, e.getKey());
        }
        return query;
    }

    private void appendValue(Node n, ExecutableElement key, Object o, String name)
      throws ClassNotFoundException, NoSuchMethodException {
        if (o instanceof AnnotationMirror) {
            //TODO: refactor this block to recursive method
            n.appendChild(createNode(key, (AnnotationMirror) o));
        } else if (o instanceof List) {
            appendListValues(n, key, (List) o, name);
        } else if (o instanceof Boolean) {
            ((org.w3c.dom.Element) n).setAttribute(
              "value",
              o.toString().substring(0, 1).toUpperCase()
              + o.toString().substring(1)
            );
        } else if (key
          .asType()
          .toString()
          .endsWith(
            Collator.Strength.class.getSimpleName().toString()
          )
          | key
            .asType()
            .toString()
            .endsWith(
              Collator.Decomposition.class.getSimpleName().toString()
            )) {
            ((org.w3c.dom.Element) n).setAttribute(
              "value",
              o.toString().charAt(0)
              + o.toString().toLowerCase().substring(1)
            );
            ((org.w3c.dom.Element) n).setAttribute(
              "type",
              key.asType().toString()
            );
        } else if (key
          .asType()
          .toString()
          .endsWith(
            ProfileCMPField.QueryOperator.class.getSimpleName()
          )) {
            ((org.w3c.dom.Element) n).setAttribute(
              "processed-value",
              kebabCase(o.toString())
            );
            ((org.w3c.dom.Element) n).setAttribute("value", o.toString());
        } else {
            ((org.w3c.dom.Element) n).setAttribute("value", o.toString());
        }
    }

    private void appendListValues(Node n, ExecutableElement key, List values, String name)
      throws ClassNotFoundException, NoSuchMethodException {
        for (Object m : values) {
            if (m instanceof AnnotationMirror) {
                if (isIn(name, AnnotationSupport.ANN_SBB_REF)) {
                    //Thread.dumpStack();
                }
                if (isIn(name, AnnotationSupport.ANN_EVENT_TYPE)) {
                    SleeAnnotationProcessor.log.fine(m.toString());
                    if (eventTypeLibraryRefs.contains(m.toString())); else {
                        eventTypeLibraryRefs.add(m.toString());
                        n.appendChild(
                          createNode(key, (AnnotationMirror) m)
                        );
                    }
                } else {
                    n.appendChild(
                      createNode(key, (AnnotationMirror) m)
                    );
                }
            } else if (m instanceof AnnotationValue) {
                Object av = ((AnnotationValue) m).getValue();

                if (av instanceof AnnotationMirror) {
                    n.appendChild(
                      createNode(key, (AnnotationMirror) av)
                    );
                } else {
                    org.w3c.dom.Element n2 = processor.doc.createElement("value");
                    n2.setAttribute("name", av.toString());
                    n.appendChild(n2);
                }
            }
        }
    }

    private void appendDefaultValue(Node n, ExecutableElement key) {
        if (key.getDefaultValue() != null) {
            ((org.w3c.dom.Element) n).setAttribute(
              "default",
              key.getDefaultValue().toString()
            );
        }
    }

    private void processPackage(
      org.w3c.dom.Element node,
      AnnotationMirror a,
      Element e2
    ) {
        String annType = a.getAnnotationType().asElement().toString();
        if (isIn(annType, AnnotationSupport.ANN_SBB)
          || isIn(annType, AnnotationSupport.ANN_PROFILE_SPEC)
          || isIn(annType, AnnotationSupport.ANN_RESOURCE_ADAPTOR)) {
            TypeElement clazz = processor.getProcessingEnv()
              .getElementUtils()
              .getTypeElement(e2.toString());
            //if (!((PackageElement) clazz.getEnclosingElement()).getQualifiedName().toString().isEmpty()) {
            node.setAttribute(
              "package",
              ((PackageElement) clazz.getEnclosingElement()).getQualifiedName().toString()
            );
            //}
            node.setAttribute("simple-name", clazz.getSimpleName().toString());
        }
    }

    private void applyEnvEntry(Element e2, AnnotationMirror a, org.w3c.dom.Element node) {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_ENV_ENTRY)) {
            //TODO handle final or value
            if (!((VariableElement) e2).getModifiers().contains(Modifier.FINAL)) {
                SleeAnnotationProcessor.log.warning("env entry " + e2.getSimpleName() + " not final");
            }

            Object constantValue = ((VariableElement) e2).getConstantValue();

            if (constantValue != null) {
                ((org.w3c.dom.Element) node).setAttribute(
                  "processed-value",
                  constantValue.toString()
                );
            }
        }
        if (isIn(name, AnnotationSupport.ANN_RESOURCE)) {
            processor.getResourceName(node, a, e2);
        }
    }

    private void applyActivityContextAttributeAlias(Element e2, AnnotationMirror a, org.w3c.dom.Element node) {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_ACTIVITY_CONTEXT_ATTRIBUTE_ALIAS)) {
            ((org.w3c.dom.Element) node).setAttribute(
              "processed-value",
              deBeanifyCamelCase(e2.getSimpleName().toString(), "get")
            );
            //attribute name
            for (Entry<
                ? extends ExecutableElement, ? extends AnnotationValue> entry : a.getElementValues().entrySet()) {
                if (entry
                  .getKey()
                  .getSimpleName()
                  .toString()
                  .equals("attributeName")) {
                    ((org.w3c.dom.Element) node).setAttribute(
                      "attribute-name",
                      deBeanifyCamelCase(
                        entry.getValue().getValue().toString(),
                        "get"
                      )
                    );
                }
            }
        }
    }

    private void applyChildRelation(Element e2, AnnotationMirror a, org.w3c.dom.Element node) {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_CHILD_RELATION)) {
            if (e2.getKind().isField()) {
                ((org.w3c.dom.Element) node).setAttribute(
                  "processed-value",
                  beanifySentenceCase(
                    e2
                      .getSimpleName()
                      .toString()
                      .replaceAll("ChildRelation$", "")
                  )
                );
            }
        }
    }

    private void applyCmpField(Element e2, AnnotationMirror a, org.w3c.dom.Element node) {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_CMP_FIELD)) {
            if (e2.getKind().isField()) {
                ((org.w3c.dom.Element) node).setAttribute(
                  "processed-value",
                  beanifySentenceCase(e2.getSimpleName().toString())
                );
            } else {
                String mname = e2.getSimpleName().toString();

                ((org.w3c.dom.Element) node).setAttribute(
                  "processed-value",
                  deBeanifyCamelCase(
                    e2.getSimpleName().toString(),
                    mname.substring(0, 3)
                  )
                );
            }
        }
    }

    private void applyProfileCmpField(Element e2, AnnotationMirror a, org.w3c.dom.Element node) {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_PROFILE_CMP_FIELD)) {
            ((org.w3c.dom.Element) node).setAttribute(
              "processed-value",
              deBeanifyCamelCase(e2.getSimpleName().toString(), "get", "set")
            );
        }
    }

    private void applyUsageParameter(Element e2, AnnotationMirror a, org.w3c.dom.Element node) {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_USAGE_PARAMETER)) {
            if (e2.getSimpleName().toString().startsWith("increment")
              || e2.getSimpleName().toString().startsWith("sample")) {
                ((org.w3c.dom.Element) node).setAttribute(
                  "processed-value",
                  formatUsageParameter(e2.getSimpleName().toString())
                );
            }
        }
    }

    private void applyUsageParametersInterface(Element e2, AnnotationMirror a, org.w3c.dom.Element node) {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_USAGE_PARAMETERS_INTERFACE) //TODO CALCULATE ALL UsageParameters on super interfaces not annotated with the above annotation.
          ) {
            //TODO add counter methods for usageparameter annotated methods.
            calculateUsageParameterSet(e2, a, (org.w3c.dom.Element) node);
        }
    }

    private void applyEventFiring(Element e2, AnnotationMirror a, org.w3c.dom.Element node) {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_EVENT_FIRING)
          || name.matches("^javax\\.slee\\.annotation\\.event\\..*EventHandler$") //TODO CALCULATE ALL UsageParameters on super interfaces not annotated with the above annotation.
          ) {
            //addModifiers(e2, node);
            ((org.w3c.dom.Element) node).setAttribute(
              "processed-value",
              deBeanifySentenceCase(
                e2.getSimpleName().toString(),
                "on",
                "fire"
              )
            );
        }
    }

    private void applyEventHandler(Element e2, AnnotationMirror a, org.w3c.dom.Element node) {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isEventHandler(name)) {
            ((org.w3c.dom.Element) node).setAttribute(
              "processed-value",
              formatEventHandler(e2.getSimpleName().toString())
            );
        }
    }

    private void applyProfileSpec(Element e2, AnnotationMirror a, org.w3c.dom.Element node)
      throws ClassNotFoundException, NoSuchMethodException {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_PROFILE_SPEC)) {
            ((org.w3c.dom.Element) node).setAttribute(
              "processed-value",
              formatUsageParameter(e2.getSimpleName().toString())
            );

            Optional<String> cmpInterface = processor.getElementValue(
              a,
              "cmpInterface"
            );
            if (cmpInterface.isPresent()) {
                if (!processor.joinpointSynthesizer.hasImplements(
                  (TypeElement) e2,
                  processor.getTypeElement(cmpInterface.get())
                    .getQualifiedName()
                    .toString()
                )) {
                    processor.joinpointSynthesizer.addMissingInterfaces(
                      node,
                      e2,
                      processor.getTypeElement(cmpInterface.get())
                    );
                    //this.testForMissingMethods((org.w3c.dom.Element) node, e2, a, base);
                }
            }

            cmpInterface = processor.getElementValue(a, "managementInterface");
            if (cmpInterface.isPresent()) {
                if (!processor.joinpointSynthesizer.hasImplements(
                  (TypeElement) e2,
                  processor.getTypeElement(cmpInterface.get())
                    .getQualifiedName()
                    .toString()
                )) {
                    processor.joinpointSynthesizer.addMissingInterfaces(
                      node,
                      e2,
                      processor.getTypeElement(cmpInterface.get())
                    );
                }
            }
        }
    }

    private org.w3c.dom.Element applyStaticQuery(String query, Element e2, AnnotationMirror a, org.w3c.dom.Element node) {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_STATIC_QUERY)) {
            List<? extends VariableElement> parameters = ((ExecutableElement) e2).getParameters();

            String queryName = e2.getSimpleName().toString();
            List<String> attributeNames = getAllAttributeNames(
              (TypeElement) e2.getEnclosingElement()
            );
            SleeAnnotationProcessor.log.fine(attributeNames.toString());
            //new ArrayList<String>();
            List<String> parameterNames = new ArrayList<String>();
            org.w3c.dom.Element n = null,
              oNode = node;
            node.appendChild(node = processor.doc.createElement("query"));
            node.setAttribute("name", deBeanifyCamelCase(queryName, "query"));

            for (VariableElement v : parameters) {
                n = processor.doc.createElement("query-parameter");
                n.setAttribute("type", v.asType().toString());
                n.setAttribute("name", v.getSimpleName().toString());
                node.appendChild(n);
                parameterNames.add(v.getSimpleName().toString());
            }
            try {
                node.appendChild(
                  processor.parse(query, attributeNames, 0, parameterNames)
                );
            } catch (Exception x) {
                SleeAnnotationProcessor.log.warning(x.getMessage() + " " + query);
                node = oNode;
            }
        }

        return node;
    }
    // Annotation name constants - prefixes for different package origins
    void processAnnotationMirror(
      Element e2,
      AnnotationMirror a,
      org.w3c.dom.Node elementNode
    ) throws ClassNotFoundException, NoSuchMethodException {
        elementNode.appendChild(createNode(e2, a));
        //testForMissingMethods((org.w3c.dom.Element) elementNode, e2, a,base);
        if (isIn(
          a.getAnnotationType().toString(),
          ANN_RESOURCE_ADAPTOR_TYPE
        )) {
            doResourceAdaptorACI(e2, a);
        }
    }

    private void doResourceAdaptorACI(final Element e2, AnnotationMirror a) {
        for (Entry<
            ? extends ExecutableElement, ? extends AnnotationValue> e : processor.getProcessingEnv().getElementUtils()
          .getElementValuesWithDefaults(a)
          .entrySet()) {
            if (e.getKey().getSimpleName().toString().equals("aciFactory")) {
                Object o = e.getValue().getValue();
                TypeElement aci = processor.getProcessingEnv()
                  .getElementUtils()
                  .getTypeElement(o.toString());

                for (Element m : processor.getProcessingEnv()
                  .getElementUtils()
                  .getAllMembers(aci)) {
                    m.accept(
                      new ActivityContextVisitor(processor.getDoc(), processor.getRootNode(), e2),
                      o
                    );
                }
            }
        }
    }

    public static final String ANN_MOFOKOM
      = "mobi.mofokom.javax.slee.annotation.";
    public static final String ANN_MOBICENTS
      = "org.mobicents.slee.annotations.";
    public static final String ANN_JAKARTA = "jakarta.annotation.";
    public static final String ANN_JAVAX = "javax.annotation.";

    // Annotation name constants from @SupportedAnnotationTypes
    public static final String ANN_RESOURCE = "Resource";
    public static final String ANN_ACTIVITY_CONTEXT_ATTRIBUTE_ALIAS
      = "ActivityContextAttributeAlias";
    public static final String ANN_CMP_FIELD = "CMPField";
    public static final String ANN_CHILD_RELATION = "ChildRelation";
    public static final String ANN_CLEAR_ALARM = "ClearAlarm";
    public static final String ANN_CONFIG_PROPERTY = "ConfigProperty";
    public static final String ANN_COLLATOR = "Collator";
    public static final String ANN_ENV_ENTRY = "EnvEntry";
    public static final String ANN_EJB_REF = "EJBRef";
    public static final String ANN_LIBRARY_REF = "LibraryRef";
    public static final String ANN_PROFILE_CMP = "ProfileCMP";
    public static final String ANN_PROFILE_CMP_FIELD = "ProfileCMPField";
    public static final String ANN_PROFILE_SPEC = "ProfileSpec";
    public static final String ANN_PROFILE_SPEC_REF = "ProfileSpecRef";
    public static final String ANN_RAISE_ALARM = "RaiseAlarm";
    public static final String ANN_REENTRANT = "Reentrant";
    public static final String ANN_RESOURCE_ADAPTOR = "ResourceAdaptor";
    public static final String ANN_RESOURCE_ADAPTOR_TYPE_REF
      = "ResourceAdaptorTypeRef";
    public static final String ANN_RESOURCE_ADAPTOR_TYPE
      = "ResourceAdaptorType";
    public static final String ANN_RESOURCE_ADAPTOR_TYPE_BINDING
      = "ResourceAdaptorTypeBinding";
    public static final String ANN_ROLLBACK = "Rollback";
    public static final String ANN_SBB = "Sbb";
    public static final String ANN_SBB_ACTIVITY_CONTEXT_FACTORY
      = "SbbActivityContextFactory";
    public static final String ANN_SBB_REF = "SbbRef";
    public static final String ANN_SERVICE = "Service";
    public static final String ANN_SERVICE_CONFIG_PROPERTIES
      = "ServiceConfigProperties";
    public static final String ANN_STATIC_QUERY = "StaticQuery";
    public static final String ANN_USAGE_PARAMETER = "UsageParameter";
    public static final String ANN_USAGE_PARAMETERS_INTERFACE
      = "UsageParametersInterface";
    public static final String ANN_ACTIVITY_END_EVENT_HANDLER
      = "ActivityEndEventHandler";
    public static final String ANN_EVENT_FIRING = "EventFiring";
    public static final String ANN_EVENT_HANDLER = "EventHandler";
    public static final String ANN_EVENT_TYPE = "EventType";
    public static final String ANN_EVENT_TYPE_REF = "EventTypeRef";
    public static final String ANN_INITIAL_EVENT_SELECT = "InitialEventSelect";
    public static final String ANN_INITIAL_EVENT_SELECTOR_METHOD
      = "InitialEventSelectorMethod";
    public static final String ANN_PROFILE_ADDED_EVENT_HANDLER
      = "ProfileAddedEventHandler";
    public static final String ANN_PROFILE_REMOVED_EVENT_HANDLER
      = "ProfileRemovedEventHandler";
    public static final String ANN_PROFILE_UPDATED_EVENT_HANDLER
      = "ProfileUpdatedEventHandler";
    public static final String ANN_SERVICE_STARTED_EVENT_HANDLER
      = "ServiceStartedEventHandler";
    public static final String ANN_TIMER_EVENT_HANDLER = "TimerEventHandler";

    /**
     * Check if an annotation name matches any of the expected simple
     * names across the supported package prefixes.
     *
     * @param name The fully qualified annotation name to check
     * @param expectedNames The simple annotation names to match against
     * @return true if name matches any expected name with supported prefixes
     */
    public static boolean isIn(String name, String... expectedNames) {
        for (String expectedName : expectedNames) {
            // Check if it's a fully qualified name matching any prefix
            if (name.equals(ANN_MOFOKOM + expectedName)
              || name.equals(ANN_MOBICENTS + expectedName)
              || name.equals(ANN_JAKARTA + expectedName)
              || name.equals(ANN_JAVAX + expectedName)) {
                return true;
            }
            // Also check for event package annotations
            if (name.equals(ANN_MOFOKOM + "event." + expectedName)
              || name.equals(ANN_MOBICENTS + expectedName)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isEventHandler(String name) {
        return isIn(
          name,
          ANN_EVENT_HANDLER,
          ANN_PROFILE_ADDED_EVENT_HANDLER,
          ANN_PROFILE_REMOVED_EVENT_HANDLER,
          ANN_PROFILE_UPDATED_EVENT_HANDLER,
          ANN_SERVICE_STARTED_EVENT_HANDLER,
          ANN_TIMER_EVENT_HANDLER
        );
    }

    Node calculateUsageParameterSet(
      Element e2,
      AnnotationMirror a,
      org.w3c.dom.Element node
    ) {
        DocumentFragment f = processor.doc.createDocumentFragment();
        List<ExecutableElement> ee = ElementFilter.methodsIn(
          processor.getProcessingEnv().getElementUtils().getAllMembers((TypeElement) e2)
        );
        org.w3c.dom.Element n = null;

        final org.w3c.dom.Element mnode = processor.doc.createElement("methods");
        mnode.setAttribute("enclosing", e2.toString());
        node.appendChild(mnode);
        MessageFormat mf = new MessageFormat("public {0} {1} ();");

        for (ExecutableElement m : ee) {
            if (m.getSimpleName().toString().startsWith("increment")
              || m.getSimpleName().toString().startsWith("sample")) {
                String ename = ((TypeElement) m.getEnclosingElement()).getQualifiedName().toString();

                if (!ename.equals(Object.class.getName())) {
                    f.appendChild(n = (org.w3c.dom.Element) createNode(m));
                    n.appendChild(n = processor.doc.createElement("annotation"));

                    ((org.w3c.dom.Element) n).setAttribute(
                      "name",
                      mobi.mofokom.javax.slee.annotation.UsageParameter.class.getName()
                    );
                    final String name = formatUsageParameter(
                      m.getSimpleName().toString()
                    );
                    ((org.w3c.dom.Element) n).setAttribute(
                      "processed-value",
                      name
                    );

                    if (!ee
                      .stream()
                      .filter(m2 -> !m.equals(m2))
                      .anyMatch(m2
                        -> m2
                          .getSimpleName()
                          .toString()
                          .equals("get" + capitalizeFirst(name))
                      )) {
                        ((org.w3c.dom.Element) n).setAttribute(
                          "missing-counter",
                          Boolean.TRUE.toString()
                        );

                        final org.w3c.dom.Element me = processor.doc.createElement(
                          "method"
                        );
                        String r = m
                          .getSimpleName()
                          .toString()
                          .startsWith("sample")
                          ? javax.slee.usage.SampleStatistics.class.getName()
                          : "long";

                        me.setAttribute(
                          "name",
                          mf
                            .format(
                              new Object[]{
                                  r,
                                  "get" + capitalizeFirst(name),},
                              new StringBuffer(),
                              new FieldPosition(0)
                            )
                            .toString()
                        );
                        me.setAttribute("enclosing", e2.toString());
                        mnode.appendChild(me);
                    }
                }
            } else {
            }
        }

        node.appendChild(f);
        return f;
    }

    List<String> getAllAttributeNames(final TypeElement e2) {
        final List<String> attributes = new ArrayList<String>();
        //find profile having this table interface
        Optional<TypeElement> cmp = processor.getRoundEnv()
          .getElementsAnnotatedWith(ProfileSpec.class)
          .stream()
          .filter(e
            -> e
              .getAnnotationMirrors()
              .stream()
              .anyMatch(a -> {
                  Optional<String> tableInterface = processor.getElementValue(
                    a,
                    "tableInterface"
                  );
                  if (!tableInterface.isPresent()) {
                      return false;
                  }
                  return e2
                    .getQualifiedName()
                    .toString()
                    .equals(tableInterface.get());
              })
          )
          .flatMap(
            e
            -> e
              .getAnnotationMirrors()
              .stream()
              .map(a -> processor.getElementValue(a, "cmpInterface"))
              .filter(o -> o.isPresent())
              .collect(toList())
              .stream()
          //FIXME use optional.stream
          )
          .map(n -> processor.getTypeElement(n.get()))
          .findAny();

        TypeElement e3 = cmp.get();
        TypeMirror m;
        Set<? extends Element> elements = processor.getRoundEnv()
          .getElementsAnnotatedWith(ProfileCMPField.class)
          .stream()
          .filter(
            t
            -> ((TypeElement) t.getEnclosingElement()).getQualifiedName()
              .toString()
              .equals(e3.getQualifiedName().toString())
            || e3
              .getInterfaces()
              .contains(
                ((TypeElement) t.getEnclosingElement()).asType()
              )
          )
          .collect(toSet());

        for (Element e : elements) {
            e.accept(new AttributeNamesVisitor(processor, attributes), e3);
        }
        return attributes;
    }
}
