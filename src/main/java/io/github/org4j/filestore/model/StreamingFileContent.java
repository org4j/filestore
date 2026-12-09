package io.github.org4j.filestore.model;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public record StreamingFileContent(StoredFile file, InputStream stream) implements AutoCloseable {

  public void transferTo(OutputStream target) throws IOException {
    stream.transferTo(target);
  }

  @Override
  public void close() throws IOException {
    stream.close();
  }
}
