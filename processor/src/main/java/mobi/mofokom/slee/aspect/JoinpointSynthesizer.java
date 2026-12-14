package mobi.mofokom.slee.aspect;

import static javax.lang.model.element.ElementKind.METHOD;
import static javax.lang.model.type.TypeKind.NONE;

import java.text.MessageFormat;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.PrimitiveType;
import javax.lang.model.type.TypeMirror;
import org.w3c.dom.NodeList;

import mobi.mofokom.slee.SleeAnnotationProcessor;
import mobi.mofokom.slee.visitor.MissingClassMethodsVisitor;

/**
 * Synthesises the Aspect joinpoint descriptions for annotated SLEE types -
 * extracted from {@link SleeAnnotationProcessor}: the "classtypes" and
 * "methods" DOM nodes describing missing interfaces/methods an annotated
 * element must implement, plus the method signature formatting used when
 * generating joinpoints.
 *
 * @author wozza
 */
public class JoinpointSynthesizer {

    private final SleeAnnotationProcessor processor;

    public JoinpointSynthesizer(SleeAnnotationProcessor processor) {
        this.processor = processor;
    }

    @SuppressWarnings("All")
    public void addMissingInterfaces(
      final org.w3c.dom.Element n1,
      final Element e2,
      TypeElement... a
    ) throws ClassNotFoundException, NoSuchMethodException {
        org.w3c.dom.Element node = processor.getDoc().createElement("classtypes");
        NodeList nl = null;
        if ((nl = n1.getElementsByTagName("classtypes")).getLength() > 0) {
            node = (org.w3c.dom.Element) nl.item(0);
        } else {
            node = processor.getDoc().createElement("classtypes");
            node.setAttribute("enclosing", e2.toString());
            node.setAttribute("simple-name", e2.getSimpleName().toString());
            n1.appendChild(node);
        }

        if (a != null) {
            for (TypeElement aa : a) {
                if (aa != null) {
                    node.appendChild(
                      processor.annotationSupport.createNode(e2, aa)
                    );
                }
            }
        }
    }

    @SuppressWarnings("All")
    public void testForMissingMethods(
      final org.w3c.dom.Element n1,
      final Element e2,
      AnnotationMirror a,
      TypeElement base
    ) throws ClassNotFoundException, NoSuchMethodException {
        final org.w3c.dom.Element node = processor.getDoc().createElement("methods");
        node.setAttribute("enclosing", e2.toString());

        Predicate<? super Element> selector = ie -> {
            return (ie.getKind().equals(METHOD)
              && !ie.getModifiers().contains(Modifier.NATIVE)
              && !ie.getModifiers().contains(Modifier.ABSTRACT)
              && !Object.class.getName().equals(
                ie.getEnclosingElement().toString()
              ));
        };

        Predicate<? super Element> selector2 = ie -> {
            return (ie.getKind().equals(METHOD)
              && !ie.getModifiers().contains(Modifier.NATIVE)
              && !Object.class.getName().equals(
                ie.getEnclosingElement().toString()
              ));
        };

        e2.accept(
          new MissingClassMethodsVisitor(
            processor,
            selector,
            selector2,
            e2,
            node
          ),
          base
        );

        addModifiers(e2, n1);
        n1.appendChild(node);
    }

    public boolean hasImplements(TypeElement e2, String name)
      throws ClassNotFoundException, NoSuchMethodException {
        SleeAnnotationProcessor.log.fine(
          "hasImplements "
          + e2.toString()
          + " "
          + name
          + " "
          + e2.getInterfaces()
        );
        for (TypeMirror i : e2.getInterfaces()) {
            if (i.toString().equals(name)) {
                return true;
            }
        }

        if (!e2.getSuperclass().getKind().equals(NONE)) {
            TypeElement e3 = (TypeElement) ((DeclaredType) e2.getSuperclass()).asElement();
            return hasImplements(e3, name);
        }

        return false;
    }

    public String formatMethodImpl(TypeElement e, ExecutableElement m) {
        StringBuffer buffy = new StringBuffer();

        int i = 0;

        MessageFormat f = new MessageFormat(
          "public {0} {1}.{2}{3} {4} '{' {5} '}'"
        );

        String mm = m.getSimpleName().toString();
        String mb = "";
        String mt = "";

        String mp = m
          .getParameters()
          .stream()
          .map(p -> {
              return toName(p.asType()) + " " + p.getSimpleName();
          })
          .collect(Collectors.joining(",", "(", ")"));

        if (!m.getReturnType().toString().equals("void")) {
            mb = "return null;";
        }

        if (m.getThrownTypes().size() > 0) {
            mt
              = "throws "
              + m
                .getThrownTypes()
                .stream()
                .map(this::toName)
                .collect(Collectors.joining(","))
                .toString();
        }

        return f
          .format(
            new Object[]{
                m.getReturnType().toString(),
                e.toString(),
                mm,
                mp,
                mt,
                mb,},
            buffy,
            null
          )
          .toString();
    }

    public String toName(TypeMirror t) {
        switch (t.getKind()) {
            case DECLARED:
                return ((TypeElement) ((DeclaredType) t).asElement()).getQualifiedName().toString();
            default:
                return ((PrimitiveType) t).toString();
        }
    }

    private void addModifiers(Element e2, org.w3c.dom.Element node) {
        String s = e2
          .getModifiers()
          .stream()
          .filter(m -> !m.equals(Modifier.ABSTRACT))
          .map(m -> m.toString())
          .collect(Collectors.joining(" "))
          .toString();

        ((org.w3c.dom.Element) node).setAttribute("modifiers", s);
        Boolean isAbstract = e2.getModifiers().contains(Modifier.ABSTRACT);
        if (isAbstract) {
            ((org.w3c.dom.Element) node).setAttribute(
              "abstract",
              isAbstract.toString()
            );
        }
    }

    private void addMethods(Element e2, TypeElement base) {
    }
}
