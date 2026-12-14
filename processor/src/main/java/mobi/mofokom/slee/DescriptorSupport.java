package mobi.mofokom.slee;

import static mobi.mofokom.slee.xml.XmlSupport.SLEE_DEPLOYABLE_UNIT_URL;
import static mobi.mofokom.slee.xml.XmlSupport.SLEE_EVENT_JAR_URL;
import static mobi.mofokom.slee.xml.XmlSupport.SLEE_PROFILE_SPEC_JAR_URL;
import static mobi.mofokom.slee.xml.XmlSupport.SLEE_RESOURCE_ADAPTOR_JAR_URL;
import static mobi.mofokom.slee.xml.XmlSupport.SLEE_RESOURCE_ADAPTOR_TYPE_JAR_URL;
import static mobi.mofokom.slee.xml.XmlSupport.SLEE_SBB_JAR_URL;
import static mobi.mofokom.slee.xml.XmlSupport.SLEE_SERVICE_URL;

import static java.util.stream.Collectors.toList;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.processing.RoundEnvironment;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.Templates;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import mobi.mofokom.slee.xml.CollectAndThrowErrorListener;
import mobi.mofokom.slee.xml.NodeListIterator;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

/**
 * Processes pre-existing SLEE deployment descriptors found on the classpath
 * (META-INF/*.xml), mapping DTD system ids to the bundled aj xslt
 * templates - extracted from {@link SleeAnnotationProcessor}.
 *
 * @author wozza
 */
public class DescriptorSupport {

    /**
     * Describes how to generate annotated Java sources for the entity
     * elements of a deployment descriptor: the xslt resource that
     * produces one .java file per entity, the xpath selecting the entity
     * elements, the name element holding the class simple name and the
     * element (optional) holding the fully qualified class name used to
     * derive the package.
     */
    private record AnnSpec(
      String stylesheet,
      String entityXPath,
      String nameElement,
      String packageElement
    ) {
    }

    private final SleeAnnotationProcessor processor;
    private final ClassLoader resourceClassLoader
      = Thread.currentThread().getContextClassLoader();
    private final Map<String, String> rsysmap = new HashMap<>();
    private final Map<String, AnnSpec> annSpecs = new HashMap<>();

    /**
     * Annotated java source generation is enabled by the "annGen"
     * processor option, or the annGen system property (used in tests).
     */
    private boolean annGenEnabled() {
        final Map<String, String> options = processor.getOptions();
        return (options != null && options.containsKey("annGen"))
          || Boolean.getBoolean("annGen");
    }

    public DescriptorSupport(SleeAnnotationProcessor processor) {
        this.processor = processor;
    }

    public void processExistingDescriptors(RoundEnvironment roundEnv)
      throws SAXException, ParserConfigurationException, FileNotFoundException, IOException, TransformerConfigurationException, TransformerException {
        // Load xslt-base.xml using JAXP
        processor.getXmlSupport().getDocumentBuilderFactory().setNamespaceAware(true);
        rsysmap.put(
          SLEE_EVENT_JAR_URL,
          "event-jar-aj.xslt"
        );
        rsysmap.put(
          SLEE_PROFILE_SPEC_JAR_URL,
          "profile-spec-jar-aj.xslt"
        );
        rsysmap.put(
          SLEE_RESOURCE_ADAPTOR_TYPE_JAR_URL,
          "resource-adaptor-type-jar-aj.xslt"
        );
        rsysmap.put(
          SLEE_RESOURCE_ADAPTOR_JAR_URL,
          "resource-adaptor-jar-aj.xslt"
        );
        rsysmap.put(
          SLEE_SBB_JAR_URL,
          "sbb-jar-aj.xslt"
        );
        rsysmap.put(
          SLEE_SERVICE_URL,
          "service-aj.xslt"
        );
        rsysmap.put(
          SLEE_DEPLOYABLE_UNIT_URL,
          "deployable-unit"
        );

        annSpecs.put(
          "event-jar-aj.xslt",
          new AnnSpec(
            "ann/event-jar-ann.xslt",
            "/event-jar/event-definition",
            "event-type-name",
            "event-class-name"
          )
        );
        annSpecs.put(
          "sbb-jar-aj.xslt",
          new AnnSpec(
            "ann/sbb-jar-ann.xslt",
            "/sbb-jar/sbb",
            "sbb-name",
            "sbb-abstract-class-name"
          )
        );
        annSpecs.put(
          "profile-spec-jar-aj.xslt",
          new AnnSpec(
            "ann/profile-spec-jar-ann.xslt",
            "/profile-spec-jar/profile-spec",
            "profile-spec-name",
            "profile-cmp-interface-name"
          )
        );
        annSpecs.put(
          "resource-adaptor-jar-aj.xslt",
          new AnnSpec(
            "ann/resource-adaptor-jar-ann.xslt",
            "/resource-adaptor-jar/resource-adaptor",
            "resource-adaptor-name",
            "resource-adaptor-class-name"
          )
        );
        annSpecs.put(
          "resource-adaptor-type-jar-aj.xslt",
          new AnnSpec(
            "ann/resource-adaptor-type-jar-ann.xslt",
            "/resource-adaptor-type-jar/resource-adaptor-type",
            "resource-adaptor-type-name",
            "activity-type-name"
          )
        );

        for (String s : new String[]{
            "META-INF/deployable-unit.xml",
            "META-INF/event-jar.xml",
            //"META-INF/library-jar.xml",
            "META-INF/profile-spec-jar.xml",
            "META-INF/resource-adaptor-jar.xml",
            "META-INF/resource-adaptor-type-jar.xml",
            "META-INF/sbb-jar.xml",}) {
            try {
                processExistingResource(s);
            } catch (RuntimeException x) {
                x.printStackTrace();
            }
        }
    }

    private void processExistingResource(String s) {
        final XPath xpath = processor.getXmlSupport().getXPath();
        List<URL> resources = resourceClassLoader
          .resources(s)
          .collect(toList());

        if (resources.isEmpty()) {
            SleeAnnotationProcessor.log.warning("no " + s + " files found on classpath.");
            return;
        } else {
            SleeAnnotationProcessor.log.info(resources.toString());
        }
        for (URL resource : resources) {
            try {
                SleeAnnotationProcessor.log.info(resource.toExternalForm());
                InputStream in = resource.openStream();

                InputSource insource = new InputSource(in);
                DocumentBuilder builder = processor.getXmlSupport().getDocumentBuilderFactory().newDocumentBuilder();
                Document doc = builder.parse(insource);
                String sys = doc.getDoctype().getSystemId();

                if (sys == null) {
                    throw new IllegalArgumentException("no system id on " + s);
                }

                SleeAnnotationProcessor.log.info(sys + " " + rsysmap.get(sys));
                String transformFile = rsysmap.get(sys);
                if ("deployable-unit".equals(transformFile)) {
                    //TODO: locate service-xml elements and process those
                    NodeList ret = (NodeList) xpath
                      .compile("/deployable-unit/service-xml")
                      .evaluate(
                        doc.getDocumentElement(),
                        XPathConstants.NODESET
                      );
                    if (ret != null) {
                        for (Node n : new NodeListIterator(ret)) {
                            SleeAnnotationProcessor.log.info(
                              n.getLocalName() + " " + n.getTextContent()
                            );
                            processExistingResource(n.getTextContent().trim());
                        }
                    }
                    continue;
                }

                String outputFile
                  = "target/generated-sources/aj/"
                  + transformFile.replace(".xslt", ".aj");
                if (annGenEnabled()) {
                    generateAnnotatedSources(doc, transformFile);
                }
                URL xsltBase
                  = SleeAnnotationProcessor.class.getClassLoader().getResource(
                    "aj/" + transformFile
                  );

                if (xsltBase == null) {
                    throw new FileNotFoundException(transformFile);
                }

                InputStream xsltBaseStream = xsltBase.openStream();

                InputSource is = new InputSource(in);
                TransformerFactory transformerFactory
                  = TransformerFactory.newInstance(
                    "org.apache.xalan.processor.TransformerFactoryImpl",
                    null
                  );
                Templates template = transformerFactory.newTemplates(
                  new StreamSource(xsltBaseStream)
                );
                Transformer transformer = template.newTransformer();
                transformer.setOutputProperty(OutputKeys.INDENT, "yes");
                transformer.setOutputProperty(
                  "{http://xml.apache.org/xalan}indent-amount",
                  "2"
                );
                transformer.setErrorListener(
                  new CollectAndThrowErrorListener()
                );
                File f = new File(outputFile);
                f.getParentFile().mkdirs();
                Result result = new StreamResult(f);
                Source source = new DOMSource(doc);
                transformer.transform(source, result);
                SleeAnnotationProcessor.log.info(outputFile);
            } catch (Exception x) {
                SleeAnnotationProcessor.log.warning(x.getClass().getName() + " " + x.getMessage());
            }
        }
    }

    /**
     * Generates one annotated .java source file per entity element of a
     * scanned deployment descriptor, when the "annGen" option is set.
     * Each entity element is transformed individually so the class
     * simple name and package can drive the output file location.
     */
    private void generateAnnotatedSources(Document doc, String transformFile) {
        final AnnSpec spec = annSpecs.get(transformFile);
        if (spec == null) {
            SleeAnnotationProcessor.log.info(
              "no annotated source generation for " + transformFile
            );
            return;
        }
        try {
            final XPath xpath = processor.getXmlSupport().getXPath();
            final NodeList entities = (NodeList) xpath
              .compile(spec.entityXPath())
              .evaluate(doc, XPathConstants.NODESET);
            final TransformerFactory tf = TransformerFactory.newInstance();
            final Templates templates = tf.newTemplates(
              new StreamSource(
                resourceClassLoader.getResourceAsStream(spec.stylesheet())
              )
            );
            for (Node node : new NodeListIterator(entities)) {
                generateAnnotatedSource(spec, templates, (Element) node);
            }
        } catch (Exception x) {
            SleeAnnotationProcessor.log.warning(
              x.getClass().getName() + " " + x.getMessage()
            );
        }
    }

    private void generateAnnotatedSource(
      AnnSpec spec,
      Templates templates,
      Element entity
    ) throws TransformerException, IOException {
        String name = childText(entity, spec.nameElement());
        String packageOrNull = childText(entity, spec.packageElement());
        if (name == null || name.isEmpty()) {
            SleeAnnotationProcessor.log.warning(
              "no " + spec.nameElement() + " on " + entity.getNodeName()
            );
            return;
        }
        String pkg = "";
        String simple = name;
        if (name.contains(".")) {
            // name is a fully qualified class name - split it
            int i = name.lastIndexOf('.');
            pkg = name.substring(0, i);
            simple = name.substring(i + 1);
        }
        if (packageOrNull != null && packageOrNull.contains(".")) {
            pkg = packageOrNull.substring(0, packageOrNull.lastIndexOf('.'));
        }
        final String outputFile
          = "target/generated-sources/annotations-ann/"
          + pkg.replace('.', '/')
          + "/"
          + simple
          + ".java";
        final File f = new File(outputFile);
        f.getParentFile().mkdirs();
        final Transformer transformer = templates.newTransformer();
        transformer.setParameter("packageName", pkg);
        transformer.setParameter("simpleName", simple);
        transformer.transform(
          new DOMSource(entity),
          new StreamResult(f)
        );
        SleeAnnotationProcessor.log.info(outputFile);
    }

    /**
     * First descendant text with the given local name, searched in
     * document order (the name/package elements may be nested - e.g.
     * sbb-abstract-class-name sits inside sbb-classes).
     */
    private static String childText(Element parent, String localName) {
        final NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            final Node n = children.item(i);
            if (localName.equals(n.getLocalName())) {
                return n.getTextContent().trim();
            }
            if (n instanceof Element) {
                final String text = childText((Element) n, localName);
                if (text != null) {
                    return text;
                }
            }
        }
        return null;
    }
}