package no.entur.papsukkal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Optional archive of each published NeTEx export, zipped, to a GCS bucket before it is published
 * to Tiamat.
 *
 * @param bucket   target bucket (e.g. {@code marduk-dev}); blank disables archiving
 * @param prefix   object-name prefix within the bucket (e.g. {@code farezones})
 * @param fileName zip object name under the prefix; overwritten on every upload
 */
@ConfigurationProperties(prefix = "papsukkal.archive")
public record ArchiveProperties(
        @DefaultValue("") String bucket,
        @DefaultValue("farezones") String prefix,
        @DefaultValue("Current_latest.zip") String fileName) {

    public boolean enabled() {
        return bucket != null && !bucket.isBlank();
    }
}
