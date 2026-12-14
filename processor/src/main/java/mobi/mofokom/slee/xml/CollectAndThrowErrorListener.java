package mobi.mofokom.slee.xml;

import mobi.mofokom.slee.SleeAnnotationProcessor;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.logging.Level;
import javax.xml.transform.ErrorListener;
import javax.xml.transform.TransformerException;

import mobi.mofokom.slee.SleeAnnotationProcessor;

/**
 * Error listener that collects errors and fatal errors, throwing the first
 * one on demand via {@link #checkAndThrow()}.
 *
 * @author wozza
 */
public class CollectAndThrowErrorListener implements ErrorListener {

    List<TransformerException> exceptions = new ArrayList<>();

    public CollectAndThrowErrorListener() {
    }

    @Override
    public void warning(TransformerException exception)
      throws TransformerException {
        SleeAnnotationProcessor.log.log(Level.WARNING, message(exception));
    }

    @Override
    public void error(TransformerException exception)
      throws TransformerException {
        SleeAnnotationProcessor.log.log(Level.SEVERE, message(exception));
        exceptions.add(exception);
    }

    @Override
    public void fatalError(TransformerException exception)
      throws TransformerException {
        SleeAnnotationProcessor.log.log(Level.SEVERE, message(exception));
        exceptions.add(exception);
    }

    private String message(TransformerException exception) {
        return String.format(
          "%1$s - %2$s",
          (exception.getLocator() == null)
          ? "<unknown system id>"
          : exception.getLocator().getSystemId(),
          exception.getMessageAndLocation()
          + " - cause: "
          + (exception.getCause() == null
          ? null
          : exception.getCause().getMessage())
        );
    }

    public void checkAndThrow() throws TransformerException {
        try {
            throw exceptions.iterator().next();
        } catch (NoSuchElementException x) {
        }
    }
}
