package mobi.mofokom.javax.slee.test.dtd2xslt;

import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;
import org.junit.Test;
import mobi.mofokom.slee.DescriptorSupport;
import mobi.mofokom.slee.SleeAnnotationProcessor;

/**
 * Scans the deployment descriptors on the test classpath
 * (META-INF/sbb-jar.xml) with the "annGen" option enabled and verifies
 * that annotated java source files are generated for the descriptor
 * entities.
 */
public class AnnotatedSourceGenerationTest {

    @Test
    public void generatesAnnotatedSbbSourceFromDescriptor() throws Exception {
        System.setProperty("annGen", "true");
        try {
            final SleeAnnotationProcessor processor = new SleeAnnotationProcessor();
            processor.init();
            new DescriptorSupport(processor).processExistingDescriptors(null);
        } finally {
            System.clearProperty("annGen");
        }
        final File generated = new File(
          "target/generated-sources/annotations-ann/mobi/mofokom/javax/slee/annotations/examples/sbb/SimpleExampleAnnotatedSbb.java"
        );
        assertTrue(generated + " not generated", generated.exists());
        final String source = Files.readString(generated.toPath());
        assertTrue(source.contains("package mobi.mofokom.javax.slee.annotations.examples.sbb;"));
        assertTrue(source.contains("@Sbb(name=\"SimpleExampleAnnotatedSbb\""));
        assertTrue(source.contains("public interface SimpleExampleAnnotatedSbb {"));
    }

    /**
     * The same scan with the richer fixtures from src/test/resources/unused
     * placed on the classpath - covers the event, profile-spec, resource
     * adaptor and resource adaptor type stylesheets.
     */
    @Test
    public void generatesAnnotatedSourcesForAllDescriptorTypes() throws Exception {
        final Path fixtureDir = Paths.get("target/anngen-fixtures/META-INF");
        try (final Stream<Path> unused = Files.list(Paths.get("src/test/resources/unused/META-INF"))) {
            fixtureDir.toFile().mkdirs();
            unused.forEach(p -> {
                try {
                    Files.copy(p, fixtureDir.resolve(p.getFileName()),
                      java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        }
        System.setProperty("annGen", "true");
        final ClassLoader original = Thread.currentThread().getContextClassLoader();
        try {
            final SleeAnnotationProcessor processor = new SleeAnnotationProcessor();
            processor.init();
            // DescriptorSupport resolves descriptors via the context
            // classloader - the processor constructor replaces it, so put
            // the fixture dir back on top.
            Thread.currentThread().setContextClassLoader(
              new java.net.URLClassLoader(
                new java.net.URL[]{fixtureDir.getParent().toUri().toURL()},
                original
              )
            );
            new DescriptorSupport(processor).processExistingDescriptors(null);
        } finally {
            System.clearProperty("annGen");
            Thread.currentThread().setContextClassLoader(original);
        }
        final Path ann = Paths.get("target/generated-sources/annotations-ann");
        assertContains(ann.resolve("org/mobicents/slee/annotations/examples/event/ExampleEvent.java"),
          "package org.mobicents.slee.annotations.examples.event;");
        assertContains(ann.resolve("org/mobicents/slee/annotations/examples/event/ExampleEvent.java"),
          "@EventType(name=\"ExampleEvent\", vendor=\"javax.slee\", version=\"1.0\"");
        assertContains(ann.resolve("org/mobicents/slee/annotations/examples/profile/CompleteExampleAnnotatedProfile.java"),
          "@ProfileSpec(name=\"CompleteExampleAnnotatedProfile\"");
        assertContains(ann.resolve("org/mobicents/slee/annotations/examples/resource/ExampleAnnotatedResourceAdaptor.java"),
          "@ResourceAdaptor(name=\"ExampleAnnotatedResourceAdaptor\"");
        assertContains(ann.resolve("org/mobicents/slee/annotations/examples/resource/ExampleAnnotatedResourceAdaptor.java"),
          "typeRefs={@ResourceAdaptorTypeRef(name=\"ExampleAnnotatedResourceAdaptorType\"");
        assertContains(ann.resolve("org/mobicents/slee/annotations/examples/resource/ExampleAnnotatedResourceAdaptorType.java"),
          "@ResourceAdaptorType(name=\"ExampleAnnotatedResourceAdaptorType\"");
    }

    private static void assertContains(Path file, String fragment) throws Exception {
        assertTrue(file + " not generated", Files.exists(file));
        assertTrue(file + " does not contain " + fragment,
          Files.readString(file).contains(fragment));
    }
}