package no.entur.papsukkal.archive;

/**
 * Stores a copy of a downloaded NeTEx export before it is published. Implementations are
 * best-effort: they must never throw, so an archive outage can never block the sync.
 */
public interface ExportArchiver {

    /** Archives {@code netexXml} for the given (query-stripped) export path. Never throws. */
    void archive(String exportPath, byte[] netexXml);

    /** No-op used when archiving is disabled. */
    ExportArchiver NO_OP = (exportPath, netexXml) -> { };
}
