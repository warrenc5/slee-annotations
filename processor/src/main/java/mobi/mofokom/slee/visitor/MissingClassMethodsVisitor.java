package mobi.mofokom.slee.visitor;

import java.util.List;
import java.util.function.Predicate;
import javax.lang.model.element.Element;
import javax.lang.model.util.ElementKindVisitor6;

import mobi.mofokom.slee.SleeAnnotationProcessor;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;

import static java.util.stream.Collectors.toList;

/**
 * Finds concrete methods declared on the visited class that have no matching
 * signature on the corresponding interface, appending a node for each missing
 * method. See {@link MissingInterfaceMethodsVisitor} for the interface side.
 *
 * @author wozza
 */
public class MissingClassMethodsVisitor extends ElementKindVisitor6<Void, TypeElement> {

    private final SleeAnnotationProcessor processor;
    private final Predicate<? super Element> selector;
    private final Predicate<? super Element> selector2;
    private final Element e2;
    private final org.w3c.dom.Element node;

    public MissingClassMethodsVisitor(
      SleeAnnotationProcessor processor,
      Predicate<? super Element> selector,
      Predicate<? super Element> selector2,
      Element e2,
      org.w3c.dom.Element node
    ) {
        this.processor = processor;
        this.selector = selector;
        this.selector2 = selector2;
        this.e2 = e2;
        this.node = node;
    }

    @Override
    public Void visitTypeAsClass(TypeElement e, TypeElement p) {
        final List<? extends Element> ex = processor
          .getProcessingEnv()
          .getElementUtils()
          .getAllMembers((TypeElement) e)
          .stream()
          .filter(selector)
          .collect(toList());

        p.accept(
          new MissingInterfaceMethodsVisitor(
            processor,
            selector2,
            ex,
            e2,
            node
          ),
          null
        );

        return null;
    }
}