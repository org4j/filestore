package io.github.org4j.filestore.model;

// Not a record: a record would compare and expose the array itself.
public final class FileContent {

  private final StoredFile file;
  private final byte[] bytes;

  public FileContent(StoredFile file, byte[] bytes) {
    this.file = file;
    this.bytes = bytes;
  }

  public StoredFile file() {
    return file;
  }

  public byte[] bytes() {
    return bytes;
  }
}
