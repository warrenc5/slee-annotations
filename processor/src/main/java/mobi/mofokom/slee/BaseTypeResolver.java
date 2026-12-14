package mobi.mofokom.slee;

import static mobi.mofokom.slee.AnnotationSupport.*;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import javax.slee.SbbLocalObject;
import java.util.List;
import java.util.Map.Entry;
import static java.util.stream.Collectors.joining;

/**
 * Resolves the SLEE base type an annotated element must implement -
 * {@link javax.slee.Sbb}, {@link javax.slee.profile.Profile} or
 * {@link javax.slee.resource.ResourceAdaptor} - extracted from
 * {@link SleeAnnotationProcessor#createNode(Element, AnnotationMirror)}.
 * When a base type is resolved the missing interfaces and methods are
 * recorded on the generated DOM node.
 *
 * @author wozza
 */
class BaseTypeResolver {

    private final SleeAnnotationProcessor processor;
    private final Element e2;
    private final AnnotationMirror a;
    private final org.w3c.dom.Element node;
    private TypeElement base;

    BaseTypeResolver(SleeAnnotationProcessor processor, Element e2, AnnotationMirror a, org.w3c.dom.Element node) {
        this.processor = processor;
        this.e2 = e2;
        this.a = a;
        this.node = node;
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
            ((org.w3c.dom.Element) node).setAttribute(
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
                //TODO don't implement if only has interface i.e. no profile abstract class section 3.3.4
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
            processor.joinpointSynthesizer.testForMissingMethods((org.w3c.dom.Element) node, e2, a, base);
            List<? extends TypeMirror> interfaces = ((TypeElement) e2).getInterfaces();
            SleeAnnotationProcessor.log.info("interfaces " + interfaces.toString());
        }
    }
}