package mobi.mofokom.slee.visitor;

import java.util.List;
import java.util.function.Predicate;
import javax.lang.model.element.Element;
import javax.lang.model.util.ElementKindVisitor6;

import mobi.mofokom.slee.SleeAnnotationProcessor;


import mobi.mofokom.slee.visitor.MissingClassMethodsVisitor;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;

/**
 * For each concrete method on the visited interface, appends a node when no
 * method with a matching name and parameter types exists among the class's
 * members supplied by {@link MissingClassMethodsVisitor}.
 *
 * @author wozza
 */
public class MissingInterfaceMethodsVisitor extends ElementKindVisitor6<Void, Void> {

    private final SleeAnnotationProcessor processor;
    private final Predicate<? super Element> selector2;
    private final List<? extends Element> ex;
    private final Element e2;
    private final org.w3c.dom.Element node;

    public MissingInterfaceMethodsVisitor(
      SleeAnnotationProcessor processor,
      Predicate<? super Element> selector2,
      List<? extends Element> ex,
      Element e2,
      org.w3c.dom.Element node
    ) {
        this.processor = processor;
        this.selector2 = selector2;
        this.ex = ex;
        this.e2 = e2;
        this.node = node;
    }

    @Override
    public Void visitTypeAsInterface(TypeElement e, Void p) {
        List<? extends Element> elements = processor
          .getProcessingEnv()
          .getElementUtils()
          .getAllMembers((TypeElement) e);

        for (final Element ee : elements) {
            if (!selector2.test(ee)) {
                continue;
            }

            if (!ex
              .stream()
              .anyMatch(ee2 -> {
                  if (!ee
                    .getSimpleName()
                    .equals(
                      ee2.getSimpleName()
                    )) {
                      return false;
                  }

                  List<
                    ? extends VariableElement> ee2p = ((ExecutableElement) ee2).getParameters();
                  List<
                    ? extends VariableElement> eep = ((ExecutableElement) ee).getParameters();
                  if (ee2p.size() != eep.size()) {
                      return false;
                  }
                  for (int i = 0;
                    i < eep.size();
                    i++) {
                      if (!processor
                        .joinpointSynthesizer.toName(
                          eep.get(i).asType()
                        ).equals(
                          processor
                            .joinpointSynthesizer.toName(
                              ee2p
                                .get(i)
                                .asType()
                            )
                        )) {
                          return false;
                      }
                  }
                  return true;
              })) {
                node.appendChild(
                  processor.annotationSupport.createNode(
                    (TypeElement) e2,
                    (ExecutableElement) ee
                  )
                );
            }
        }

        return null;
    }
}
