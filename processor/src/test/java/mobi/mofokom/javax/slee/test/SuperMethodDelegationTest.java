package mobi.mofokom.javax.slee.test;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import org.junit.Test;

/**
 * Verifies that generated aspect method implementations delegate to
 * the superclass (super.name(...)) when the superclass chain declares
 * a matching method, and fall back to the no-op implementation
 * otherwise. See JoinpointSynthesizer.findSuperMethod.
 */
public class SuperMethodDelegationTest {

    private static final String SUPER_SBB = ""
      + "package demo;\n"
      + "import javax.slee.SbbContext;\n"
      + "import javax.slee.facilities.Tracer;\n"
      + "public abstract class SuperSbb {\n"
      + "  public Tracer getTracer() { return null; }\n"
      + "  public SbbContext getSbbContext() { return null; }\n"
      + "}\n";

    private static final String SUB_SBB = ""
      + "package demo;\n"
      + "import jakarta.annotation.Resource;\n"
      + "import javax.slee.SbbContext;\n"
      + "import javax.slee.facilities.Tracer;\n"
      + "import mobi.mofokom.javax.slee.annotation.Sbb;\n"
      + "@Sbb(name = \"SubSbb\", vendor = \"ISV1\", version = \"1.0\")\n"
      + "public abstract class SubSbb extends SuperSbb {\n"
      + "  @Resource(name = \"MyTracer\")\n"
      + "  public abstract Tracer getTracer();\n"
      + "  @Resource\n"
      + "  public abstract SbbContext getSbbContext();\n"
      + "  @Resource(name = \"NoSuchSuperMethodTracer\")\n"
      + "  public abstract Tracer noSuperTracer();\n"
      + "}\n";

    @Test
    public void delegatesToSuperMethodAndFallsBackOtherwise()
      throws Exception {
        final Path out = Files.createTempDirectory("super-delegation");
        final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull("no system java compiler", compiler);
        try (final StandardJavaFileManager fm =
          compiler.getStandardFileManager(null, null, StandardCharsets.UTF_8)) {
            final List<JavaFileObject> units = Arrays.asList(
              source("demo/SuperSbb.java", SUPER_SBB),
              source("demo/SubSbb.java", SUB_SBB)
            );
            final List<String> options = Arrays.asList(
              "-classpath", System.getProperty("java.class.path"),
              "-processorpath", System.getProperty("java.class.path"),
              "-processor", "mobi.mofokom.slee.SleeAnnotationProcessor",
              "-d", out.toString(),
              "-s", out.toString(),
              "-Anobinary=false",
              "-Anofail"
            );
            assertTrue(
              "annotation processing compilation failed",
              compiler.getTask(null, fm, null, options, null, units).call()
            );
        }

        final Path aspect = findAspect(out, "SubSbb");
        final String content = Files.readString(aspect);
        // superclass declares getTracer/getSbbContext - must delegate
        assertTrue(
          aspect + " does not delegate getTracer to super",
          content.contains("demo.SubSbb.getTracer(){return super.getTracer();}")
        );
        assertTrue(
          aspect + " does not delegate getSbbContext to super",
          content.contains("demo.SubSbb.getSbbContext(){return super.getSbbContext();}")
        );
        // superclass declares no matching method - no-op fallback
        assertTrue(
          aspect + " does not fall back for noSuperTracer",
          content.contains("demo.SubSbb.noSuperTracer(){return null;}")
        );
        assertFalse(
          aspect + " must not delegate noSuperTracer to super",
          content.contains("super.noSuperTracer")
        );
    }

    private static Path findAspect(Path dir, String name) throws Exception {
        try (final Stream<Path> paths = Files.walk(dir)) {
            return paths
              .filter(p -> p.getFileName().toString()
                .startsWith(name) && p.getFileName().toString().endsWith(".aj"))
              .findFirst()
              .orElseThrow(() -> new AssertionError(
                "no " + name + " aspect generated under " + dir));
        }
    }

    private static JavaFileObject source(String name, String content) {
        return new SimpleJavaFileObject(
          URI.create("string:///" + name),
          JavaFileObject.Kind.SOURCE
        ) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return content;
            }
        };
    }
}