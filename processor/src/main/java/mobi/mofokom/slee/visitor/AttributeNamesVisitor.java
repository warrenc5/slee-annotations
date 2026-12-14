package mobi.mofokom.slee.visitor;

import mobi.mofokom.slee.CaseUtility;
import mobi.mofokom.slee.SleeAnnotationProcessor;

import javax.lang.model.element.Element;
import javax.lang.model.util.ElementKindVisitor6;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.VariableElement;

/**
 * Collects CMP attribute names from the visited element's getters (de-beanified
 * of the get/set prefixes) and fields.
 *
 * @author wozza
 */
public class AttributeNamesVisitor extends ElementKindVisitor6<Void, Element> {

    private final SleeAnnotationProcessor processor;
    private final java.util.List<String> attributes;

    public AttributeNamesVisitor(SleeAnnotationProcessor processor, java.util.List<String> attributes) {
        this.processor = processor;
        this.attributes = attributes;
    }

    @Override
    public Void visitExecutableAsMethod(ExecutableElement e, Element p) {
        attributes.add(
          CaseUtility.deBeanifySentenceCase(
            e.getSimpleName().toString(),
            "get",
            "set"
          )
        );
        return null;
    }

    @Override
    public Void visitVariableAsField(VariableElement e, Element p) {
        attributes.add(e.getSimpleName().toString());
        return null;
    }
}