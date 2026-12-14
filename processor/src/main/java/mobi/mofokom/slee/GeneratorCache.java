package mobi.mofokom.slee;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import javax.annotation.processing.Filer;
import javax.tools.FileObject;
import javax.tools.StandardLocation;

/**
 * Content-hash index of generated annotation sources, so rebuilds of
 * projects whose annotated sources have not changed can skip
 * regenerating the per-class .aj aspects.
 * <p>
 * The index is a java Properties file holding a toolchain fingerprint
 * plus, per fully qualified name of an annotated class, the sha256 of
 * its source file, the source file size and mtime (kept for a cheap
 * pre-check that avoids reading unchanged files) and the absolute path
 * of the generated .aj (so aspects of deleted sources can be pruned).
 * <p>
 * In production the index is stored as a generated resource through
 * the processing {@link Filer}, so it lives and dies with the generated
 * sources; a plain file backed constructor is kept for unit tests.
 * <p>
 * On a toolchain mismatch (different processor jar bytes or processor
 * options) the index is discarded and everything regenerates.
 * <p>
 * The cache is enabled by default; {@link #disable()} (the
 * "cache=false" processor option) keeps the index file up to date but
 * makes {@link #changedFqns} report every source as changed, so all
 * aspects regenerate on every build.
 *
 * @author wozza
 */
public class GeneratorCache {

    private static final Logger log = Logger.getLogger(
      GeneratorCache.class.getName()
    );

    public static final String KEY_TOOLCHAIN = "toolchain";
    /** name of the index resource created through the filer */
    public static final String INDEX_NAME = "slee-generator-index.properties";
    private static final String FQN_PREFIX = "fqn.";
    private static final String HASH_SUFFIX = ".hash";
    private static final String SIZE_SUFFIX = ".size";
    private static final String MTIME_SUFFIX = ".mtime";
    private static final String PATH_SUFFIX = ".path";

    private final Path indexFile;
    private final Filer filer;
    private final String indexName;
    private final String toolchain;
    private boolean enabled = true;
    /** where the index actually lives, once read or written */
    private String location;
    /** the index as loaded from the previous build - only merged into
     *  the stored index at commit() time, so decisions compare the
     *  current sources against the *previous* fingerprint */
    private final Properties stored = new Properties();
    /** fqn of every annotated owner class -> current source hash (null = unreadable) */
    private final Map<String, String> annotatedHashes = new HashMap<>();
    /** fqn -> {size, mtime} of the current source files */
    private final Map<String, long[]> currentStats = new HashMap<>();
    /** fqns whose aspects must be regenerated - the generation decision */
    private final Set<String> changedFqns = new HashSet<>();

    public static Builder builder() {
        return new Builder();
    }

    /** fluent builder for the cache - filer or file backed */
    public static final class Builder {

        private Path indexFile;
        private Filer filer;
        private String indexName;
        private String toolchain = "";
        private boolean enabled = true;

        /** store the index as a generated resource */
        public Builder filer(Filer filer, String indexName) {
            this.filer = filer;
            this.indexName = indexName;
            return this;
        }

        /** store the index at a plain file path (unit tests) */
        public Builder indexFile(Path indexFile) {
            this.indexFile = indexFile;
            return this;
        }

        public Builder toolchain(String toolchain) {
            this.toolchain = toolchain;
            return this;
        }

        /** false to keep writing the index but never use it in decisions */
        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public GeneratorCache build() {
            return new GeneratorCache(this);
        }
    }

    private GeneratorCache(Builder builder) {
        this.filer = builder.filer;
        this.indexName = builder.indexName;
        this.indexFile = builder.indexFile;
        this.toolchain = builder.toolchain;
        this.enabled = builder.enabled;
        load();
    }

    /**
     * false when the "cache=false" option was given: the index is
     * still kept up to date, but decisions treat every source as
     * changed so everything regenerates.
     */
    public void disable() {
        this.enabled = false;
    }

    public boolean isEnabled() {
        return enabled;
    }

    private void load() {
        try (Reader r = openRead()) {
            if (r == null) {
                return;
            }
            stored.load(r);
            log.info(
              "read " + size() + " generator cache entries from " + describe()
            );
            if (!toolchain.equals(stored.getProperty(KEY_TOOLCHAIN))) {
                // different processor jar or options - the cached aspects
                // were woven by a different toolchain, start over
                log.info("generator cache toolchain mismatch at " + describe());
                stored.clear();
            }
        } catch (IOException | RuntimeException ex) {
            log.log(Level.FINE, "ignoring unreadable generator cache " + describe() + ": " + ex);
            stored.clear();
        }
    }

    private String describe() {
        if (location != null) {
            return location;
        }
        return indexFile != null
          ? indexFile.toString()
          : "resource " + indexName;
    }

    private Reader openRead() throws IOException {
        if (indexFile != null) {
            return Files.isRegularFile(indexFile)
              ? Files.newBufferedReader(indexFile, StandardCharsets.UTF_8)
              : null;
        }
        try {
            final FileObject resource = filer.getResource(
              StandardLocation.SOURCE_OUTPUT,
              "",
              indexName
            );
            if (resource != null) {
                location = resource.toUri().toString();
                return new java.io.InputStreamReader(
                  resource.openInputStream(),
                  StandardCharsets.UTF_8
                );
            }
            return null;
        } catch (RuntimeException ex) {
            // FilerException when the resource does not exist yet
            return null;
        }
    }

    /** sha256 hex of the given bytes */
    public static String sha256Hex(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            final byte[] digest = md.digest(bytes);
            final StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /** content hash recorded for the fqn on a previous build, or null */
    public String storedHash(String fqn) {
        return stored.getProperty(FQN_PREFIX + fqn + HASH_SUFFIX);
    }

    /**
     * true when the given size and mtime both match the indexed values
     * for the fqn - a cheap unchanged check that avoids re-reading the
     * source file at all. Always false while disabled, so nothing is
     * decided from the index.
     */
    public boolean unchanged(String fqn, long size, long mtime) {
        return enabled
          && storedHash(fqn) != null
          && Long.toString(size).equals(
            stored.getProperty(FQN_PREFIX + fqn + SIZE_SUFFIX)
          )
          && Long.toString(mtime).equals(
            stored.getProperty(FQN_PREFIX + fqn + MTIME_SUFFIX)
          );
    }

    /**
     * Record the current build's fingerprint of an annotated source.
     * The loaded index is not touched here - decisions compare these
     * against the loaded index, and commit() merges them.
     */
    public void track(String fqn, String hash, long size, long mtime) {
        annotatedHashes.put(fqn, hash);
        currentStats.put(fqn, new long[]{size, mtime});
        if (hash == null) {
            changedFqns.add(fqn);
        }
    }

    /**
     * The generation decision: refresh the changed set. Every current
     * fqn when the cache is disabled, otherwise only the ones whose
     * source hash differs from the loaded index.
     */
    public void syncChanged() {
        changedFqns.clear();
        if (!enabled) {
            changedFqns.addAll(annotatedHashes.keySet());
        } else {
            changedFqns.addAll(
              changed(annotatedHashes.keySet(), annotatedHashes)
            );
        }
    }

    /** fqns whose aspects must be regenerated - see {@link #syncChanged()} */
    public Set<String> getChangedFqns() {
        return changedFqns;
    }

    /** fqn of every annotated owner class -> current source hash */
    public Map<String, String> getAnnotatedHashes() {
        return annotatedHashes;
    }

    /** index entries for fqns no longer in the build */
    public Set<String> removedFqns() {
        return removed(annotatedHashes.keySet());
    }

    /**
     * True when no annotated source changed and nothing was removed,
     * i.e. the whole generation step can be skipped and the existing
     * generated sources kept as-is. Call after {@link #syncChanged()}.
     */
    public boolean canSkipGeneration() {
        return changedFqns.isEmpty() && removedFqns().isEmpty();
    }

    /**
     * Persist the cache after a successful generation run: merge the
     * current fingerprints into the index, prune the aspects of deleted
     * sources and save.
     */
    public void commit() throws IOException {
        // fold the current build's fingerprints into the stored index
        for (Map.Entry<String, String> e : annotatedHashes.entrySet()) {
            final long[] stats = currentStats.get(e.getKey());
            record(
              e.getKey(),
              e.getValue(),
              stats == null ? 0 : stats[0],
              stats == null ? 0 : stats[1],
              null
            );
        }
        prune(removedFqns());
        save();
    }

    /**
     * fqns whose current hash differs from the index, or that are
     * missing from it. A null current hash (element with no readable
     * source file) always counts as changed.
     */
    public Set<String> changed(Collection<String> fqns, Map<String, String> currentHashes) {
        final Set<String> changed = new LinkedHashSet<>();
        for (String fqn : fqns) {
            final String now = currentHashes.get(fqn);
            if (now == null || !now.equals(storedHash(fqn))) {
                changed.add(fqn);
            }
        }
        return changed;
    }

    /** index entries for fqns not present in the current build */
    public Set<String> removed(Collection<String> currentFqns) {
        final Set<String> current = new java.util.HashSet<>(currentFqns);
        final Set<String> removed = new LinkedHashSet<>();
        for (String key : stored.stringPropertyNames()) {
            if (key.endsWith(HASH_SUFFIX) && key.startsWith(FQN_PREFIX)) {
                final String fqn = key.substring(
                  FQN_PREFIX.length(),
                  key.length() - HASH_SUFFIX.length()
                );
                if (!current.contains(fqn)) {
                    removed.add(fqn);
                }
            }
        }
        return removed;
    }

    /** record the fingerprint and generated output location of an fqn */
    public void record(String fqn, String hash, long size, long mtime, String aspectPath) {
        final String p = FQN_PREFIX + fqn;
        if (hash == null) {
            // unfingerprintable source - drop any stale entry
            stored.stringPropertyNames()
              .stream()
              .filter(k -> k.startsWith(p + "."))
              .collect(Collectors.toList())
              .forEach(stored::remove);
            return;
        }
        stored.setProperty(p + HASH_SUFFIX, hash);
        stored.setProperty(p + SIZE_SUFFIX, Long.toString(size));
        stored.setProperty(p + MTIME_SUFFIX, Long.toString(mtime));
        if (aspectPath != null) {
            stored.setProperty(p + PATH_SUFFIX, aspectPath);
        }
    }

    /**
     * Deletes the generated .aj output of the removed fqns and drops
     * their index entries, so aspects of deleted sources don't linger
     * in the generated sources.
     */
    public void prune(Collection<String> removedFqns) {
        for (String fqn : removedFqns) {
            final String path = stored.getProperty(FQN_PREFIX + fqn + PATH_SUFFIX);
            if (path != null) {
                try {
                    if (Files.deleteIfExists(Paths.get(path))) {
                        log.info("pruned stale aspect " + path);
                    }
                } catch (IOException ex) {
                    log.warning("could not prune " + path + ": " + ex);
                }
            }
            stored.stringPropertyNames()
              .stream()
              .filter(k -> k.startsWith(FQN_PREFIX + fqn + "."))
              .collect(Collectors.toList())
              .forEach(stored::remove);
        }
    }

    /** record where the generated .aj for an fqn lives, for pruning */
    public void recordPath(String fqn, String aspectPath) {
        if (aspectPath != null) {
            stored.setProperty(FQN_PREFIX + fqn + PATH_SUFFIX, aspectPath);
        }
    }

    /** persist the index; called only after a successful generation run */
    public void save() throws IOException {
        stored.setProperty(KEY_TOOLCHAIN, toolchain);
        if (indexFile != null) {
            final Path parent = indexFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        }
        try (Writer w = openWrite()) {
            stored.store(w, "slee annotation generator index");
        }
        log.info(
          "wrote " + size() + " generator cache entries to " + describe()
        );
    }

    private Writer openWrite() throws IOException {
        if (indexFile != null) {
            location = indexFile.toString();
            return Files.newBufferedWriter(indexFile, StandardCharsets.UTF_8);
        }
        final FileObject resource = filer.createResource(
          StandardLocation.SOURCE_OUTPUT,
          "",
          indexName
        );
        location = resource.toUri().toString();
        return resource.openWriter();
    }

    /** number of indexed classes - for logging */
    public int size() {
        return (int) stored.stringPropertyNames()
          .stream()
          .filter(k -> k.endsWith(HASH_SUFFIX))
          .count();
    }

    /** empty map view of the recorded content hashes, fqn -> hash */
    public Map<String, String> recordedHashes() {
        final Map<String, String> hashes = new HashMap<>();
        for (String key : stored.stringPropertyNames()) {
            if (key.endsWith(HASH_SUFFIX) && key.startsWith(FQN_PREFIX)) {
                hashes.put(
                  key.substring(
                    FQN_PREFIX.length(),
                    key.length() - HASH_SUFFIX.length()
                  ),
                  stored.getProperty(key)
                );
            }
        }
        return hashes;
    }
}