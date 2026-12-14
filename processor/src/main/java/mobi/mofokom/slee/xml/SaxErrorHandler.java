package mobi.mofokom.slee.xml;

import mobi.mofokom.slee.SleeAnnotationProcessor;

import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import mobi.mofokom.slee.SleeAnnotationProcessor;

/**
 * SAX error handler that logs warnings, errors and fatal errors against the
 * {@link SleeAnnotationProcessor} logger.
 *
 * @author wozza
 */
class SaxErrorHandler implements ErrorHandler {

    @Override
    public void warning(SAXParseException exception) throws SAXException {
        log(exception);
    }

    @Override
    public void error(SAXParseException exception) throws SAXException {
        log(exception);
    }

    @Override
    public void fatalError(SAXParseException exception) throws SAXException {
        log(exception);
    }

    private void log(SAXParseException exception) {
        SleeAnnotationProcessor.log.warning(
          exception.getPublicId()
          + " "
          + exception.getSystemId()
          + " @"
          + exception.getLineNumber()
          + ":"
          + exception.getColumnNumber()
          + " "
          + exception.getMessage()
        );
    }
}
