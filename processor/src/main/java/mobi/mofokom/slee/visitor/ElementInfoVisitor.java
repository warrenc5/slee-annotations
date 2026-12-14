package mobi.mofokom.slee.visitor;

import javax.lang.model.element.Element;
import javax.lang.model.util.ElementKindVisitor6;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import org.w3c.dom.Node;

/**
 * Records the visited element's name, enclosing type and type as attributes on
 * a DOM element node.
 *
 * @author wozza
 */
public class ElementInfoVisitor extends ElementKindVisitor6<Node, Element> {

    private final org.w3c.dom.Element node;

    public ElementInfoVisitor(org.w3c.dom.Element node) {
        this.node = node;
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
        return null;
    }
}