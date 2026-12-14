//DONE: add xslt to generate annotations and scan for deployment descriptors.
//DONE: debug param system property
//TODO: allow @Resource on abstract methods - create field and return
//TODO: implement synchronization strategy
//DONE: call super.method(...) when the superclass declares a matching method - see JoinpointSynthesizer.findSuperMethod
//TODO: warn if alarm method does not return string
//TODO: aspect for sbb to implement all superinterfaces of sbblocalobject class
//TODO: support multiple services in multiple service.xml files
//TODO: use service-xml from deployable units located on classpath
package mobi.mofokom.slee;

import static java.util.stream.Collectors.joining;
import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toSet;
import static javax.lang.model.element.ElementKind.METHOD;
import static javax.lang.model.type.TypeKind.NONE;
import static mobi.mofokom.slee.AnnotationSupport.*;
import static mobi.mofokom.slee.CaseUtility.*;

import java.io.*;
import java.lang.reflect.Method;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.FieldPosition;
import java.text.MessageFormat;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.Map.Entry;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.LogManager;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.PrimitiveType;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.ElementKindVisitor6;
import javax.slee.SbbLocalObject;
import javax.tools.FileObject;
import javax.tools.StandardLocation;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMResult;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;
import mobi.mofokom.javax.slee.annotation.Collator;
import mobi.mofokom.javax.slee.annotation.ProfileCMPField;
import mobi.mofokom.javax.slee.annotation.ProfileSpec;
import mobi.mofokom.slee.visitor.ResourceNameVisitor;
import mobi.mofokom.slee.xml.CollectAndThrowErrorListener;
import mobi.mofokom.slee.xml.NodeListIterator;
import mobi.mofokom.slee.xml.TransformerSupport;
import mobi.mofokom.slee.xml.XmlSupport;
import mobi.mofokom.slee.aspect.DescriptorGenerator;
import mobi.mofokom.slee.aspect.JoinpointSynthesizer;
import mobi.mofokom.slee.aspect.OutputProcessor;
import mobi.mofokom.slee.visitor.ActivityContextVisitor;
import mobi.mofokom.slee.visitor.AttributeNamesVisitor;

import mobi.mofokom.slee.visitor.AttributeNamesVisitor;

import org.apache.xml.resolver.CatalogException;
import org.apache.xml.resolver.CatalogManager;
import org.apache.xml.resolver.tools.CatalogResolver;
import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.DocumentFragment;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.*;

/**
 *
 * @author wozza
 */
@SupportedSourceVersion(SourceVersion.RELEASE_6)
@SupportedOptions({"transformerFactoryClass", "nofail", "nobinary", "annGen", "quiet", "cache"})
@SupportedAnnotationTypes(
  {
      "javax.annotation.Resource",
      "jakarta.annotation.Resource",
      "mobi.mofokom.javax.slee.annotation.ActivityContextAttributeAlias",
      "mobi.mofokom.javax.slee.annotation.CMPField",
      "mobi.mofokom.javax.slee.annotation.ChildRelation",
      "mobi.mofokom.javax.slee.annotation.ClearAlarm",
      "mobi.mofokom.javax.slee.annotation.ConfigProperty",
      "mobi.mofokom.javax.slee.annotation.Collator",
      "mobi.mofokom.javax.slee.annotation.EnvEntry",
      "mobi.mofokom.javax.slee.annotation.EJBRef",
      "mobi.mofokom.javax.slee.annotation.LibraryRef",
      "mobi.mofokom.javax.slee.annotation.ProfileCMP",
      "mobi.mofokom.javax.slee.annotation.ProfileCMPField",
      "mobi.mofokom.javax.slee.annotation.ProfileSpec",
      //"mobi.mofokom.javax.slee.annotation.ProfileSpecCollator",
      "mobi.mofokom.javax.slee.annotation.ProfileSpecRef",
      "mobi.mofokom.javax.slee.annotation.RaiseAlarm",
      "mobi.mofokom.javax.slee.annotation.Reentrant",
      "mobi.mofokom.javax.slee.annotation.ResourceAdaptor",
      "mobi.mofokom.javax.slee.annotation.ResourceAdaptorTypeRef",
      "mobi.mofokom.javax.slee.annotation.ResourceAdaptorType",
      "mobi.mofokom.javax.slee.annotation.ResourceAdaptorTypeBinding",
      "mobi.mofokom.javax.slee.annotation.Rollback",
      "mobi.mofokom.javax.slee.annotation.Sbb",
      "mobi.mofokom.javax.slee.annotation.SbbActivityContextFactory",
      "mobi.mofokom.javax.slee.annotation.SbbRef",
      //"mobi.mofokom.javax.slee.annotation.SbbResourceAdaptorInterface",
      "mobi.mofokom.javax.slee.annotation.Service",
      "mobi.mofokom.javax.slee.annotation.SerivecConfigProperties",
      "mobi.mofokom.javax.slee.annotation.StaticQuery",
      "mobi.mofokom.javax.slee.annotation.UsageParameter",
      "mobi.mofokom.javax.slee.annotation.UsageParametersInterface",
      "mobi.mofokom.javax.slee.annotation.event.ActivityEndEventHandler",
      "mobi.mofokom.javax.slee.annotation.event.EventFiring",
      "mobi.mofokom.javax.slee.annotation.event.EventHandler",
      "mobi.mofokom.javax.slee.annotation.event.EventType",
      "mobi.mofokom.javax.slee.annotation.event.EventTypeRef",
      "mobi.mofokom.javax.slee.annotation.event.InitialEventSelect",
      "mobi.mofokom.javax.slee.annotation.event.InitialEventSelectorMethod",
      "mobi.mofokom.javax.slee.annotation.event.ProfileAddedEventHandler",
      "mobi.mofokom.javax.slee.annotation.event.ProfileRemovedEventHandler",
      "mobi.mofokom.javax.slee.annotation.event.ProfileUpdatedEventHandler",
      "mobi.mofokom.javax.slee.annotation.event.ServiceStartedEventHandler",
      "mobi.mofokom.javax.slee.annotation.event.TimerEventHandler",
      "org.mobicents.slee.annotations.ActivityContextAttributeAlias",
      "org.mobicents.slee.annotations.ActivityEndEventHandler",
      "org.mobicents.slee.annotations.CMPField",
      "org.mobicents.slee.annotations.ConfigPropertiesField",
      "org.mobicents.slee.annotations.ConfigProperty",
      "org.mobicents.slee.annotations.EventFiring",
      "org.mobicents.slee.annotations.EventHandler",
      "org.mobicents.slee.annotations.EventType",
      "org.mobicents.slee.annotations.EventTypeRef",
      "org.mobicents.slee.annotations.GetChildRelation",
      "org.mobicents.slee.annotations.GetProfileCMP",
      "org.mobicents.slee.annotations.InitialEventSelectorMethod",
      "org.mobicents.slee.annotations.LibraryRef",
      "org.mobicents.slee.annotations.ProfileAbstractClass",
      "org.mobicents.slee.annotations.ProfileAddedEventHandler",
      "org.mobicents.slee.annotations.ProfileCMPField",
      "org.mobicents.slee.annotations.ProfileContextExtField",
      "org.mobicents.slee.annotations.ProfileRemovedEventHandler",
      "org.mobicents.slee.annotations.ProfileSpecCollator",
      "org.mobicents.slee.annotations.ProfileSpec",
      "org.mobicents.slee.annotations.ProfileSpecRef",
      "org.mobicents.slee.annotations.ProfileUpdatedEventHandler",
      "org.mobicents.slee.annotations.Reentrant",
      "org.mobicents.slee.annotations.ResourceAdaptorContextField",
      "org.mobicents.slee.annotations.ResourceAdaptor",
      "org.mobicents.slee.annotations.ResourceAdaptorType",
      "org.mobicents.slee.annotations.ResourceAdaptorTypeRef",
      "org.mobicents.slee.annotations.SbbActivityContextFactory",
      "org.mobicents.slee.annotations.SbbContextExtField",
      "org.mobicents.slee.annotations.Sbb",
      "org.mobicents.slee.annotations.SbbRef",
      "org.mobicents.slee.annotations.SbbResourceAdaptorInterface",
      "org.mobicents.slee.annotations.ServiceConfigProperties",
      "org.mobicents.slee.annotations.Service",
      "org.mobicents.slee.annotations.ServiceStartedEventHandler",
      "org.mobicents.slee.annotations.TimerEventHandler",
      "org.mobicents.slee.annotations.TracerField",
      "org.mobicents.slee.annotations.UsageParameter",
      "org.mobicents.slee.annotations.UsageParametersInterface",}
)
public class SleeAnnotationProcessor extends AbstractProcessor {

    private org.w3c.dom.Element rootNode;
    private RoundEnvironment roundEnv;
    final XmlSupport xmlSupport = new XmlSupport(this);
    public static Logger log = Logger.getLogger(
      SleeAnnotationProcessor.class.getName()
    );
    Document doc;
    private Map<String, Set<String>> processedAnnotation;
    private Set<String> processedElement;
    private Map<String, String> options;
    private boolean ajCompile;
    private boolean debugOutput = true;
    private List<Name> roots;
    private boolean claimed;
    private boolean mixedMode = true;
    /** content-hash cache of generated aspects; disabled decisions when -Acache=false */
    private GeneratorCache generatorCache;

    public SleeAnnotationProcessor()
      throws IOException, CatalogException, ParserConfigurationException, ParserConfigurationException {
        LogManager.getLogManager().readConfiguration();
        Thread.currentThread().setContextClassLoader(
          this.getClass().getClassLoader()
        );
    }

    public void init() {
        processedAnnotation = new HashMap< String, Set<String>>();
        processedElement = new HashSet<String>();
        xmlSupport.init();
    }

    private void createDocument() throws ParserConfigurationException {
        doc = xmlSupport.createDocument();

        rootNode = doc.createElement("process");
        rootNode.setAttribute("generatedTime", new Date().toString());
        doc.appendChild(rootNode);
    }

    private void configureCatalogResolver()
      throws IOException, CatalogException {
        xmlSupport.configureCatalogResolver();
    }

    @Override
    public synchronized void init(ProcessingEnvironment processingEnv) {
        super.init(processingEnv);
        options = processingEnv.getOptions();
        final String quietOption = options.get("quiet");
        if ((quietOption != null && !"false".equalsIgnoreCase(quietOption))
          || Boolean.getBoolean("quiet")) {
            // -Aquiet (or -Dquiet=true): only warnings and errors are logged;
            // -Aquiet=false keeps the default logging
            quietLogging();
        }
        if (options.containsKey("mixed")) {
            this.mixedMode = Boolean.valueOf(options.get("mixed"));
        }
        final String cacheOption = options.get("cache");
        final String cacheProperty = System.getProperty("cache");
        final boolean cacheDisabled =
          (cacheOption != null && "false".equalsIgnoreCase(cacheOption))
          || (cacheProperty != null && "false".equalsIgnoreCase(cacheProperty));
        generatorCache = GeneratorCache.builder()
          .filer(getFiler(), GeneratorCache.INDEX_NAME)
          .toolchain(toolchainFingerprint())
          .build();
        if (cacheDisabled) {
            // -Acache=false (or -Dcache=false): keep the index file up
            // to date, but regenerate everything every build
            generatorCache.disable();
            log.info("cache disabled by option - all aspects regenerate every build");
        }
        log.info(
          this.getClass().getName()
          + " processing options: "
          + options.keySet().toString()
        );
    }

    /**
     * Quiesce all java.util.logging output: the root logger and its
     * handlers, plus every logger already configured (e.g. by
     * logging.properties). Loggers created later inherit WARNING from
     * the root logger, so this covers the whole JVM-wide JUL tree.
     */
    static void quietLogging() {
        final Logger root = Logger.getLogger("");
        root.setLevel(Level.WARNING);
        for (final java.util.logging.Handler handler : root.getHandlers()) {
            handler.setLevel(Level.WARNING);
        }
        final LogManager lm = LogManager.getLogManager();
        for (final String name : lm.getLoggerNames()) {
            lm.getLogger(name).setLevel(Level.WARNING);
        }
    }

    @Override
    public boolean process(
      Set<? extends TypeElement> annotations,
      RoundEnvironment roundEnv
    ) {
        log.fine("process, over: " + roundEnv.processingOver());
        this.roundEnv = roundEnv;

        if (options.containsKey("skip")) {
            log.warning("skipping because skip option");
            return false;
        }

        if (options.containsKey("eclipselink.canonicalmodel.use_static_factory")) {
            log.warning("skipping because eclipselink option");
            return false;
        }

        Instant then = Instant.now();
        claimed = false;

        try {
            if (!roundEnv.processingOver()) {
                claimed = step1AnnotationsToXml(annotations, roundEnv);
                log.fine("claimed: " + claimed);
            } else {
                if (!roots.isEmpty()) {
                    descriptorSupport.processExistingDescriptors(roundEnv);
                    return step2XmlToAspectAj(annotations, roundEnv);
                }
            }
        } catch (Throwable t) {
            log.log(Level.SEVERE, t.getMessage(), t);
            t.printStackTrace();

            if (!options.containsKey("nofail")) {
                throw new RuntimeException(t);
            }
        } finally {
            log.fine(
              "Finished "
              + Duration.between(then, Instant.now()).toMillis()
              + "ms."
            );
        }
        return true;
    }

    /**
     * Step 2: xml + xslt -&gt; aspect.aj / descriptor files.
     */
    public boolean step2XmlToAspectAj(
      Set<? extends TypeElement> annotations,
      RoundEnvironment roundEnv
    ) throws Exception {
        // the cache-derived set is the authority for the aspect gating
        // in doSplitAspects; every fqn when the cache is disabled
        generatorCache.syncChanged();
        if (generatorCache.canSkipGeneration()) {
            // every annotated source is byte-identical to the cached
            // fingerprint - the existing .aj aspects still match
            log.info(
              "no annotated sources changed since the last generation - skipping ("
              + generatorCache.size()
              + " cached, -Acache=false to force)"
            );
            return true;
        }
        if (!transformAnnotationsXml()) {
            return false;
        }

        descriptorGenerator.generateDescriptors();
        processOutput(doc, "aspect/aspect.xslt", "SleeAnnotationsAspect.aj", "");

        if (options.containsKey("addInterfaces")) {
            //AddInterfaces.addInterfaces(roundEnv);
        }
        /**
            if (options.containsKey("injectResource")) {
                ajCompile = true;
                runAjcCompiler();
            }
         **/
        // only persist the cache after a successful generation run
        generatorCache.commit();
        return true;
    }

    /**
     * Fingerprint of the generation toolchain: the sha256 of the
     * processor jar bytes (when available) plus the sorted processor
     * options, excluding "quiet" which only affects logging. A
     * mismatch discards the cache so everything regenerates.
     */
    private String toolchainFingerprint() {
        final StringBuilder sb = new StringBuilder();
        try {
            final URL location = getClass()
              .getProtectionDomain()
              .getCodeSource()
              .getLocation();
            final Path p = Paths.get(location.toURI());
            if (Files.isRegularFile(p)) {
                sb.append(GeneratorCache.sha256Hex(Files.readAllBytes(p)));
            } else {
                sb.append(location);
            }
        } catch (Exception ex) {
            sb.append(getClass().getProtectionDomain().getCodeSource().getLocation());
        }
        if (options != null) {
            options.keySet()
              .stream()
              .filter(k -> !"quiet".equals(k))
              .sorted()
              .forEach(k -> sb.append('\n').append(k).append('=').append(options.get(k)));
        }
        return sb.toString();
    }

    /**
     * Tracks the content fingerprint of the source file holding an
     * annotated element, recording it as changed when the hash differs
     * from the index or the source cannot be read. Elements compiled
     * from classes only (no source file) are never recorded.
     */
    private void trackSourceHash(Element e2) {
        if (generatorCache == null) {
            return;
        }
        // class-level annotations sit directly on the TypeElement;
        // member annotations are owned by their enclosing class
        final Element owner = e2 instanceof TypeElement
          ? e2
          : e2.getEnclosingElement();
        if (!(owner instanceof TypeElement)) {
            return;
        }
        final String fqn = ((TypeElement) owner).getQualifiedName().toString();
        if (generatorCache.getAnnotatedHashes().containsKey(fqn)) {
            // already fingerprinted for this build
            return;
        }
        String hash = null;
        long size = 0;
        long mtime = 0;
        try {
            final FileObject source = processingEnv
              .getElementUtils()
              .getFileObjectOf(owner);
            if (source != null) {
                final Path src = Paths.get(source.toUri());
                if (Files.isRegularFile(src)) {
                    size = Files.size(src);
                    mtime = Files.getLastModifiedTime(src).toMillis();
                    if (generatorCache.unchanged(fqn, size, mtime)) {
                        // size + mtime match the index - trust it, skip reading
                        hash = generatorCache.storedHash(fqn);
                    } else {
                        hash = GeneratorCache.sha256Hex(Files.readAllBytes(src));
                    }
                }
            }
        } catch (Exception ex) {
            log.fine("could not fingerprint source of " + fqn + ": " + ex);
            hash = null;
        }
        generatorCache.track(fqn, hash, size, mtime);
    }

    /**
     * Step 2a: transform the generated annotations DOM through
     * annotations.xslt into the generated annotations.xml resource.
     */
    private boolean transformAnnotationsXml() throws Exception {
        this.configureTransformer(options.get("transformerFactoryClass"));
        return processOutput(
          doc,
          "annotations.xslt",
          "annotations.xml",
          ""
        );
    }

    /**
     * Step 1: annotations -&gt; xml.
     */
    public boolean step1AnnotationsToXml(
      Set<? extends TypeElement> annotations,
      RoundEnvironment roundEnv
    ) throws Exception {

        if (!preGenerateAnnotations(annotations, roundEnv)) {
            return false;
        }

        return processAnnotatedElements(annotations, roundEnv);
    }

    /**
     * Pre phase: validates the round, collects the root elements to
     * process and prepares the document / catalog resolver.
     * Returns false when there is nothing to do.
     */
    private boolean preGenerateAnnotations(
      Set<? extends TypeElement> annotations,
      RoundEnvironment roundEnv
    ) throws Exception {
        if (annotations.isEmpty()) {
            log.fine("nothing to do");
            return false;
        }

        if (options.containsKey("skip")) {
            log.warning("skipping because skip option");
            return false;
        }

        if (options.containsKey("eclipselink.canonicalmodel.use_static_factory")) {
            log.warning("skipping because eclipselink option");
            return false;
        }

        collectRoots(annotations, roundEnv);

        if (roots.isEmpty()) {
            log.fine("nothing to do");
            return false;
        }

        log.fine("root elements :" + roots.toString());
        this.init();

        this.configureCatalogResolver();
        this.createDocument();

        return true;
    }

    /**
     * Collects the simple names of root elements that are up to date
     * relative to the previously generated annotations.xml output.
     */
    private void collectRoots(
      Set<? extends TypeElement> annotations,
      RoundEnvironment roundEnv
    ) {
        try {
            FileObject annOutput = processingEnv.getFiler()
              .getResource(
                StandardLocation.SOURCE_OUTPUT,
                "",
                "annotations.xml");
            final Path outputUri = Paths.get(annOutput.toUri());

            roots = roundEnv.getRootElements()
              .stream()
              .filter(e -> {
                  try {
                      var sourceUri = Paths.get(processingEnv.getElementUtils()
                        .getFileObjectOf((TypeElement) e).toUri());
                      log.fine(sourceUri + " " + outputUri);

                      return !(Files.getLastModifiedTime(sourceUri)
                        .compareTo(Files.getLastModifiedTime(outputUri)) > 0);
                  } catch (IOException ex) {
                      log.severe(e.toString() + " " + ex.getMessage());
                      return true;
                  }
              })
              .map(r -> r.getSimpleName())
              .collect(toList());
        } catch (Exception x) {
            roots = roundEnv.getRootElements()
              .stream()
              .map(r -> r.getSimpleName())
              .collect(toList());
        }
    }

    /**
     * Process phase: builds the annotation DOM nodes for every
     * annotated element. Returns true when any output was produced.
     */
    private boolean processAnnotatedElements(
      Set<? extends TypeElement> annotations,
      RoundEnvironment roundEnv
    ) throws Exception {
        boolean hasStuff = false;
        for (TypeElement e : annotations) {
            Set<? extends Element> elements = roundEnv.getElementsAnnotatedWith(
              e
            );
            for (Element e2 : elements) {
                trackSourceHash(e2);
                if (processed(e2)) {
                    continue;
                }
                List<? extends AnnotationMirror> annotationMirrors
                  = super.processingEnv
                    .getElementUtils()
                    .getAllAnnotationMirrors(e2);
                hasStuff = true;
                Node elementNode = rootNode.appendChild(
          annotationSupport.createNode(e2)
        );
                for (AnnotationMirror a : annotationMirrors) {
                    if (processed(e2, a)) {
                        continue;
                    }
                    annotationSupport.processAnnotationMirror(e2, a, elementNode);
                }
            }
        }

        return hasStuff;
    }

    public final AnnotationSupport annotationSupport
      = new AnnotationSupport(this);

    public final JoinpointSynthesizer joinpointSynthesizer
      = new JoinpointSynthesizer(this);

    private final OutputProcessor outputProcessor = new OutputProcessor(this);

    private final DescriptorSupport descriptorSupport = new DescriptorSupport(this);

    private final TransformerSupport transformerSupport
      = new TransformerSupport(this, xmlSupport);

    private final DescriptorGenerator descriptorGenerator
      = new DescriptorGenerator(this);

    public Document getDoc() {
        return doc;
    }

    public org.w3c.dom.Element getRootNode() {
        return rootNode;
    }

    public RoundEnvironment getRoundEnv() {
        return roundEnv;
    }

    public XmlSupport getXmlSupport() {
        return xmlSupport;
    }

    public Map<String, String> getOptions() {
        return options;
    }

    /** the generation cache - its decisions force full regen when -Acache=false */
    public GeneratorCache getGeneratorCache() {
        return generatorCache;
    }

    /** fqns of annotated classes whose sources changed since the last generation */
    public Set<String> getChangedFqns() {
        return generatorCache.getChangedFqns();
    }

    /** fqn of every annotated owner class -> source content hash (values may be null) */
    public Map<String, String> getAnnotatedHashes() {
        return generatorCache.getAnnotatedHashes();
    }

    public boolean processOutput(
      Document doc,
      String transformFile,
      String fileName,
      String filePath
    )
      throws InstantiationException, IllegalAccessException, ClassNotFoundException, IOException, ParserConfigurationException, SAXException, TransformerException {
        return outputProcessor.processOutput(
          doc,
          transformFile,
          fileName,
          filePath
        );
    }

    public static final int RESULT_BUFFER_SIZE = 500000;

    public void configureTransformer(String transformerFactoryClass) {
        transformerSupport.configureTransformer(transformerFactoryClass);
    }

    public Transformer doTransform(
      Source source,
      String transformFile,
      Result result,
      String publicId,
      String systemId
    ) throws TransformerException {
        return transformerSupport.transform(
          source,
          transformFile,
          result,
          publicId,
          systemId
        );
    }

    private boolean processed(Element e2, AnnotationMirror a) {
        if (processedAnnotation.containsKey(
          e2.getEnclosingElement().toString() + e2.toString()
        )) {
            if (processedAnnotation
              .get(e2.getEnclosingElement().toString() + e2.toString())
              .contains(a.getAnnotationType().toString())) {
                return true;
            } else {
                processedAnnotation
                  .get(e2.getEnclosingElement().toString() + e2.toString())
                  .add(a.getAnnotationType().toString());
            }
        } else {
            processedAnnotation.put(
              e2.getEnclosingElement().toString() + e2.toString(),
              new HashSet<String>()
            );
        }
        return false;
    }

    private boolean processed(Element e2) {
        if (processedElement.contains(
          e2.getEnclosingElement().toString() + e2.toString()
        )) {
            return true;
        }
        processedElement.add(
          e2.getEnclosingElement().toString() + e2.toString()
        );
        return false;
    }

    public org.w3c.dom.Node parse(
      String query,
      List<String> attributes,
      int iiii,
      List<String> parameters
    ) throws Exception {
        return xmlSupport.parse(query, attributes, iiii, parameters);
    }

    void getResourceName(
      org.w3c.dom.Element node,
      AnnotationMirror a,
      Element e2
    ) {
        a.getElementValues();

        e2.accept(new ResourceNameVisitor(), node);
    }

    private void runAjcCompiler() {
        /*
         * Filer filer = super.processingEnv.getFiler();
         * String pi = "notused.package-info";
         * JavaFileObject testFile = filer.createClassFile(pi);
         * File baseDir = new File(testFile.toUri().getPath());
         * baseDir = baseDir.getParentFile().getParentFile();
         * logger.info(Arrays.toString(baseDir.list()));
         * testFile.delete();
         *
         * AjcCompiler ajcCompiler = new AjcCompiler();
         * ajcCompiler.setOutputDirectory(baseDir);
         * ajcCompiler.setBasedir(baseDir);
         * switch (this.processingEnv.getSourceVersion()) {
         * case RELEASE_3:
         * ajcCompiler.setSource("1.3");
         * break;
         * case RELEASE_4:
         * ajcCompiler.setSource("1.4");
         * break;
         * case RELEASE_5:
         * ajcCompiler.setSource("1.5");
         * break;
         * case RELEASE_6:
         * ajcCompiler.setSource("1.6");
         * break;
         * default:
         * ajcCompiler.setSource("1.5");
         *
         * }
         *
         * //ajcCompiler.setWeaveDirectories(new String[]{baseDir.toString()});
         * ajcCompiler.setVerbose(true);
         * ajcCompiler.setForceAjcCompile(true);
         * ajcCompiler.setIncludes(aspects.toArray(new String[aspects.size()]));
         *
         * String cp = "";
         * for (URL u : ((URLClassLoader) this.getClass().getClassLoader()).getURLs()) {
         * cp += u.getPath();
         * cp += File.pathSeparatorChar;
         * }
         *
         * for (URL u : ((URLClassLoader) ClassLoader.getSystemClassLoader()).getURLs()) {
         * cp += u.getPath();
         * cp += File.pathSeparatorChar;
         * }
         * cp += System.getProperty("sun.boot.class.path");
         * cp += File.pathSeparatorChar;
         * cp += baseDir.toString();
         *
         * ajcCompiler.setBootClassPath(cp);
         * ajcCompiler.execute();
         *
         */
    }

    public ProcessingEnvironment getProcessingEnv() {
        return processingEnv;
    }

    public Filer getFiler() {
        return super.processingEnv.getFiler();
    }

    private Optional<? extends Element> getElement(String name, Element e) {
        return e
          .getEnclosedElements()
          .stream()
          .filter(e2 -> name.equals(e2.getSimpleName()))
          .findFirst();
    }

    TypeElement getTypeElement(String name) {
        return super.processingEnv.getElementUtils().getTypeElement(name);
    }

    Optional<String> getElementValue(AnnotationMirror a, String name) {
        return a
          .getElementValues()
          .entrySet()
          .stream()
          .filter(e -> name.equals(e.getKey().getSimpleName().toString()))
          .map(e -> e.getValue().getValue().toString())
          .findFirst();
    }

}
