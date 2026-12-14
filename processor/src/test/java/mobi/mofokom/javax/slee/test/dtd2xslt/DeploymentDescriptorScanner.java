package mobi.mofokom.javax.slee.test.dtd2xslt;

import mobi.mofokom.slee.SleeAnnotationProcessor;
import org.junit.Test;

public class DeploymentDescriptorScanner {


    @Test
    public void main() throws Exception {
        new SleeAnnotationProcessor().processExistingDescriptors(null);
    }

}