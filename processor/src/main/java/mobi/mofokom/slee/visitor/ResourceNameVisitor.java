package mobi.mofokom.slee.visitor;

import java.lang.reflect.Modifier;
import javax.lang.model.element.Element;
import javax.lang.model.util.ElementKindVisitor6;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;

import static java.util.stream.Collectors.joining;

/**
 * Sets processed-value, type and modifiers attributes on the visited element's
 * DOM node, resolving JAIN SLEE JNDI names for javax.slee field types.
 *
 * @author wozza
 */
public class ResourceNameVisitor extends ElementKindVisitor6<org.w3c.dom.Node, org.w3c.dom.Element> {

    @Override
    public org.w3c.dom.Node visitType(TypeElement e, org.w3c.dom.Element p) {
        p.setAttribute(
          "processed-value",
          e.getModifiers().toString() + " " + e.toString().trim()
        );
        return null;
    }

    @Override
    public org.w3c.dom.Node visitVariableAsField(
      VariableElement e,
      org.w3c.dom.Element p
    ) {
        p.setAttribute("type", e.asType().toString());
        p.setAttribute(
          "processed-value",
          getSleeJndiName(e.asType().toString())
        );
        return null;
    }

    @Override
    public org.w3c.dom.Node visitExecutable(
      ExecutableElement e,
      org.w3c.dom.Element p
    ) {
        p.setAttribute("type", e.getReturnType().toString());
        p.setAttribute("processed-value", e.toString().trim());
        String s = e
          .getModifiers()
          .stream()
          .filter(m -> !m.equals(Modifier.ABSTRACT))
          .map(m -> m.toString())
          .collect(joining(" "))
          .toString();

        p.setAttribute("modifiers", s);
        return null;
    }

    private String getSleeJndiName(String cn) {
        if (cn.startsWith("javax.slee")) {
            try {
                return Class.forName(cn)
                  .getField("JNDI_NAME")
                  .get(Class.forName(cn))
                  .toString();
            } catch (IllegalArgumentException ex) {
            } catch (IllegalAccessException ex) {
            } catch (NoSuchFieldException ex) {
            } catch (SecurityException ex) {
            } catch (ClassNotFoundException ex) {
            }
        }
        return "{unknown}";
    }
}