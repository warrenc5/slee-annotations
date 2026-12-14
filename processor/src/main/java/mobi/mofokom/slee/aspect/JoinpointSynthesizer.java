package mobi.mofokom.slee.aspect;

import static javax.lang.model.element.ElementKind.METHOD;
import static javax.lang.model.type.TypeKind.NONE;

import java.text.MessageFormat;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.PrimitiveType;
import javax.lang.model.type.TypeKind;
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
          "public {0} {1}.{2}{3} {4} '{' {5} '}"
        );

        String mm = m.getSimpleName().toString();
        String mb = "";
        String mt = "";

        String mp = "(" + paramNames(m) + ")";

        ExecutableElement superMethod = findSuperMethod(e, m);
        if (superMethod != null) {
            mb = superDelegateBody(m);
        } else if (!m.getReturnType().toString().equals("void")) {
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

    /**
     * Finds the method declared in the superclass chain of
     * {@code owner} that {@code m} would override - same simple
     * name and parameter types, public or protected. Returns null
     * when the superclass hierarchy declares no such method.
     */
    public ExecutableElement findSuperMethod(
      TypeElement owner,
      ExecutableElement m
    ) {
        if (owner == null) {
            return null;
        }
        TypeMirror sc = owner.getSuperclass();
        while (sc != null && sc.getKind() != TypeKind.NONE) {
            TypeElement st = (TypeElement) ((DeclaredType) sc).asElement();
            for (Element en : st.getEnclosedElements()) {
                if (en.getKind() != METHOD) {
                    continue;
                }
                ExecutableElement sm = (ExecutableElement) en;
                if (sameSignature(sm, m) && isInheritedVisible(sm)) {
                    return sm;
                }
            }
            sc = st.getSuperclass();
        }
        return null;
    }

    private boolean sameSignature(ExecutableElement a, ExecutableElement b) {
        if (!a.getSimpleName().equals(b.getSimpleName())) {
            return false;
        }
        List<? extends VariableElement> pa = a.getParameters();
        List<? extends VariableElement> pb = b.getParameters();
        if (pa.size() != pb.size()) {
            return false;
        }
        for (int i = 0; i < pa.size(); i++) {
            if (!toName(pa.get(i).asType()).equals(
              toName(pb.get(i).asType())
            )) {
                return false;
            }
        }
        return true;
    }

    private boolean isInheritedVisible(ExecutableElement m) {
        return m.getModifiers().contains(Modifier.PUBLIC)
          || m.getModifiers().contains(Modifier.PROTECTED);
    }

    /**
     * "type arg0,type arg1" - the parameter list used both in the
     * generated signature and (via the names) in super delegation
     * calls. Unnamed parameters get positional argN names.
     */
    public String paramNames(ExecutableElement m) {
        List<? extends VariableElement> ps = m.getParameters();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ps.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            String n = ps.get(i).getSimpleName().toString();
            if (n.isEmpty()) {
                n = "arg" + i;
            }
            sb.append(toName(ps.get(i).asType())).append(' ').append(n);
        }
        return sb.toString();
    }

    /**
     * The delegating body for a generated method implementation:
     * "super.name(arg0,arg1);" or "return super.name(...);"
     */
    public String superDelegateBody(ExecutableElement m) {
        List<? extends VariableElement> ps = m.getParameters();
        StringBuilder args = new StringBuilder();
        for (int i = 0; i < ps.size(); i++) {
            if (i > 0) {
                args.append(',');
            }
            String n = ps.get(i).getSimpleName().toString();
            args.append(n.isEmpty() ? "arg" + i : n);
        }
        String call = "super." + m.getSimpleName() + "(" + args + ");";
        if (m.getReturnType().toString().equals("void")) {
            return call;
        }
        return "return " + call;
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
