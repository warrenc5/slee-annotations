package mobi.mofokom.slee.aspect;

/*
 * Generates the SLEE descriptor resources (META-INF/*.xml) by testing
 * the generated annotations document for the presence of each
 * annotation type and transforming the document with the matching
 * stylesheet. Extracted from SleeAnnotationProcessor.
 */

import static mobi.mofokom.slee.AnnotationSupport.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.xpath.XPathExpressionException;
import org.xml.sax.SAXException;
import mobi.mofokom.slee.SleeAnnotationProcessor;

public class DescriptorGenerator {

    private final SleeAnnotationProcessor processor;

    public DescriptorGenerator(SleeAnnotationProcessor processor) {
        this.processor = processor;
    }

    public void generateDescriptors()
      throws XPathExpressionException, InstantiationException, IllegalAccessException, IOException, ParserConfigurationException, SAXException, ClassNotFoundException, TransformerException {
        List<Callable<Void>> tasks = new ArrayList<>();
        tasks.add(() -> {
            generateDescriptor(
              "descriptor/event-jar.xslt",
              "META-INF/event-jar.xml",
              ANN_MOFOKOM + "event." + ANN_EVENT_TYPE,
              ANN_MOBICENTS + ANN_EVENT_TYPE,
              "CLASS",
              "no events for event-jar.xml"
            );
            return null;
        });
        tasks.add(() -> {
            generateDescriptor(
              "descriptor/service.xslt",
              "service.xml",
              ANN_MOFOKOM + ANN_SERVICE,
              ANN_MOBICENTS + ANN_SERVICE,
              "CLASS",
              "no services for service-jar.xml"
            );
            return null;
        });
        tasks.add(() -> {
            generateDescriptor(
              "descriptor/resource-adaptor-jar.xslt",
              "META-INF/resource-adaptor-jar.xml",
              ANN_MOFOKOM + ANN_RESOURCE_ADAPTOR,
              ANN_MOBICENTS + ANN_RESOURCE_ADAPTOR,
              "CLASS",
              "no resource-adaptors for resource-adaptors-jar.xml"
            );
            return null;
        });
        tasks.add(() -> {
            generateDescriptor(
              "descriptor/resource-adaptor-type-jar.xslt",
              "META-INF/resource-adaptor-type-jar.xml",
              ANN_MOFOKOM + ANN_RESOURCE_ADAPTOR_TYPE,
              ANN_MOBICENTS + ANN_RESOURCE_ADAPTOR_TYPE,
              "CLASS",
              "no resource-adaptor-types for resource-adaptor-type-jar.xml"
            );
            return null;
        });
        tasks.add(() -> {
            generateDescriptor(
              "descriptor/profile-spec-jar.xslt",
              "META-INF/profile-spec-jar.xml",
              ANN_MOFOKOM + ANN_PROFILE_SPEC,
              ANN_MOBICENTS + ANN_PROFILE_SPEC,
              "CLASS' or @kind='INTERFACE",
              "no profiles for profile-jar.xml"
            );
            return null;
        });
        tasks.add(() -> {
            generateDescriptor(
              "descriptor/sbb-jar.xslt",
              "META-INF/sbb-jar.xml",
              ANN_MOFOKOM + ANN_SBB,
              ANN_MOBICENTS + ANN_SBB,
              "CLASS",
              "no sbbs for sbb-jar.xml"
            );
            return null;
        });

        ExecutorService executor = Executors.newFixedThreadPool(tasks.size());
        try {
            List<Future<Void>> futures = new ArrayList<>();
            for (Callable<Void> task : tasks) {
                futures.add(executor.submit(task));
            }
            for (Future<Void> future : futures) {
                try {
                    future.get();
                } catch (ExecutionException x) {
                    throw unwrap(x);
                } catch (InterruptedException x) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(x);
                }
            }
        } finally {
            executor.shutdown();
        }
    }

    private static RuntimeException unwrap(ExecutionException x) {
        Throwable cause = x.getCause();
        if (cause instanceof RuntimeException) {
            return (RuntimeException) cause;
        }
        if (cause instanceof Error) {
            throw (Error) cause;
        }
        return new RuntimeException(cause);
    }

    /**
     * If the generated annotations document contains an element with
     * the given annotation, transform it into the named generated
     * resource; otherwise log the nothing-to-do message.
     */
    private void generateDescriptor(
      String transformFile,
      String fileName,
      String mofoKomAnnotation,
      String mobicentsAnnotation,
      String kindExpression,
      String nothingToDo
    )
      throws XPathExpressionException, InstantiationException, IllegalAccessException, IOException, ParserConfigurationException, SAXException, ClassNotFoundException, TransformerException {
        final String annotationXPath = String.format(
          "count(/process/element[@kind='%s']/annotation[@name='%s' or @name='%s'])>0",
          kindExpression,
          mofoKomAnnotation,
          mobicentsAnnotation
        );
        if (processor.getXmlSupport().evaluateBoolean(
          annotationXPath,
          processor.getDoc()
        )) {
            processor.processOutput(
              processor.getDoc(),
              transformFile,
              fileName,
              ""
            );
        } else {
            SleeAnnotationProcessor.log.info(nothingToDo);
        }
    }
}