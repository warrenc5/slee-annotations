package mobi.mofokom.slee;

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

    private final SleeAnnotationProcessor processor;
    private final ClassLoader resourceClassLoader
      = Thread.currentThread().getContextClassLoader();
    private final Map<String, String> rsysmap = new HashMap<>();

    public DescriptorSupport(SleeAnnotationProcessor processor) {
        this.processor = processor;
    }

    public void processExistingDescriptors(RoundEnvironment roundEnv)
      throws SAXException, ParserConfigurationException, FileNotFoundException, IOException, TransformerConfigurationException, TransformerException {
        // Load xslt-base.xml using JAXP
        processor.getXmlSupport().getDocumentBuilderFactory().setNamespaceAware(true);
        rsysmap.put(
          "http://java.sun.com/dtd/slee-event-jar_1_1.dtd",
          "event-jar-aj.xslt"
        );
        rsysmap.put(
          "http://java.sun.com/dtd/slee-profile-spec-jar_1_1.dtd",
          "profile-spec-jar-aj.xslt"
        );
        rsysmap.put(
          "http://java.sun.com/dtd/slee-resource-adaptor-type-jar_1_1.dtd",
          "resource-adaptor-type-jar-aj.xslt"
        );
        rsysmap.put(
          "http://java.sun.com/dtd/slee-resource-adaptor-jar_1_1.dtd",
          "resource-adaptor-jar-aj.xslt"
        );
        rsysmap.put(
          "http://java.sun.com/dtd/slee-sbb-jar_1_1.dtd",
          "sbb-jar-aj.xslt"
        );
        rsysmap.put(
          "http://java.sun.com/dtd/slee-service_1_1.dtd",
          "service-aj.xslt"
        );
        rsysmap.put(
          "http://java.sun.com/dtd/slee-deployable-unit_1_1.dtd",
          "deployable-unit"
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
}