package mobi.mofokom.slee.xml;

import mobi.mofokom.slee.SleeAnnotationProcessor;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringTokenizer;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;
import org.apache.xml.resolver.CatalogException;
import org.apache.xml.resolver.CatalogManager;
import org.apache.xml.resolver.tools.CatalogResolver;
import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.DocumentFragment;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

import mobi.mofokom.slee.SleeAnnotationProcessor;

/**
 * Common XML support - extracted from
 * {@link SleeAnnotationProcessor}: the DocumentBuilderFactory /
 * DocumentBuilder setup, the catalog resolver configuration and the
 * query language parser producing the compare/and/or query DOM.
 *
 * @author wozza
 */
public class XmlSupport {

    /**
     * DTD system ids (URLs) for the JAIN SLEE 1.1 deployment
     * descriptor types - the single place they are spelled, shared by
     * the catalog resolver configuration and the descriptor scanning
     * in DescriptorSupport.
     */
    public static final String SLEE_EVENT_JAR_URL = "http://java.sun.com/dtd/slee-event-jar_1_1.dtd";
    public static final String SLEE_PROFILE_SPEC_JAR_URL = "http://java.sun.com/dtd/slee-profile-spec-jar_1_1.dtd";
    public static final String SLEE_RESOURCE_ADAPTOR_TYPE_JAR_URL = "http://java.sun.com/dtd/slee-resource-adaptor-type-jar_1_1.dtd";
    public static final String SLEE_RESOURCE_ADAPTOR_JAR_URL = "http://java.sun.com/dtd/slee-resource-adaptor-jar_1_1.dtd";
    public static final String SLEE_SBB_JAR_URL = "http://java.sun.com/dtd/slee-sbb-jar_1_1.dtd";
    public static final String SLEE_SERVICE_URL = "http://java.sun.com/dtd/slee-service_1_1.dtd";
    public static final String SLEE_DEPLOYABLE_UNIT_URL = "http://java.sun.com/dtd/slee-deployable-unit_1_1.dtd";

    private final SleeAnnotationProcessor processor;
    Document doc;
    private DocumentBuilder db;
    private DocumentBuilderFactory dbf;
    private CatalogResolver cr;
    private XPathFactory factory;
    private XPath xpath;
    private Map<String, String> pubmap;
    private Map<String, String> sysmap;

    public XmlSupport(SleeAnnotationProcessor processor) {
        this.processor = processor;
    }

    public void init() {
        pubmap = new HashMap<String, String>();
        sysmap = new HashMap<String, String>();
        factory = XPathFactory.newInstance();
        xpath = factory.newXPath();
        dbf = DocumentBuilderFactory.newInstance();
    }

    public Document createDocument() throws ParserConfigurationException {
        doc = DocumentBuilderFactory.newInstance()
          .newDocumentBuilder()
          .newDocument();
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setValidating(true);
        db = dbf.newDocumentBuilder();
        db.setEntityResolver(cr);
        db.setErrorHandler(new SaxErrorHandler());
        return doc;
    }

    public void configureCatalogResolver()
      throws IOException, CatalogException {
        pubmap.put(
          "descriptor/event-jar.xslt",
          "-//Sun Microsystems, Inc.//DTD JAIN SLEE Event 1.1//EN"
        );
        sysmap.put(
          "descriptor/event-jar.xslt",
          SLEE_EVENT_JAR_URL
        );
        pubmap.put(
          "descriptor/profile-spec-jar.xslt",
          "-//Sun Microsystems, Inc.//DTD JAIN SLEE Profile Specification 1.1//EN"
        );
        sysmap.put(
          "descriptor/profile-spec-jar.xslt",
          SLEE_PROFILE_SPEC_JAR_URL
        );
        pubmap.put(
          "descriptor/resource-adaptor-type-jar.xslt",
          "-//Sun Microsystems, Inc.//DTD JAIN SLEE Resource Adaptor Type 1.1//EN"
        );
        sysmap.put(
          "descriptor/resource-adaptor-type-jar.xslt",
          SLEE_RESOURCE_ADAPTOR_TYPE_JAR_URL
        );
        pubmap.put(
          "descriptor/resource-adaptor-jar.xslt",
          "-//Sun Microsystems, Inc.//DTD JAIN SLEE Resource Adaptor 1.1//EN"
        );
        sysmap.put(
          "descriptor/resource-adaptor-jar.xslt",
          SLEE_RESOURCE_ADAPTOR_JAR_URL
        );
        pubmap.put(
          "descriptor/sbb-jar.xslt",
          "-//Sun Microsystems, Inc.//DTD JAIN SLEE SBB 1.1//EN"
        );
        sysmap.put(
          "descriptor/sbb-jar.xslt",
          SLEE_SBB_JAR_URL
        );
        pubmap.put(
          "descriptor/service.xslt",
          "-//Sun Microsystems, Inc.//DTD JAIN SLEE Service 1.1//EN"
        );
        sysmap.put(
          "descriptor/service.xslt",
          SLEE_SERVICE_URL
        );

        CatalogManager m = new CatalogManager();
        m.setIgnoreMissingProperties(true);
        m.setPreferPublic(true);
        m.setVerbosity(0);

        cr = new ResourceCatalogResolver(m);

        cr.validating = true;

        cr
          .getCatalog()
          .parseCatalog(
            "application/xml",
            processor
              .getClass()
              .getClassLoader()
              .getResourceAsStream("slee-catalog.xml")
          );
    }

    public org.w3c.dom.Node parse(
      String query,
      List<String> attributes,
      int iiii,
      List<String> parameters
    ) throws Exception {
        if (doc == null) {
            createDocument();
        }
        DocumentFragment e = doc.createDocumentFragment();
        org.w3c.dom.Node cn = e;
        Element tn = doc.createElement("tmp");

        StringTokenizer st = new StringTokenizer(query, " #()", true);
        List<String> ops = Arrays.asList(
          new String[]{
              "equals",
              "not-equals",
              "less-than",
              "less-than-or-equals",
              "greater-than",
              "greater-than-or-equals",}
        );
        List<String> cons = Arrays.asList(new String[]{"and", "or", "not"});
        List<String> fun = Arrays.asList(
          new String[]{"range-match", "longest-prefix-match", "has-prefix"}
        );
        boolean collator = false;

        for (int i = 0; i < attributes.size(); i++) {
            attributes.set(i, attributes.get(i).toLowerCase());
        }
        while (st.hasMoreElements()) {
            String t = st.nextToken();
            SleeAnnotationProcessor.log.fine(t);

            if (t.equals("#")) {
                collator = true;
            } else if (collator == true) {
                tn.setAttribute("collator-ref", t);
                collator = false;
            } else if (attributes.contains(t.toLowerCase())) {
                tn.setAttribute("attribute-name", t);
            } else if (parameters.contains(t)) {
                tn.setAttribute(
                  calculatePrefix((Element) cn) + "parameter",
                  t
                );
            } else if (ops.contains(t)) {
                cn.appendChild(cn = doc.createElement("compare"));
                copyTempAttrs((Element) cn, tn);
                ((Element) cn).setAttribute("op", t);
            } else if (cons.contains(t)) {
                copyTempAttrs((Element) cn, tn);
                //log.fine(cn.getParentNode().getNodeName());
                Element qn;
                Node on = cn
                  .getParentNode()
                  .replaceChild(qn = doc.createElement(t), cn);
                qn.appendChild(on);
                cn = qn;
            } else if (fun.contains(t)) {
                cn.appendChild(cn = doc.createElement(t));
                copyTempAttrs((Element) cn, tn);
            } else if (t.equals("(")) {
            } else if (t.equals(")")) {
                cn = (Element) cn.getParentNode();
            } else if (t.equals(" ")) {
            } //constant
            //FIX BUG HERE WHEN NO ATTRIBUTENAMES
            else {
                if (cn instanceof Element) {
                    ((Element) cn).setAttribute(
                      calculatePrefix((Element) cn) + "value",
                      t
                    );
                } else {
                    throw new Exception(
                      "no attribute-name attribute on query (missing CMP parameter?)"
                    );
                }
            }
        }

        copyTempAttrs((Element) cn, tn);

        return e;
    }

    public XPath getXPath() {
        return xpath;
    }

    /**
     * Compiles and evaluates the given XPath expression against
     * {@code item}, returning the result as a boolean.
     */
    public boolean evaluateBoolean(String expression, Object item)
      throws javax.xml.xpath.XPathExpressionException {
        // the shared XPath implementation is not thread safe
        synchronized (xpath) {
            return xpath
              .compile(expression)
              .evaluate(item, XPathConstants.BOOLEAN)
              .equals(Boolean.TRUE);
        }
    }

    public Map<String, String> getPublicMap() {
        return pubmap;
    }

    public Map<String, String> getSystemMap() {
        return sysmap;
    }

    public CatalogResolver getCatalogResolver() {
        return cr;
    }

    public DocumentBuilderFactory getDocumentBuilderFactory() {
        return dbf;
    }

    private String calculatePrefix(Element cn) {
        if (cn.getNodeName().equals("range-match")
          && ((cn.getAttributeNode("from-value") == null)
          & (cn.getAttributeNode("from-parameter") == null))) {
            return "from-";
        } else if (cn.getNodeName().equals("range-match")
          && ((cn.getAttributeNode("to-value") == null)
          & (cn.getAttributeNode("to-parameter") == null))) {
            return "to-";
        }
        return "";
    }

    private void copyTempAttrs(Element cn, Element tn) {
        NamedNodeMap attributes = tn.getAttributes();
        for (int i = 0; i < attributes.getLength(); i++) {
            Attr item = (Attr) attributes.item(i);
            attributes.removeNamedItem(item.getName());
            cn.setAttributeNode(item);
        }
    }

    private void setIdAttributes(Node node) {
    }
}
