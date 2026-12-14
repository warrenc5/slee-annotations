Provides a specification of java based annotations to generate deployment descriptors for the JAIN SLEE JSR240.

Using annotations rapidly speeds up development times of JAIN SLEE resource adaptors and services. They can be supported by the JAIN SLEE container explicitly or you can use a post processor to generate the deployment descriptors.

In this technical article I will show you how to use the annotations and compile your project using the Mofokom standalone annotation processor to generate deployment descriptor.

Later I will show you how to use the AspectJ compiler to modify your compiled classes to get member field injection of contexts, jndi, env entries, config properties, child relations and annotation based alarm raising and clearing and transaction rolback.

## Processor architecture

The annotation processor (`processor` module) processes annotations in two steps:

1. **annotations -> xml** - `SleeAnnotationProcessor` walks the annotated elements, building an in-memory DOM of the SLEE deployment descriptor information (`annotations.xml`)
2. **xml + xslt -> aspect .aj files** - the DOM is transformed via the bundled aj xslt templates to generate the AspectJ aspects and META-INF deployment descriptors

The processing logic is split across cohesive top level classes:

- `SleeAnnotationProcessor` - the `javax.annotation.processing.Processor` entry point, orchestrating the pipeline
- `AnnotationSupport` - annotation name constants and annotation mirror -> DOM node building (`createNode`, EnvEntry/CMPField/ProfileSpec/StaticQuery processing, usage parameters)
- `SleeTypeResolver` - resolves the annotated element's base type for joinpoint generation
- `GeneratorCache` - content-hash index of generated aspects so unchanged sources are not regenerated (see below)
- `DescriptorSupport` - processes pre-existing META-INF SLEE descriptors found on the classpath, mapping DTD system ids to the bundled xslt templates
- `CaseUtility` - string case helpers (camel case, kebab case, sentence case)
- `aspect` package - `JoinpointSynthesizer` (missing interfaces/methods joinpoints), `OutputProcessor` (transform output and aspect splitting, gated on the generator cache), `DescriptorGenerator` (deployment descriptor xml generation)
- `visitor` package - `javax.lang.model` element visitors used to inspect annotated types
- `xml` package - `XmlSupport`, `TransformerSupport`, catalog resolver, sax error handling and DOM helpers

### Generation cache

Rebuilding a project whose annotated sources have not changed no longer
regenerates the per-class `.aj` aspects. `GeneratorCache` keeps a java
`Properties` index - stored through the processing `Filer`, so it lives
and dies with the generated sources - holding:

- a **toolchain fingerprint**: sha256 of the processor jar bytes plus the
  sorted processor options (excluding `quiet`). A mismatch (new processor
  jar or different options) discards the index and everything regenerates.
- per annotated class fqn: the **sha256 of its source file**, its **size
  and mtime** (a cheap pre-check that avoids re-reading unchanged files)
  and the **path of its generated `.aj`**.

The decision flow per build:

1. step 1 fingerprints each annotated owner class via `track()` - the
   loaded index is not touched here, so decisions always compare current
   sources against the *previous* build's fingerprints
2. step 2 calls `syncChanged()`; when nothing changed and nothing was
   removed the whole generation step is skipped ("no annotated sources
   changed ... skipping")
3. after a successful generation run `commit()` merges the new
   fingerprints into the index, prunes the `.aj` files of deleted sources
   and saves

The cache is **enabled by default**; `-Acache=false` (or `-Dcache=false`)
still writes the index but regenerates everything on every build. The
index location is logged at INFO, e.g.
`target/generated-sources/aspectj-maven-plugin/slee-generator-index.properties`.

### Processor options

| Option | Effect |
| --- | --- |
| `-Acache=false` / `-Dcache=false` | regenerate all aspects every build; the index file is still kept fresh |
| `-Aquiet` / `-Dquiet=true` | quiesce the whole JUL tree (root logger, its handlers and every configured logger) to WARNING |
| `-Anofail` | log processing errors instead of failing the build |
| `-Anobinary` | do not process annotations found only on compiled classes |
| `-Adebug` | extra output for the generated aspects |
| `-Askip` | bypass annotation processing entirely |
| `-Amixed` | mixed mode DOM/aspect generation (default true) |
| `-AannGen` | reverse round trip: descriptors -> annotated java sources |
| `-AtransformerFactoryClass` | override the JAXP TransformerFactory used for the xslt steps |

The examples module exposes the common ones as maven properties:
`slee.annotation.cache`, `slee.annotation.quiet`, `slee.annotation.no-binary`.

### Developer notes

- **JDK 25 is required** to build the processor: `trackSourceHash` uses
  the JDK 25 `Elements.getFileObjectOf` default method.
- Build the processor and examples with:
  `JAVA_HOME=<jdk25> mvn -o install -DskipTests -pl processor` then
  `mvn -o compile -pl examples` (the examples build is the functional test
  case - the second build should log the cache skip).
- The processor test sources are **not compiled by maven** (testCompile
  is skipped in the pom). Run them manually:
  `javac -proc:none -cp <junit+hamcrest+processor/target/classes>` - the
  `-proc:none` flag is required or the ServiceLoader picks up the processor
  itself and fails - then
  `java org.junit.runner.JUnitCore mobi.mofokom.javax.slee.test.GeneratorCacheTest`.
- The main compile runs through the AspectJ/ECJ toolchain, which has been
  seen to emit `Unresolved compilation problem` error stubs while still
  reporting BUILD SUCCESS. When something behaves impossibly, compile the
  sources with plain `javac` to check for real errors.

### Reverse round trip: descriptors -> annotated java sources

When the processor scans pre-existing deployment descriptors on the classpath (`META-INF/*.xml`), it can generate annotated java source files for each descriptor entity - closing the loop so a deployed descriptor can be turned back into annotated types. Enable it with the `annGen` processor option (or the `-DannGen=true` system property):

```
-AannGen=...
```

One `.java` file is generated per entity into `target/generated-sources/annotations-ann/<package>/<SimpleName>.java`, using the xslt templates in the processor's `ann` resources (`ann/*-ann.xslt`). The package is derived from the fully qualified class name in the descriptor where available (e.g. `event-class-name`, `sbb-abstract-class-name`), otherwise the generated file lands in the default package with a TODO comment.

First step is to add the correct dependencies and plugins to your maven project and configure your container.

 
<dependency>
    <groupId>javax.slee</groupId>
    <artifactId>jain-slee-annotations</artifactId>
    <version>1.0</version>
</dependency>
<dependency>
    <groupId>mofokom</groupId>
    <artifactId>slee-annotation-processor</artifactId>
    <version>1.0</version>
</dependency>

...
<repositories>
  <repository>
      <id>mofokom-public</id>
      <name>mofokom-public</name>
      <url>http://www.mofokom.mobi/maven/releases-public</url>
  </repository>
</repositories>

Then include the generated deployment descriptors to the projects target classes directory.

<build>
    <resources>
        <resource>
            <filtering>true</filtering>
                <directory>${basedir}/target/generated-sources/annotations</directory>
         </resource>
    <resource>
        <filtering>true</filtering>
            <directory>${basedir}/src/main/resources</directory>
    </resource>
</resources>

The plugin is just the standard maven compiler plugin which executes the Javac annotation processor. Note that this one uses the xalan xslt libraries to avoid problems with different versions of java and xml apis.

 
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <version>2.3.2</version>
    <executions>
        <execution>
            <id>generate</id>
            <phase>generate-resources</phase>
            <goals>
                <goal>compile</goal> 
            </goals>
        </execution>
    </executions>
    <configuration>
        <source>1.6</source>
        <target>1.6</target>
        <verbose>true</verbose>
        <annotationProcessors>
            <annotationProcessor>mofokom.slee.SLEEAnnotationProcessor</annotationProcessor>
        </annotationProcessors>
    </configuration>
</plugin>

Then we can get to coding with annotations for example to create a JAIN SLEE event type.

 @EventType(name=ExampleEvent.EVENT_TYPE_NAME,
 vendor=ExampleEvent.EVENT_TYPE_VENDOR,
 version=ExampleEvent.EVENT_TYPE_VERSION,
 libraryRefs={@LibraryRef(name="ExampleLibrary",vendor="ISV1",version="1.0"),   @LibraryRef(name="ExampleLibrary2",vendor="ISV1",version="1.0")}) 
 public class ExampleEvent {

And to have a sbb which will handle the event

 @Service(name = "CompleteExampleService", vendor = "ISV1", version = "1.0", rootSbb = CompleteExampleAnnotatedSbb.class)
 @Reentrant
 @Sbb(id = "mysbb", name = "CompleteExampleAnnotatedSbb", vendor = "ISV1", version = "1.0",
 localInterface = ExampleSbbLocalObject.class,
 activityContextInterface = ExampleSbbActivityContextInterface.class,
 sbbRefs = {
 @SbbRef(name = "SimpleExampleAnnotatedSbb", vendor = "ISV1", version = "1.0", alias = "SimpleSbb")},
 SecurityPermissions = Sbb.ALL_PERMISSIONS)
 public abstract class CompleteExampleAnnotatedSbb implements javax.slee.Sbb {

It could be handled by an initial event selector method.

 @InitialEventSelectorMethod({
 @EventTypeRef(name = ExampleEvent.EVENT_TYPE_NAME,
 vendor = ExampleEvent.EVENT_TYPE_VENDOR,
 version = ExampleEvent.EVENT_TYPE_VERSION)}) 
 public InitialEventSelector ies(InitialEventSelector ies) {
    return ies;
 }

or a standard event handler method

 @EventHandler(initialEvent = true, eventType =
 @EventTypeRef(name = ExampleEvent.EVENT_TYPE_NAME,
 vendor = ExampleEvent.EVENT_TYPE_VENDOR,
 version = ExampleEvent.EVENT_TYPE_VERSION)) 
 public void onExampleEvent(ExampleEvent event,
 ActivityContextInterface aci) {

Once you compile inspect the plugins output in

 target/generated-sources/annotations/META-INF/event-jar.xml

and

 target/generated-sources/annotations/META-INF/sbb-jar.xml

Notice how each element has an id as per xml spec. This is for container specific references or further processing.

-

Now to go one step further “inject” fields (well it's really only compile time weaving) into your SLEE component use the standard @javax.Resource annotation.

Depending on the container you are using you need to add the aspectj-rt to the mobicents - copy the aspectj-rt-1.7.jar into the server/default/mobicents/lib directory

opencloud - copy the aspectj-rt-1.7.jar into the RhinoSDK/lib/ext

For example you can now inject some SLEE particles

 @Resource(name = "Sbb Tracer")
 private Tracer tracer;

Or inject other JNDI resources

 @Resource
 private SbbContext sbbContext;
 @Resource(name = "ExampleAnnotatedResourceAdaptor Entity Link")
 private ExampleResourceAdaptorSbbInterface raSbbInterface;
 @Resource(mappedName = "slee/resources/http/activitycontextinterfacefactory")
 private ExampleActivityContextInterfaceFactory activityContextInterfaceFactory;
 @Resource
 private InitialContext context;

Then compile with the AspectJ plugin in your maven pom.

 
<plugin>
    <groupId>org.codehaus.mojo</groupId>
    <artifactId>aspectj-maven-plugin</artifactId>
    <version>1.4</version>
    <configuration>
        <forceAjcCompile>true</forceAjcCompile>
        <source>1.6</source>
        <target>1.6</target>
        <showWeaveInfo>true</showWeaveInfo>
        <verbose>true</verbose>
        <aspectDirectory>target/generated-sources/annotations</aspectDirectory>
        <!--skip>true</skip-->
        <XnoInline>true</XnoInline>
        <Xreweavable>true</Xreweavable>
        <!--addSafePrefix>true</addSafePrefix-->
    </configuration>
    <executions>
        <execution>
            <phase>compile</phase>
            <goals>
                <goal>compile</goal>
            </goals>
        </execution>
    </executions>
</plugin>

Inspect the generated aspects to see what code modifications were made to your classes.

 ./examples/target/generated-sources/annotations/ExampleAnnotatedResourceAdaptor$SleeAnnotationsAspect.aj

 ./examples/target/generated-sources/annotations/SimpleExampleAnnotatedSbb$SleeAnnotationsAspect.aj

 ./examples/target/generated-sources/annotations/CompleteExampleAnnotatedSbb$SleeAnnotationsAspect.aj

 ./examples/target/generated-sources/annotations/CompleteExampleAnnotatedProfile$SleeAnnotationsAspect.aj

-

For further documentation see the following.

http://java.net/projects/slee-annotations

sources are available here

https://svn.java.net/svn/slee-annotations~jain-slee-annotations-svn

mailto:commits@slee-annotations.java.net

mailto:jain-slee-annotations@slee-annotations.java.net

Maven artifacts i.e sources,binaries, javadoc hosted here

http://mofokom.mobi/site/jain-slee-annotations

Mofokom slee annotation processor is here

http://www.mofokom.mobi/artifactory/releases-public/mofokom/slee-annotation-processor/1.0/

Full example source code (initially from mobicents project) utilizing all known annotations and injections - please report bugs with this test case.

http://www.mofokom.mobi/artifactory/snapshots-public/org/mobicents/servers/jainslee/api/jain-slee-11-ext/1.0.0-SNAPSHOT/
