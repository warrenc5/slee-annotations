package mobi.mofokom.slee;

import java.util.logging.Logger;

/**
 * Pure string case-conversion helpers extracted from
 * {@link SleeAnnotationProcessor}.
 *
 * @author wozza
 */
public final class CaseUtility {

    static final Logger log = Logger.getLogger(CaseUtility.class.getName());

    private CaseUtility() {
    }

    public static String formatUsageParameter(String v) {
        return deBeanifyCamelCase(v, "increment", "sample");
    }

    public static String deBeanifyCamelCase(String v, String... prefix) {
        log.fine(v);
        for (String p : prefix) {
            if (v.startsWith(p)) {
                v = v.substring(p.length());
                break;
            }
        }
        return v.toLowerCase().charAt(0) + v.substring(1);
    }

    public static String deBeanifySentenceCase(String v, String... prefix) {
        log.fine(v);
        for (String p : prefix) {
            if (v.startsWith(p)) {
                v = v.substring(p.length());
                break;
            }
        }
        return v;
    }

    public static String beanifySentenceCase(String v) {
        return v.substring(0, 1).toUpperCase() + v.substring(1);
    }

    public static String capitalizeFirst(String name) {
        StringBuilder bob = new StringBuilder(name);
        bob.setCharAt(0, Character.toUpperCase(bob.charAt(0)));
        return bob.toString();
    }

    public static String kebabCase(String snakeCase) {
        return snakeCase.toLowerCase().replaceAll("_", "-");
    }

    public static String formatEventHandler(String methodName) {
        return methodName.replaceFirst("^on", "");
    }
}