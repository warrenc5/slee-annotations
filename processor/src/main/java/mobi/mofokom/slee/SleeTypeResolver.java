package mobi.mofokom.slee;

import static java.util.stream.Collectors.joining;
import static mobi.mofokom.slee.AnnotationSupport.*;
import static mobi.mofokom.slee.CaseUtility.*;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import javax.slee.SbbLocalObject;
import mobi.mofokom.javax.slee.annotation.Collator;
import mobi.mofokom.javax.slee.annotation.ProfileCMPField;
import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import java.util.Optional;
import org.w3c.dom.Node;

/**
 * Resolves the SLEE base type an annotated element must implement -
 * {@link javax.slee.Sbb}, {@link javax.slee.profile.Profile} or
 * {@link javax.slee.resource.ResourceAdaptor} - extracted from
 * {@link SleeAnnotationProcessor#createNode(Element, AnnotationMirror)}.
 * When a base type is resolved the missing interfaces and methods are
 * recorded on the generated DOM node.
 *
 * <p>
 * {@link #resolveNode()} additionally owns the per-annotation
 * processing pipeline extracted from
 * {@link AnnotationSupport#createNode(Element, AnnotationMirror)}:
 * annotation value collection and the annotation specific "apply"
 * steps (EnvEntry, CMPField, ProfileSpec, StaticQuery, ...).
 *
 * @author wozza
 */
class SleeTypeResolver {

    private final SleeAnnotationProcessor processor;
    private final Element e2;
    private final AnnotationMirror a;
    private final org.w3c.dom.Element node;
    private TypeElement base;

    SleeTypeResolver(SleeAnnotationProcessor processor, Element e2, AnnotationMirror a, org.w3c.dom.Element node) {
        this.processor = processor;
        this.e2 = e2;
        this.a = a;
        this.node = node;
    }

    /**
     * Run the full per-annotation processing pipeline: collect the
     * annotation values into the DOM node, apply the annotation
     * specific processing steps, resolve the SLEE base type and
     * return the (possibly replaced) node.
     */
    org.w3c.dom.Element resolveNode() throws ClassNotFoundException, NoSuchMethodException {
        String query = collectAnnotationValues();

        //PROCESSED ELEMENTS
        processPackage();

        applyEnvEntry();
        applyActivityContextAttributeAlias();
        applyChildRelation();
        applyCmpField();
        applyProfileCmpField();
        applyUsageParameter();
        applyUsageParametersInterface();
        applyEventFiring();
        resolve();
        applyEventHandler();
        applyProfileSpec();

        return applyStaticQuery(query);
    }

    /**
     * Resolve the base type for the annotation, applying the missing
     * interfaces/methods checks when one was found.
     */
    TypeElement resolve() throws ClassNotFoundException, NoSuchMethodException {
        resolveSbb();
        resolveSbbRef();
        resolveProfileSpec();
        resolveResourceAdaptor();
        applyBase();
        return base;
    }

    private void resolveSbb() throws ClassNotFoundException, NoSuchMethodException {
        if (isIn(a.getAnnotationType().asElement().toString(), AnnotationSupport.ANN_SBB)) {
            base = processor.getProcessingEnv()
              .getElementUtils()
              .getTypeElement(javax.slee.Sbb.class.getName());
            for (Entry<
                ? extends ExecutableElement, ? extends AnnotationValue> entry : a.getElementValues().entrySet()) {
                if (entry
                  .getKey()
                  .getSimpleName()
                  .toString()
                  .equals("localInterface")) {
                    recordLocalInterfaces(entry);
                }
                if (entry.getKey().getSimpleName().toString().equals("sbbRefs")) {
                    logSbbRefs(entry);
                }
            }
        }
    }

    private void recordLocalInterfaces(Entry<
        ? extends ExecutableElement, ? extends AnnotationValue> entry) {
        String liCn = entry.getValue().getValue().toString();
        TypeElement li = processor.getProcessingEnv()
          .getElementUtils()
          .getTypeElement(liCn);
        String collect = li
          .getInterfaces()
          .stream()
          .map(t -> ((DeclaredType) t))
          .map(dt
            -> ((TypeElement) dt.asElement()).getQualifiedName().toString()
          )
          .filter(n
            -> !n.startsWith(SbbLocalObject.class.getName())
          )
          .collect(joining(","));
        if (!collect.isEmpty()) {
            node.setAttribute(
              "local-interfaces",
              collect
            );
        }
    }

    private void logSbbRefs(Entry<
        ? extends ExecutableElement, ? extends AnnotationValue> entry) {
        SleeAnnotationProcessor.log.info(
          entry.getValue().toString()
          + " "
          + entry.getValue().getValue().getClass()
        );
        //Thread.dumpStack();
    }

    private void resolveSbbRef() {
        if (isIn(a.getAnnotationType().asElement().toString(), AnnotationSupport.ANN_SBB_REF)) {
            //Thread.dumpStack();
        }
    }

    private void resolveProfileSpec() throws ClassNotFoundException, NoSuchMethodException {
        if (isIn(a.getAnnotationType().asElement().toString(), AnnotationSupport.ANN_PROFILE_SPEC)) {
            if (e2.getKind().isClass()) {
                base = processor.getProcessingEnv()
                  .getElementUtils()
                  .getTypeElement(javax.slee.profile.Profile.class.getName());
            } else {
                //TODO create descriptor but don't implement body in ajc if profile only has interface i.e. no profile abstract class section 3.3.4
            }
        }
    }

    private void resolveResourceAdaptor() throws ClassNotFoundException, NoSuchMethodException {
        if (isIn(
          a.getAnnotationType().asElement().toString(),
          AnnotationSupport.ANN_RESOURCE_ADAPTOR
        )) {
            base = processor.getProcessingEnv()
              .getElementUtils()
              .getTypeElement(
                javax.slee.resource.ResourceAdaptor.class.getName()
              );
        }
    }

    private void applyBase() throws ClassNotFoundException, NoSuchMethodException {
        if (base != null) {
            processor.joinpointSynthesizer.addMissingInterfaces(node, e2, base);
            processor.joinpointSynthesizer.testForMissingMethods(node, e2, a, base);
            List<? extends TypeMirror> interfaces = ((TypeElement) e2).getInterfaces();
            SleeAnnotationProcessor.log.info("interfaces " + interfaces.toString());
        }
    }

    // Annotation value collection - moved from AnnotationSupport

    private String collectAnnotationValues()
      throws ClassNotFoundException, NoSuchMethodException {
        String name = a.getAnnotationType().asElement().asType().toString();
        String query = null;

        for (Entry<
            ? extends ExecutableElement, ? extends AnnotationValue> e : processor.getProcessingEnv()
          .getElementUtils()
          .getElementValuesWithDefaults(a)
          .entrySet()) {
            Node n = processor.annotationSupport.createNode(e.getKey());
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
            n.appendChild(processor.annotationSupport.createNode(key, (AnnotationMirror) o));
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
                    if (processor.annotationSupport.eventTypeLibraryRefs.contains(m.toString())); else {
                        processor.annotationSupport.eventTypeLibraryRefs.add(m.toString());
                        n.appendChild(
                          processor.annotationSupport.createNode(key, (AnnotationMirror) m)
                        );
                    }
                } else {
                    n.appendChild(
                      processor.annotationSupport.createNode(key, (AnnotationMirror) m)
                    );
                }
            } else if (m instanceof AnnotationValue) {
                Object av = ((AnnotationValue) m).getValue();

                if (av instanceof AnnotationMirror) {
                    n.appendChild(
                      processor.annotationSupport.createNode(key, (AnnotationMirror) av)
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

    // Annotation specific processing steps - moved from AnnotationSupport

    private void processPackage() {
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

    private void applyEnvEntry() {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_ENV_ENTRY)) {
            //TODO handle final or value
            if (!((VariableElement) e2).getModifiers().contains(Modifier.FINAL)) {
                SleeAnnotationProcessor.log.warning("env entry " + e2.getSimpleName() + " not final");
            }

            Object constantValue = ((VariableElement) e2).getConstantValue();

            if (constantValue != null) {
                node.setAttribute(
                  "processed-value",
                  constantValue.toString()
                );
            }
        }
        if (isIn(name, AnnotationSupport.ANN_RESOURCE)) {
            processor.getResourceName(node, a, e2);
        }
    }

    private void applyActivityContextAttributeAlias() {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_ACTIVITY_CONTEXT_ATTRIBUTE_ALIAS)) {
            node.setAttribute(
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
                    node.setAttribute(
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

    private void applyChildRelation() {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_CHILD_RELATION)) {
            if (e2.getKind().isField()) {
                node.setAttribute(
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

    private void applyCmpField() {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_CMP_FIELD)) {
            if (e2.getKind().isField()) {
                node.setAttribute(
                  "processed-value",
                  beanifySentenceCase(e2.getSimpleName().toString())
                );
            } else {
                String mname = e2.getSimpleName().toString();

                node.setAttribute(
                  "processed-value",
                  deBeanifyCamelCase(
                    e2.getSimpleName().toString(),
                    mname.substring(0, 3)
                  )
                );
            }
        }
    }

    private void applyProfileCmpField() {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_PROFILE_CMP_FIELD)) {
            node.setAttribute(
              "processed-value",
              deBeanifyCamelCase(e2.getSimpleName().toString(), "get", "set")
            );
        }
    }

    private void applyUsageParameter() {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_USAGE_PARAMETER)) {
            if (e2.getSimpleName().toString().startsWith("increment")
              || e2.getSimpleName().toString().startsWith("sample")) {
                node.setAttribute(
                  "processed-value",
                  formatUsageParameter(e2.getSimpleName().toString())
                );
            }
        }
    }

    private void applyUsageParametersInterface() {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_USAGE_PARAMETERS_INTERFACE) //TODO CALCULATE ALL UsageParameters on super interfaces not annotated with the above annotation.
          ) {
            //TODO add counter methods for usageparameter annotated methods.
            processor.annotationSupport.calculateUsageParameterSet(e2, a, node);
        }
    }

    private void applyEventFiring() {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_EVENT_FIRING)
          || name.matches("^javax\\.slee\\.annotation\\.event\\..*EventHandler$") //TODO CALCULATE ALL UsageParameters on super interfaces not annotated with the above annotation.
          ) {
            //addModifiers(e2, node);
            node.setAttribute(
              "processed-value",
              deBeanifySentenceCase(
                e2.getSimpleName().toString(),
                "on",
                "fire"
              )
            );
        }
    }

    private void applyEventHandler() {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isEventHandler(name)) {
            node.setAttribute(
              "processed-value",
              formatEventHandler(e2.getSimpleName().toString())
            );
        }
    }

    private void applyProfileSpec()
      throws ClassNotFoundException, NoSuchMethodException {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_PROFILE_SPEC)) {
            node.setAttribute(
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
                    //this.testForMissingMethods(node, e2, a, base);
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

    private org.w3c.dom.Element applyStaticQuery(String query) {
        String name = a.getAnnotationType().asElement().asType().toString();
        if (isIn(name, AnnotationSupport.ANN_STATIC_QUERY)) {
            List<? extends VariableElement> parameters = ((ExecutableElement) e2).getParameters();

            String queryName = e2.getSimpleName().toString();
            List<String> attributeNames = processor.annotationSupport.getAllAttributeNames(
              (TypeElement) e2.getEnclosingElement()
            );
            SleeAnnotationProcessor.log.fine(attributeNames.toString());
            //new ArrayList<String>();
            List<String> parameterNames = new ArrayList<String>();
            org.w3c.dom.Element node = this.node,
              oNode = node;
            node.appendChild(node = processor.doc.createElement("query"));
            node.setAttribute("name", deBeanifyCamelCase(queryName, "query"));

            for (VariableElement v : parameters) {
                org.w3c.dom.Element n = processor.doc.createElement("query-parameter");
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
}
