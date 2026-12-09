package io.github.org4j.filestore.constant;

import java.time.Duration;
import java.util.regex.Pattern;

public final class FileStoreConstants {

  public static final String PROPERTIES_PREFIX = "org4j.filestore";

  public static final String FILE_NAME_METADATA = "file-name";
  public static final String SHA256_METADATA = "sha256";
  public static final String UPLOADED_AT_METADATA = "uploaded-at";

  // One character per byte (ISO-8859-1): a public byte array could be changed by any caller.
  public static final String PDF_SIGNATURE = "%PDF-";
  public static final String PDF_END = "%%EOF";
  public static final String PNG_SIGNATURE = "\u0089PNG\r\n\u001A\n";
  public static final String JPEG_SIGNATURE = "\u00FF\u00D8\u00FF";
  public static final String ZIP_END = "PK\u0005\u0006";

  public static final long MAX_IMAGE_PIXELS = 100_000_000;
  public static final long DECODED_PIXELS = 1_000_000;

  public static final Pattern UNSAFE_NAME_CHARACTERS = Pattern.compile("[^\\p{L}\\p{N} ._()-]");
  public static final int MAX_NAME_LENGTH = 200;
  public static final String DEFAULT_NAME = "file";

  public static final String BUCKET_UNCHECKED =
      "Bucket %s can't be checked: the file store doesn't answer (org4j.filestore.storage.endpoint)";
  public static final String BUCKET_MISSING =
      "Bucket %s is configured but doesn't exist in the store; infrastructure creates it";
  public static final String BUCKET_UNREADABLE = "Bucket %s can't be checked in the store";

  public static final String DEFAULT_CREDENTIALS = "keys";
  public static final String DEFAULT_API_CALL_TIMEOUT = "30s";
  public static final String DEFAULT_API_CALL_ATTEMPT_TIMEOUT = "10s";

  public static final String HEALTH_INDICATOR_BEAN = "fileStoreHealthIndicator";
  public static final Duration HEALTH_CALL_TIMEOUT = Duration.ofSeconds(3);

  private FileStoreConstants() {}
}
