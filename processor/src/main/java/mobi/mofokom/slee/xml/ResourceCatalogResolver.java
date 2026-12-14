package mobi.mofokom.slee.xml;

import mobi.mofokom.slee.SleeAnnotationProcessor;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.logging.Level;
import javax.xml.transform.Source;
import javax.xml.transform.TransformerException;
import javax.xml.transform.stream.StreamSource;
import org.apache.xml.resolver.CatalogManager;
import org.apache.xml.resolver.tools.CatalogResolver;
import org.xml.sax.InputSource;

import mobi.mofokom.slee.SleeAnnotationProcessor;

/**
 * Catalog resolver that additionally resolves "resource:" locations from the
 * thread context class loader.
 *
 * @author wozza
 */
class ResourceCatalogResolver extends CatalogResolver {

    ResourceCatalogResolver(CatalogManager manager) {
        super(manager);
    }

    @Override
    public InputSource resolveEntity(String publicId, String systemId) {
        String resolvedEntity = super.getResolvedEntity(
          publicId,
          systemId
        );
        SleeAnnotationProcessor.log.info("locating " + resolvedEntity);
        if (resolvedEntity.startsWith("resource:")) {
            return resolveResource(resolvedEntity.substring(9));
        }
        return super.resolveEntity(publicId, systemId);
    }

    @Override
    public Source resolve(String href, String base)
      throws TransformerException {
        SleeAnnotationProcessor.log.info("resolve " + href);
        if (href.startsWith("resource:")) {
            return new StreamSource(
              resolveResource(href.substring(9)).getByteStream(),
              href
            );
        }

        return super.resolve(href, base);
    }

    private InputSource resolveResource(String location) {
        URL resource = Thread.currentThread()
          .getContextClassLoader()
          .getResource(location);
        if (resource == null) {
            SleeAnnotationProcessor.log.warning(location + " not found");
        }
        SleeAnnotationProcessor.log.info("located " + resource.toExternalForm());

        InputStream r = null;
        try {
            r = resource.openStream();
        } catch (IOException ex) {
            SleeAnnotationProcessor.log.log(
              Level.WARNING,
              location + " " + ex.getMessage(),
              ex
            );
        }
        InputSource inputSource = new InputSource(r);
        inputSource.setPublicId(location);
        inputSource.setSystemId(resource.toExternalForm());
        return inputSource;
    }
}
