package no.entur.papsukkal.archive;

import org.rutebanken.helper.storage.repository.BlobStoreRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Zips the raw NeTEx export and uploads it to a fixed object, e.g.
 * {@code gs://marduk-dev/farezones/Current_latest.zip}, overwritten on every upload. The zip holds a
 * single entry named after the export's file name (e.g. {@code all-farezones.xml}).
 *
 * <p>Best-effort: a zip or upload failure is logged and swallowed — the archive must never block the
 * Tiamat publish.
 */
public class GcsExportArchiver implements ExportArchiver {

    private static final Logger log = LoggerFactory.getLogger(GcsExportArchiver.class);
    private static final String CONTENT_TYPE = "application/zip";
    private static final String DEFAULT_ENTRY_NAME = "farezones.xml";

    private final BlobStoreRepository blobStore;
    private final String bucket;
    private final String objectName;

    public GcsExportArchiver(BlobStoreRepository blobStore, String bucket, String prefix, String fileName) {
        this.blobStore = blobStore;
        this.bucket = bucket;
        this.objectName = objectName(prefix, fileName);
    }

    static String objectName(String prefix, String fileName) {
        String p = prefix == null ? "" : prefix.replaceAll("^/+|/+$", "");
        return p.isEmpty() ? fileName : p + "/" + fileName;
    }

    /** The last path segment of the export path, e.g. {@code all-farezones.xml}. */
    static String entryName(String exportPath) {
        String name = exportPath == null ? "" : exportPath.substring(exportPath.lastIndexOf('/') + 1);
        return name.isBlank() ? DEFAULT_ENTRY_NAME : name;
    }

    static byte[] zip(String entryName, byte[] content) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry(entryName));
            zip.write(content);
            zip.closeEntry();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to zip export", e);
        }
        return out.toByteArray();
    }

    @Override
    public void archive(String exportPath, byte[] netexXml) {
        try {
            byte[] zipped = zip(entryName(exportPath), netexXml);
            long generation = blobStore.uploadBlob(objectName, new ByteArrayInputStream(zipped), CONTENT_TYPE);
            log.atInfo()
                    .setMessage("Archived fare-zone export")
                    .addKeyValue("archiveUri", "gs://" + bucket + "/" + objectName)
                    .addKeyValue("exportPath", exportPath)
                    .addKeyValue("bytes", zipped.length)
                    .addKeyValue("generation", generation)
                    .log();
        } catch (RuntimeException e) {
            log.warn("Failed to archive export to gs://{}/{} — continuing with publish", bucket, objectName, e);
        }
    }
}
