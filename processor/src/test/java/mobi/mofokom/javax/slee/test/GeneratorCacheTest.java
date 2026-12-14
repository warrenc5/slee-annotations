package mobi.mofokom.javax.slee.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import mobi.mofokom.slee.GeneratorCache;

/**
 * Unit tests for the generated-source content-hash cache that gates
 * .aj aspect regeneration on unchanged annotated sources.
 *
 * @author wozza
 */
public class GeneratorCacheTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private Path indexFile;

    @Before
    public void setUp() throws Exception {
        indexFile = tmp.newFile("generator-index.properties").toPath();
        Files.delete(indexFile);
    }

    private GeneratorCache cache(String toolchain) {
        return GeneratorCache.builder()
          .indexFile(indexFile)
          .toolchain(toolchain)
          .build();
    }

    @Test
    public void emptyIndexMarksEverythingChanged() throws Exception {
        final GeneratorCache c = cache("tc1");
        final Map<String, String> current = new HashMap<>();
        current.put("foo.Bar", "abc");
        final Set<String> changed = c.changed(
          Arrays.asList("foo.Bar", "foo.Baz"),
          current
        );
        assertEquals(
          "all fqns changed against an empty index",
          2,
          changed.size()
        );
        assertTrue(changed.contains("foo.Bar"));
        assertTrue(changed.contains("foo.Baz"));
    }

    @Test
    public void nullHashAlwaysChanged() throws Exception {
        final GeneratorCache c = cache("tc1");
        final Map<String, String> current = new HashMap<>();
        current.put("foo.Bar", null);
        c.record("foo.Bar", "abc", 10, 100, null);
        final Set<String> changed = c.changed(
          Arrays.asList("foo.Bar"),
          current
        );
        assertTrue(
          "unfingerprintable source is always changed",
          changed.contains("foo.Bar")
        );
    }

    @Test
    public void recordedEntriesAreUnchangedAfterReload() throws Exception {
        final GeneratorCache c = cache("tc1");
        c.record("foo.Bar", "abc123", 42, 1234, null);
        c.save();

        final GeneratorCache reloaded = cache("tc1");
        assertEquals("abc123", reloaded.storedHash("foo.Bar"));
        final Map<String, String> current = new HashMap<>();
        current.put("foo.Bar", "abc123");
        assertTrue(
          "unchanged sources are not changed",
          reloaded.changed(Arrays.asList("foo.Bar"), current).isEmpty()
        );
        assertTrue(
          "size + mtime pre-check accepts the recorded values",
          reloaded.unchanged("foo.Bar", 42, 1234)
        );
        assertFalse(
          "size pre-check rejects a different size",
          reloaded.unchanged("foo.Bar", 43, 1234)
        );
        assertFalse(
          "mtime pre-check rejects a different mtime",
          reloaded.unchanged("foo.Bar", 42, 1235)
        );
    }

    @Test
    public void differingHashMarksOnlyThatSourceChanged() throws Exception {
        final GeneratorCache c = cache("tc1");
        c.record("foo.Bar", "abc123", 42, 1234, null);
        c.record("foo.Baz", "def456", 43, 1235, null);
        c.save();

        final GeneratorCache reloaded = cache("tc1");
        final Map<String, String> current = new HashMap<>();
        current.put("foo.Bar", "abc123");
        current.put("foo.Baz", "changed!");
        final Set<String> changed = reloaded.changed(
          Arrays.asList("foo.Bar", "foo.Baz"),
          current
        );
        assertEquals(1, changed.size());
        assertTrue(changed.contains("foo.Baz"));
    }

    @Test
    public void toolchainMismatchWipesIndex() throws Exception {
        final GeneratorCache c = cache("tc1");
        c.record("foo.Bar", "abc123", 42, 1234, null);
        c.save();

        final GeneratorCache other = cache("tc2");
        assertNull("toolchain mismatch clears the index", other.storedHash("foo.Bar"));
        final Map<String, String> current = new HashMap<>();
        current.put("foo.Bar", "abc123");
        assertEquals(
          "everything is changed after a toolchain mismatch",
          1,
          other.changed(Arrays.asList("foo.Bar"), current).size()
        );
    }

    @Test
    public void disabledCacheForcesAllChangedButStillSaves() throws Exception {
        final GeneratorCache c = cache("tc1");
        c.record("foo.Bar", "abc123", 42, 1234, null);
        c.save();

        final GeneratorCache disabled = cache("tc1");
        disabled.disable();
        assertFalse("disabled cache is not enabled", disabled.isEnabled());
        assertFalse(
          "unchanged pre-check never trusts the index while disabled",
          disabled.unchanged("foo.Bar", 42, 1234)
        );

        // identical sources - normally nothing would change
        disabled.track("foo.Bar", "abc123", 42, 1234);
        disabled.syncChanged();
        assertEquals(
          "disabled cache reports every source as changed",
          1,
          disabled.getChangedFqns().size()
        );
        assertFalse(
          "generation can never be skipped while disabled",
          disabled.canSkipGeneration()
        );

        // ...but the index file is still kept up to date
        disabled.track("foo.Bar", "newhash", 43, 1235);
        disabled.commit();

        final GeneratorCache reenabled = cache("tc1");
        assertEquals(
          "the disabled run still persisted the fresh fingerprint",
          "newhash",
          reenabled.storedHash("foo.Bar")
        );
        final GeneratorCache next = cache("tc1");
        next.track("foo.Bar", "newhash", 43, 1235);
        next.syncChanged();
        assertTrue(
          "a later enabled build sees it as unchanged",
          next.canSkipGeneration()
        );
    }

    @Test
    public void unchangedSourcesCanSkipGenerationAfterCommit() throws Exception {
        final GeneratorCache first = cache("tc1");
        first.track("foo.Bar", "abc123", 42, 1234);
        first.syncChanged();
        assertEquals(
          "first build has nothing to compare against",
          1,
          first.getChangedFqns().size()
        );
        first.commit();

        // simulate a fresh build against the persisted index
        final GeneratorCache second = cache("tc1");
        second.track("foo.Bar", "abc123", 42, 1234);
        second.syncChanged();
        assertTrue(
          "byte-identical sources skip generation",
          second.canSkipGeneration()
        );

        final GeneratorCache third = cache("tc1");
        third.track("foo.Bar", "changed!", 42, 1234);
        third.syncChanged();
        assertFalse(
          "a changed source regenerates",
          third.canSkipGeneration()
        );
    }

    @Test
    public void removedSourceBlocksSkipGeneration() throws Exception {
        final GeneratorCache first = cache("tc1");
        first.track("foo.Bar", "abc", 1, 1);
        first.track("foo.Baz", "def", 2, 2);
        first.commit();

        // next build compiles only one of the two sources
        final GeneratorCache second = cache("tc1");
        second.track("foo.Bar", "abc", 1, 1);
        second.syncChanged();
        assertEquals(
          "the dropped source is reported removed",
          java.util.Collections.singleton("foo.Baz"),
          second.removedFqns()
        );
        assertFalse(
          "a removed source must not skip generation",
          second.canSkipGeneration()
        );
    }

    @Test
    public void removedDetectsDroppedSources() throws Exception {
        final GeneratorCache c = cache("tc1");
        c.record("foo.Bar", "abc", 1, 1, null);
        c.record("foo.Baz", "def", 2, 2, null);
        c.save();

        final GeneratorCache reloaded = cache("tc1");
        assertEquals(
          "dropped source is reported removed",
          java.util.Collections.singleton("foo.Baz"),
          reloaded.removed(Arrays.asList("foo.Bar"))
        );
        assertTrue(
          "nothing removed when all sources are still present",
          reloaded.removed(Arrays.asList("foo.Bar", "foo.Baz")).isEmpty()
        );
    }

    @Test
    public void pruneDeletesStoredAspectAndDropsEntry() throws Exception {
        final Path aspect = tmp.newFile("Foo$SleeAnnotationsAspect.aj").toPath();
        final GeneratorCache c = cache("tc1");
        c.record("foo.Bar", "abc", 1, 1, aspect.toString());
        c.record("foo.Baz", "def", 2, 2, null);
        c.save();

        final GeneratorCache reloaded = cache("tc1");
        reloaded.prune(java.util.Collections.singleton("foo.Bar"));
        reloaded.save();

        assertFalse("pruned aspect file is deleted", Files.exists(aspect));

        final GeneratorCache after = cache("tc1");
        assertNull("pruned entry is dropped", after.storedHash("foo.Bar"));
        assertEquals("surviving entry is kept", "def", after.storedHash("foo.Baz"));
        assertEquals(1, after.size());
        assertNotNull(after.recordedHashes().get("foo.Baz"));
    }
}