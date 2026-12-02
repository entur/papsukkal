package no.entur.papsukkal.archive;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.rutebanken.helper.storage.repository.BlobStoreRepository;

import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GcsExportArchiverTest {

    private static final String EXPORT_PATH =
            "/ent-gcs-fare-zone-netex-exporter-prd-001/all/v28/2026-01-01_open/all-farezones.xml";

    private final BlobStoreRepository blobStore = mock(BlobStoreRepository.class);

    @Test
    void uploads_zipped_export_to_fixed_object() throws Exception {
        new GcsExportArchiver(blobStore, "marduk-dev", "/farezones/", "Current_latest.zip")
                .archive(EXPORT_PATH, "<xml/>".getBytes());

        ArgumentCaptor<InputStream> body = ArgumentCaptor.forClass(InputStream.class);
        verify(blobStore).uploadBlob(eq("farezones/Current_latest.zip"), body.capture(), eq("application/zip"));

        try (ZipInputStream zip = new ZipInputStream(body.getValue())) {
            ZipEntry entry = zip.getNextEntry();
            assertThat(entry).isNotNull();
            assertThat(entry.getName()).isEqualTo("all-farezones.xml");
            assertThat(zip.readAllBytes()).isEqualTo("<xml/>".getBytes());
            assertThat(zip.getNextEntry()).isNull();
        }
    }

    @Test
    void object_and_entry_names() {
        assertThat(GcsExportArchiver.objectName("", "Current_latest.zip")).isEqualTo("Current_latest.zip");
        assertThat(GcsExportArchiver.entryName("/all/v29/x.xml")).isEqualTo("x.xml");
        assertThat(GcsExportArchiver.entryName("/all/v29/")).isEqualTo("farezones.xml");
    }

    @Test
    void upload_failure_is_swallowed() {
        when(blobStore.uploadBlob(anyString(), any(InputStream.class), anyString()))
                .thenThrow(new RuntimeException("403 Forbidden"));

        assertThatCode(() -> new GcsExportArchiver(blobStore, "marduk-dev", "farezones", "Current_latest.zip")
                .archive(EXPORT_PATH, "<xml/>".getBytes()))
                .doesNotThrowAnyException();
    }
}
