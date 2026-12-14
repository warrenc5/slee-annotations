package mobi.mofokom.slee.visitor;

import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.util.ElementKindVisitor6;
import mobi.mofokom.slee.aspect.JoinpointSynthesizer;
import org.w3c.dom.Node;

/**
 * Records the visited element's name, enclosing type and type as attributes on
 * a DOM element node. For methods it also records the parameter list
 * ("type arg0,type arg1") and, when the superclass chain declares an
 * overriding method, the delegating super call expression.
 *
 * @author wozza
 */
public class ElementInfoVisitor extends ElementKindVisitor6<Node, Element> {

    private final org.w3c.dom.Element node;
    private final JoinpointSynthesizer joinpointSynthesizer;

    public ElementInfoVisitor(
      org.w3c.dom.Element node,
      JoinpointSynthesizer joinpointSynthesizer
    ) {
        this.node = node;
        this.joinpointSynthesizer = joinpointSynthesizer;
    }

    @Override
    public Node visitType(TypeElement e, Element p) {
        node.setAttribute("name", e.toString().trim());
        node.setAttribute("enclosing", e.getQualifiedName().toString());
        return null;
    }

    @Override
    public Node visitVariableAsField(VariableElement e, Element p) {
        node.setAttribute("name", e.getSimpleName().toString().trim());
        node.setAttribute("enclosing", e.getEnclosingElement().toString());
        node.setAttribute("type", e.asType().toString());
        return null;
    }

    @Override
    public Node visitExecutable(ExecutableElement e, Element p) {
        node.setAttribute("name", e.getSimpleName().toString().trim());
        node.setAttribute("enclosing", e.getEnclosingElement().toString());
        node.setAttribute("type", e.getReturnType().toString());
        node.setAttribute("params", joinpointSynthesizer.paramNames(e));
        Element owner = e.getEnclosingElement();
        if (owner instanceof TypeElement) {
          ExecutableElement superMethod = joinpointSynthesizer.findSuperMethod(
            (TypeElement) owner,
            e
          );
          if (superMethod != null) {
            node.setAttribute(
              "super-call",
              joinpointSynthesizer.superDelegateBody(e)
            );
          }
        }
        return null;
    }
}