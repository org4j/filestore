package io.github.org4j.filestore.model;

import java.time.Instant;
import java.util.UUID;

public record StoredFile(
    UUID id,
    String bucket,
    String fileName,
    String contentType,
    long size,
    String sha256,
    Instant uploadedAt) {}
