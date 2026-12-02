package no.entur.papsukkal.config;

import com.google.cloud.storage.StorageOptions;
import no.entur.papsukkal.archive.ExportArchiver;
import no.entur.papsukkal.archive.GcsExportArchiver;
import org.rutebanken.helper.gcp.repository.GcsBlobStoreRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the {@link ExportArchiver}. The archive bucket's {@code GcsBlobStoreRepository} is built
 * here rather than exposed as a bean, so it doesn't collide with the state-store
 * {@code BlobStoreRepository}. Credentials come from ADC (Workload Identity on GKE), which needs
 * {@code storage.objects.create} on the archive bucket.
 */
@Configuration
public class ArchiveConfiguration {

    @Bean
    public ExportArchiver exportArchiver(ArchiveProperties archive, GcsProperties gcs) {
        if (!archive.enabled()) {
            return ExportArchiver.NO_OP;
        }
        GcsBlobStoreRepository repository = new GcsBlobStoreRepository(
                StorageOptions.newBuilder().setProjectId(gcs.projectId()).build().getService());
        repository.setContainerName(archive.bucket());
        return new GcsExportArchiver(repository, archive.bucket(), archive.prefix(), archive.fileName());
    }
}
