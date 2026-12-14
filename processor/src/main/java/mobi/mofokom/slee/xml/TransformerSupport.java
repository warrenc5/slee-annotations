package mobi.mofokom.slee.xml;

/*
 * XSLT support extracted from SleeAnnotationProcessor: owns the
 * TransformerFactory configuration, binary translet resolution and
 * the common transformer output property setup shared by every
 * transformation.
 */

import java.io.InputStream;
import java.util.Map;
import java.util.logging.Level;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.Templates;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamSource;
import mobi.mofokom.slee.SleeAnnotationProcessor;

public class TransformerSupport {

    private final SleeAnnotationProcessor processor;
    private final XmlSupport xmlSupport;

    private TransformerFactory tf;

    public TransformerSupport(
      SleeAnnotationProcessor processor,
      XmlSupport xmlSupport
    ) {
        this.processor = processor;
        this.xmlSupport = xmlSupport;
    }

    /**
     * Creates the TransformerFactory used for all transformations.
     */
    public void configureTransformer(String transformerFactoryClass) {
        if (transformerFactoryClass == null) {
            transformerFactoryClass
              = "org.apache.xalan.xsltc.trax.TransformerFactoryImpl";
        }

        tf = TransformerFactory.newInstance(
          transformerFactoryClass,
          processor.getClass().getClassLoader()
        );
        tf.setErrorListener(new CollectAndThrowErrorListener());

        tf.setURIResolver(xmlSupport.getCatalogResolver());
        SleeAnnotationProcessor.log.info(
          "Initialized " + transformerFactoryClass
        );
    }

    /**
     * Transforms {@code source} into {@code result} using the
     * stylesheet {@code transformFile} (binary translet if available,
     * otherwise the stylesheet itself).
     */
    public Transformer transform(
      Source source,
      String transformFile,
      Result result,
      String publicId,
      String systemId
    ) throws TransformerException {
        Transformer transform = null;
        Templates template = null;
        boolean binary = false;

        // strip any directory prefix - translet class names have no path
        String simpleName
          = transformFile.substring(transformFile.lastIndexOf('/') + 1);
        String binaryTranslet = simpleName
          .replace('-', '_')
          .substring(0, simpleName.length() - 5);

        if (Boolean.valueOf(processor.getOptions().get("nobinary"))) {
            SleeAnnotationProcessor.log.warning(
              "falling back to non-binary transforms only"
            );
            binary = false;
        } else {
            try {
                binary
                  = null
                  != Class.forName(
                    SleeAnnotationProcessor.class.getPackage().getName()
                    + ".translet."
                    + binaryTranslet
                  );
                SleeAnnotationProcessor.log.warning(
                  "binary transforms for " + transformFile
                );
            } catch (ClassNotFoundException x) {
                SleeAnnotationProcessor.log.warning(
                  x.getMessage()
                  + " non-binary transforms only for "
                  + transformFile
                );
            }
        }

        try {
            if (transformFile != null && binary) {
                try {
                    // the factory attributes below are read by
                    // tf.newTemplates(null) - serialise the configure
                    // and template creation so concurrent transforms
                    // cannot pick up each other's translet-name
                    synchronized (this) {
                        tf.setAttribute("use-classpath", Boolean.TRUE);

                        tf.setAttribute("translet-name", binaryTranslet);
                        tf.setAttribute(
                          "package-name",
                          SleeAnnotationProcessor.class.getPackage().getName()
                          + ".translet"
                        );

                        template = tf.newTemplates(null);
                    }
                } catch (IllegalArgumentException x) {
                    binary = false;
                    SleeAnnotationProcessor.log.warning(x.getMessage());
                }
            }

            if (binary) {
                transform = template.newTransformer();
            } else if (transformFile != null) {
                InputStream transformStream = processor.getClass()
                  .getClassLoader()
                  .getResourceAsStream(transformFile);
                StreamSource streamSource = new StreamSource(
                  transformStream,
                  transformFile
                );
                transform = tf.newTransformer(streamSource);
            } else {
                transform = tf.newTransformer();
            }

            configureOutput(transform, publicId, systemId);

            transform.setParameter(
              "slee_debug",
              Boolean.valueOf(processor.getOptions().get("debug"))
            );

            SleeAnnotationProcessor.log.info(
              "transforming source "
              + source.getSystemId()
              + " to result "
              + result.getSystemId()
            );
            transform.transform(source, result);
        } catch (Exception ex) {
            SleeAnnotationProcessor.log.log(
              Level.WARNING,
              ex.getMessage(),
              ex
            );
            ((CollectAndThrowErrorListener) tf.getErrorListener())
              .checkAndThrow();

            if (transform != null) {
                ((CollectAndThrowErrorListener) transform.getErrorListener())
                  .checkAndThrow();
            }
        }
        return transform;
    }

    /**
     * Common output property setup applied to every transformer:
     * error listener, doctype properties, indentation and the
     * catalog aware URI resolver.
     */
    private void configureOutput(
      Transformer transform,
      String publicId,
      String systemId
    ) throws TransformerException {
        transform.setErrorListener(new CollectAndThrowErrorListener());

        if (systemId != null) {
            transform.setOutputProperty(
              OutputKeys.DOCTYPE_SYSTEM,
              systemId
            );
        }
        if (publicId != null) {
            transform.setOutputProperty(
              OutputKeys.DOCTYPE_PUBLIC,
              publicId
            );
        }

        transform.setOutputProperty(OutputKeys.INDENT, "yes");
        transform.setOutputProperty(
          "{http://xml.apache.org/xalan}indent-amount",
          System.getProperty("xalan.indent-amount", "2")
        );
        transform.setURIResolver(xmlSupport.getCatalogResolver());
    }
}