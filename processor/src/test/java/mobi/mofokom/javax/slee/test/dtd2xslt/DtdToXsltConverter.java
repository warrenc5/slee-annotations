package mobi.mofokom.javax.slee.test.dtd2xslt;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;
import org.xmlmiddleware.schemas.dtds.*;
import org.xmlmiddleware.utils.XMLMiddlewareException;
import org.xmlmiddleware.xmlutils.XMLName;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URISyntaxException;
import java.util.*;
import static java.util.stream.Collectors.*;
import org.junit.Test;

public class DtdToXsltConverter {

    private static Map<String, String> nameMap = new LinkedHashMap<>();

    static {

        nameMap.put("activity-context-attribute-alias", "");
        nameMap.put("activity-context-interface-factory-interface", "");
        nameMap.put("activity-context-interface-factory-interface-name", "");
        nameMap.put("activity-context-interface-factory-name", "");
        nameMap.put("activity-type", "");
        nameMap.put("activity-type-name", "");
        nameMap.put("address-profile-spec-alias-ref", "");
        nameMap.put("address-profile-table", "");
        nameMap.put("and", "");
        nameMap.put("attribute-alias-name", "");
        nameMap.put("cmp-field", "");
        nameMap.put("cmp-field-name", "");
        nameMap.put("collator", "");
        nameMap.put("collator-alias", "");
        nameMap.put("config-property", "");
        nameMap.put("config-property-name", "");
        nameMap.put("config-property-type", "");
        nameMap.put("config-property-value", "");
        nameMap.put("default-priority", "");
        nameMap.put("deployable-unit", "");
        nameMap.put("description", "");
        nameMap.put("ejb-ref", "");
        nameMap.put("ejb-ref-name", "");
        nameMap.put("ejb-ref-type", "");
        nameMap.put("env-entry", "");
        nameMap.put("env-entry-name", "");
        nameMap.put("env-entry-type", "");
        nameMap.put("env-entry-value", "");
        nameMap.put("event", "");
        nameMap.put("event-class-name", "");
        nameMap.put("event-definition", "");
        nameMap.put("event-jar", "");
        nameMap.put("event-name", "");
        nameMap.put("event-resource-option", "");
        nameMap.put("event-type-name", "");
        nameMap.put("event-type-ref", "");
        nameMap.put("event-type-vendor", "");
        nameMap.put("event-type-version", "");
        nameMap.put("get-child-relation-method", "");
        nameMap.put("get-child-relation-method-name", "");
        nameMap.put("get-profile-cmp-method", "");
        nameMap.put("get-profile-cmp-method-name", "");
        nameMap.put("home", "");
        nameMap.put("initial-event-select", "");
        nameMap.put("initial-event-selector-method-name", "");
        nameMap.put("jar", "");
        nameMap.put("jar-name", "");
        nameMap.put("library", "");
        nameMap.put("library-jar", "");
        nameMap.put("library-name", "");
        nameMap.put("library-ref", "libraryRefs");
        nameMap.put("library-vendor", "");
        nameMap.put("library-version", "");
        nameMap.put("locale-country", "");
        nameMap.put("locale-language", "");
        nameMap.put("locale-variant", "");
        nameMap.put("not", "");
        nameMap.put("or", "");
        nameMap.put("profile-abstract-class", "");
        nameMap.put("profile-abstract-class-name", "");
        nameMap.put("profile-classes", "");
        nameMap.put("profile-cmp-interface", "");
        nameMap.put("profile-cmp-interface-name", "");
        nameMap.put("profile-local-interface", "");
        nameMap.put("profile-local-interface-name", "");
        nameMap.put("profile-management-interface", "");
        nameMap.put("profile-management-interface-name", "");
        nameMap.put("profile-spec", "");
        nameMap.put("profile-spec-alias", "");
        nameMap.put("profile-spec-alias-ref", "");
        nameMap.put("profile-spec-jar", "");
        nameMap.put("profile-spec-name", "");
        nameMap.put("profile-spec-ref", "");
        nameMap.put("profile-spec-vendor", "");
        nameMap.put("profile-spec-version", "");
        nameMap.put("profile-table-interface", "");
        nameMap.put("profile-table-interface-name", "");
        nameMap.put("profile-usage-parameters-interface", "");
        nameMap.put("profile-usage-parameters-interface-name", "");
        nameMap.put("query", "");
        nameMap.put("remote", "");
        nameMap.put("resource-adaptor", "");
        nameMap.put("resource-adaptor-class", "");
        nameMap.put("resource-adaptor-class-name", "");
        nameMap.put("resource-adaptor-classes", "");
        nameMap.put("resource-adaptor-entity-binding", "");
        nameMap.put("resource-adaptor-entity-link", "");
        nameMap.put("resource-adaptor-interface", "");
        nameMap.put("resource-adaptor-interface-name", "");
        nameMap.put("resource-adaptor-jar", "");
        nameMap.put("resource-adaptor-name", "");
        nameMap.put("resource-adaptor-object-name", "");
        nameMap.put("resource-adaptor-type", "");
        nameMap.put("resource-adaptor-type-binding", "");
        nameMap.put("resource-adaptor-type-classes", "");
        nameMap.put("resource-adaptor-type-jar", "");
        nameMap.put("resource-adaptor-type-name", "");
        nameMap.put("resource-adaptor-type-ref", "");
        nameMap.put("resource-adaptor-type-vendor", "");
        nameMap.put("resource-adaptor-type-version", "");
        nameMap.put("resource-adaptor-usage-parameters-interface", "");
        nameMap.put("resource-adaptor-usage-parameters-interface-name", "");
        nameMap.put("resource-adaptor-vendor", "");
        nameMap.put("resource-adaptor-version", "");
        nameMap.put("root-sbb", "");
        nameMap.put("sbb", "@Sbb");
        nameMap.put("sbb-abstract-class", "");
        nameMap.put("sbb-abstract-class-name", "");
        nameMap.put("sbb-activity-context-attribute-name", "");
        nameMap.put("sbb-activity-context-interface", "");
        nameMap.put("sbb-activity-context-interface-name", "");
        nameMap.put("sbb-alias", "");
        nameMap.put("sbb-alias-ref", "");
        nameMap.put("sbb-classes", "");
        nameMap.put("sbb-jar", "");
        nameMap.put("sbb-local-interface", "");
        nameMap.put("sbb-local-interface-name", "");
        nameMap.put("sbb-name", "");
        nameMap.put("sbb-ref", "");
        nameMap.put("sbb-usage-parameters-interface", "");
        nameMap.put("sbb-usage-parameters-interface-name", "");
        nameMap.put("sbb-vendor", "");
        nameMap.put("sbb-version", "");
        nameMap.put("security-permission-spec", "");
        nameMap.put("security-permissions", "");
        nameMap.put("service", "");
        nameMap.put("service-name", "");
        nameMap.put("service-vendor", "");
        nameMap.put("service-version", "");
        nameMap.put("service-xml", "");
        nameMap.put("usage-parameter", "");
    }

    private static String formalize(String name) {
        String v = nameMap.get(name);
        if (v == null || "".equals(v)) {
            nameMap.put(name, "");
            return name;
        } else {
            return v;
        }
    }

    private static void addComma() {
        Element eif = addElement("if");
        eif.setAttribute("test", "position() != last()");
        stack.push(eif);
        addText(",");
        stack.pop();

    }

    private static void addNewLine() {
        Element eif = addElement("if");
        eif.setAttribute("test", "position() = last()");
        stack.push(eif);
        addText(System.lineSeparator());
        stack.pop();
    }

    @Test
    public void main() throws Exception { // Load xslt-base.xml using JAXP
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);

        for (String s : new String[]{"dtd/slee-deployable-unit_1_1.dtd",
            "dtd/slee-event-jar_1_1.dtd",
            "dtd/slee-library-jar_1_1.dtd",
            "dtd/slee-profile-spec-jar_1_1.dtd",
            "dtd/slee-resource-adaptor-jar_1_1.dtd",
            "dtd/slee-resource-adaptor-type-jar_1_1.dtd",
            "dtd/slee-sbb-jar_1_1.dtd",
            "dtd/slee-service_1_1.dtd"}) {
            InputStream in = DtdToXsltConverter.class
                    .getClassLoader().getResourceAsStream(s);
            if (in == null) {
                continue;
            }

            DocumentBuilder builder = dbf.newDocumentBuilder();
            InputStream xsltBaseStream = DtdToXsltConverter.class
                    .getClassLoader().getResourceAsStream("xslt-base.xml");

            if (xsltBaseStream == null) {
                throw new FileNotFoundException("xslt-base.xml");
            }

            Document xsltBase = builder.parse(xsltBaseStream);

            InputSource is = new InputSource(in);
            DTD dtd = loadDTD(is);

            System.out.println(s);
            convertDtdToTemplate(dtd, xsltBase);

            // Save to a new file
            String outputFile = "target/generated-test-sources/aj/" + s.replace("dtd/slee-", "").replaceAll("_.*.dtd", "-aj.xslt");  // Replace extension with xslt
            new File(outputFile).getParentFile().mkdirs();
            TransformerFactory transformerFactory = TransformerFactory.newInstance("org.apache.xalan.processor.TransformerFactoryImpl", null);
            Transformer transformer = transformerFactory.newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty("{http://xml.apache.org/xalan}indent-amount", "2");
            Result result = new StreamResult(new File(outputFile));
            Source source = new DOMSource(xsltBase);
            transformer.transform(source, result);
            System.out.println(outputFile);
        }
        System.out.println(nameMap.keySet().stream().sorted().collect(toList()));
        System.out.println(nameMap.entrySet().stream().map(e -> "nameMap.put(\"" + e.getKey() + "\"," + "\"" + e.getValue() + "\");").sorted().collect(joining("\n")));

        //new DeploymentDescriptorScanner().main();
    }

    private static DTD loadDTD(InputSource is) throws MalformedURLException, XMLMiddlewareException, IOException, URISyntaxException {
        DTDParser p = new DTDParser();
        return p.parseExternalSubset(is, null, null);
    }

    private static void convertDtdToTemplate(DTD dtd, Document xsltBase) {

        Map<XMLName, ElementType> et = new TreeMap<>((o1, o2) -> o1.getLocalName().compareTo(o2.getLocalName()));
        et.putAll(dtd.elementTypes);

        Iterator i = et.keySet().iterator();

        while (i.hasNext()) {
            stack.push(xsltBase.getDocumentElement());
            addContent(et.get(i.next()));
            /**if (i.hasNext()) {
                addText("*");
            } else {
                addText("?");
            }**/
            stack.pop();

        }
    }

    static Deque<Element> stack = new ArrayDeque<>();

    private static void addContent(ElementType e) {
        XMLName name = e.name;
        HashMap<XMLName, Particle> particles = new HashMap();
        switch (e.contentType) {
            case ElementType.CONTENT_ELEMENT:
                if (stack.peek().equals(stack.peek().getOwnerDocument().getDocumentElement())) {
                    org.w3c.dom.Element xslTemplate = addElement("template");
                    xslTemplate.setAttribute("match", name.getLocalName());
                    stack.push(xslTemplate);
                    addText(formalize(name.getLocalName()));
                    addAttributes(e.attributes);

                    if (e.content != null) {
                        addContent(e.content);
                    }
                    stack.pop();
                } else {
                    boolean loop = stack.peek().getLocalName().equals("for-each");
                    if (loop) {
                        addText("{");
                    } else {
                        addText(formalize(e.name.getLocalName()));
                    }
                    org.w3c.dom.Element eApply = addElement("apply-templates");
                    if (loop) {
                        eApply.setAttribute("select", "node()");
                        addText("}");

                        addComma();
                        addNewLine();
                    } else {
                        eApply.setAttribute("select", e.name.getLocalName());
                        addText(",");
                    }
                }
                break;
            case ElementType.CONTENT_ANY:
            case ElementType.CONTENT_PCDATA:

                if (stack.peek().equals(stack.peek().getOwnerDocument().getDocumentElement())) {
                    return;
                }

                pushIf(e.name);
                boolean loop = stack.peek().getLocalName().equals("for-each");
                if (!loop) {
                    addText(formalize(e.name.getLocalName()) + " = \"");
                } else {
                    addText(formalize(e.name.getLocalName()) + " = {");
                }

                org.w3c.dom.Element valueOf = addElement("value-of");
                if (loop) {
                    valueOf.setAttribute("select", "node()");
                    addText("}");
                    addComma();
                    addNewLine();
                } else {
                    valueOf.setAttribute("select", e.name.getLocalName());

                    addText("\"");
                    addText(",");
                }

                stack.pop();
                break;

            case ElementType.CONTENT_EMPTY:
            case ElementType.CONTENT_UNKNOWN:
            default:
        }
    }

    private static void addAttributes(Hashtable<XMLName, Attribute> attributes) {
        Map<XMLName, Attribute> at = new TreeMap<>((o1, o2) -> o1.getLocalName().compareTo(o2.getLocalName()));
        at.putAll(attributes);
        Iterator<Map.Entry<XMLName, Attribute>> i = at.entrySet().iterator();
        while (i.hasNext()) {
            addText();
            XMLName e = i.next().getKey();
            pushIf(e);
            Element applyTemplate = addElement("value-of");
            applyTemplate.setAttribute("select", normalizeSpace(e.getLocalName()));
            if (i.hasNext()) {
                addText(",");
            } else {
                addText("" + Character.LINE_SEPARATOR);
            }
            stack.pop();
        }
    }

    private static void addText(String text) {
        addElement("text").setTextContent(text);
    }

    private static void addText() {
        addElement("text").setTextContent("");
    }

    private static void addContent(Group g) {
        for (Particle p : g.members) {
            if (p.isRepeatable) {

                if (p instanceof Group) {
                    addContent((Group) p);
                } else {
                    ElementType e = ((Reference) p).elementType;
                    pushIf(e.name);
                    addText(e.name.getLocalName());
                    Element eFE = addElement("for-each");
                    eFE.setAttribute("select", ((Reference) p).elementType.name.getLocalName());
                    stack.push(eFE);
                    addContent((Reference) p);
                    stack.pop();
                    stack.pop();
                }
            } else {
                if (p instanceof Group) {
                    addContent((Group) p);
                } else {
                    addContent((Reference) p);
                }
            }
        }
    }

    private static void addContent(Reference g) {
        addContent(g.elementType);
    }

    private static String normalizeSpace(String localName) {
        return "normalize-space(" + localName + ")";
    }

    private static Element addElement(String name) {
        Element elementNS = stack.peek().getOwnerDocument().createElementNS("http://www.w3.org/1999/XSL/Transform", "xsl:" + name);
        stack.peek().appendChild(elementNS);
        return elementNS;
    }

    private static void pushIf(XMLName e) {
        Element eIf = addElement("if");
        eIf.setAttribute("test", e.getLocalName());
        stack.push(eIf);
    }

    /****
     activity-context-attribute-alias - ActivityContextAttributeAlias
2. cmp-field - CMPField
3. collator-alias - Collator
4. config-property - ConfigProperty
5. ejb-ref - EJBRef
6. env-entry - EnvEntry
7. event - EventHandler
8. event-class-name - eventClass
9. event-definition - eventTypeRef
10. event-jar - eventsEnabled
11. event-name - name
12. event-resource-option - eventResourceOption
13. event-type-name - eventType
14. event-type-ref - eventTypeRef
15. event-type-vendor - vendor
16. event-type-version - version
17. library - libraryRefs
18. library-jar - libraryRefs
19. library-name - libraryRefs
20. library-ref - LibraryRef
21. library-vendor - vendor
22. library-version - version
23. not - catchException
24. or - decomposition
25. profile-cmp-interface - ProfileCMP
26. profile-cmp-interface-name - ProfileCMP
27. profile-local-interface - localInterface
28. profile-local-interface-name - localInterface
29. profile-management-interface - managementInterface
30. profile-management-interface-name - managementInterface
31. profile-spec - ProfileSpec
32. profile-spec-alias - profileAliasRef
33. profile-spec-alias-ref - profileAliasRef
34. profile-spec-jar - ProfileSpecRef
35. profile-spec-name - ProfileSpecRef
36. profile-spec-ref - ProfileSpecRef
37. profile-spec-vendor - vendor
38. profile-spec-version - version
39. profile-table-interface - tableInterface
40. profile-table-interface-name - tableInterface
41. profile-usage-parameters-interface - UsageParametersInterface
42. profile-usage-parameters-interface-name - UsageParametersInterface
43. query - StaticQuery
44. remote - remote
45. resource-adaptor - ResourceAdaptor
46. resource-adaptor-class - raInterface
47. resource-adaptor-class-name - raInterface
48. resource-adaptor-interface - raInterface
49. resource-adaptor-interface-name - raInterface
50. resource-adaptor-jar - ResourceAdaptor
51. resource-adaptor-name - name
52. resource-adaptor-object-name - raObjectName
53. resource-adaptor-type - ResourceAdaptorType
54. resource-adaptor-type-binding - resourceAdaptorTypeBinding
55. resource-adaptor-type-jar - ResourceAdaptorTypeRef
56. resource-adaptor-type-name - ResourceAdaptorTypeRef
57. resource-adaptor-type-ref - ResourceAdaptorTypeRef
58. resource-adaptor-type-vendor - vendor
59. resource-adaptor-type-version - version
60. resource-adaptor-usage-parameters-interface - UsageParametersInterface
61. resource-adaptor-usage-parameters-interface-name - UsageParametersInterface
62. root-sbb - rootSbb
63. sbb - Sbb
64. sbb-abstract-class - abstractClass
65. sbb-abstract-class-name - abstractClass
66. sbb-activity-context-interface - SbbActivityContextFactory
67. sbb-activity-context-interface-name - SbbActivityContextFactory
68. sbb-alias - alias
69. sbb-alias-ref - sbbAliasRef
70. sbb-local-interface - localInterface
71. sbb-local-interface-name - localInterface
72. sbb-name - name
73. sbb-ref - SbbRef
74. sbb-usage-parameters-interface - UsageParametersInterface
75. sbb-usage-parameters-interface-name - UsageParametersInterface
76. sbb-vendor - vendor
77. sbb-version - version
78. security-permissions - securityPermissions
79. service - Service
80. service-name - name
81. service-vendor - vendor
82. service-version - version
83. usage-parameter - UsageParameter

No match found for:

1. activity-context-interface-factory-interface
2. activity-context-interface-factory-interface-name
3. activity-context-interface-factory-name
4. activity-type
5. activity-type-name
6. address-profile-spec-alias-ref
7. address-profile-table
8. attribute-alias-name
9. collator
10. config-property-name
11. config-property-type
12. config-property-value
13. default-priority
14. deployable-unit
15. description
16. get-child-relation-method
17. get-child-relation-method-name
18. get-profile-cmp-method
19. get-profile-cmp-method-name
20. home
21. initial-event-selector-method-name
22. jar
23. jar-name
24. library-jar
25. library-name

     */
}
