package mobi.mofokom.slee.visitor;

import javax.lang.model.element.Element;
import javax.lang.model.util.ElementKindVisitor6;
import javax.lang.model.element.ExecutableElement;
import org.w3c.dom.Document;

/**
 * Records activity context interface methods - methods returning an
 * {@link javax.slee.ActivityContextInterface} - as nodes on the process root.
 *
 * @author wozza
 */
public class ActivityContextVisitor extends ElementKindVisitor6<Boolean, Object> {

    private final Document doc;
    private final org.w3c.dom.Element rootNode;
    private final Element e2;

    public ActivityContextVisitor(Document doc, org.w3c.dom.Element rootNode, Element e2) {
        this.doc = doc;
        this.rootNode = rootNode;
        this.e2 = e2;
    }

    @Override
    public Boolean visitExecutableAsMethod(ExecutableElement e, Object p) {
        if (e
          .getReturnType()
          .toString()
          .equals(
            javax.slee.ActivityContextInterface.class.getName()
          )) {
            org.w3c.dom.Element n;
            n = doc.createElement(
              "activitycontextinterface"
            );
            n.setAttribute(
              "activity",
              e
                .getParameters()
                .get(0)
                .asType()
                .toString()
            );
            n.setAttribute("enclosing", e2.toString());
            rootNode.appendChild(n);
        }
        return Boolean.TRUE;
    }
}