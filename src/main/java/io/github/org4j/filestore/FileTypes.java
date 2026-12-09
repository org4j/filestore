package io.github.org4j.filestore;

import io.github.org4j.filestore.constant.FileStoreConstants;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Optional;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.jspecify.annotations.Nullable;
import org.springframework.http.MediaType;

final class FileTypes {

  private FileTypes() {}

  static Optional<String> detect(byte[] bytes) {
    if (indexOf(bytes, FileStoreConstants.ZIP_END, 0) >= 0) {
      return Optional.empty();
    }
    if (startsWith(bytes, FileStoreConstants.PDF_SIGNATURE)) {
      int end = indexOf(bytes, FileStoreConstants.PDF_END, Math.max(0, bytes.length - 1024));
      return end >= 0 ? Optional.of(MediaType.APPLICATION_PDF_VALUE) : Optional.empty();
    }
    if (startsWith(bytes, FileStoreConstants.PNG_SIGNATURE) && decodes(bytes)) {
      return Optional.of(MediaType.IMAGE_PNG_VALUE);
    }
    if (startsWith(bytes, FileStoreConstants.JPEG_SIGNATURE) && decodes(bytes)) {
      return Optional.of(MediaType.IMAGE_JPEG_VALUE);
    }
    return Optional.empty();
  }

  static String safeName(@Nullable String original) {
    String name = original == null ? "" : original;
    name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
    name = FileStoreConstants.UNSAFE_NAME_CHARACTERS.matcher(name).replaceAll("_").strip();
    if (name.isEmpty()) {
      name = FileStoreConstants.DEFAULT_NAME;
    }
    return name.length() > FileStoreConstants.MAX_NAME_LENGTH
        ? name.substring(name.length() - FileStoreConstants.MAX_NAME_LENGTH)
        : name;
  }

  // A header can claim any size: a few bytes would otherwise make the decoder allocate gigabytes.
  // So the size is read first, and the image decoded at a fraction of it.
  private static boolean decodes(byte[] bytes) {
    try (MemoryCacheImageInputStream input =
        new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
      Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
      if (!readers.hasNext()) {
        return false;
      }
      ImageReader reader = readers.next();
      try {
        reader.setInput(input, true, true);
        long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
        if (pixels > FileStoreConstants.MAX_IMAGE_PIXELS) {
          return false;
        }
        int step = (int) Math.ceil(Math.sqrt((double) pixels / FileStoreConstants.DECODED_PIXELS));
        ImageReadParam param = reader.getDefaultReadParam();
        if (step > 1) {
          param.setSourceSubsampling(step, step, 0, 0);
        }
        return reader.read(0, param) != null;
      } finally {
        reader.dispose();
      }
    } catch (IOException | RuntimeException notAnImage) {
      return false;
    }
  }

  private static boolean startsWith(byte[] bytes, String signature) {
    byte[] prefix = signature.getBytes(StandardCharsets.ISO_8859_1);
    return bytes.length >= prefix.length
        && Arrays.equals(bytes, 0, prefix.length, prefix, 0, prefix.length);
  }

  private static int indexOf(byte[] bytes, String signature, int from) {
    byte[] needle = signature.getBytes(StandardCharsets.ISO_8859_1);
    for (int i = from; i <= bytes.length - needle.length; i++) {
      if (Arrays.equals(bytes, i, i + needle.length, needle, 0, needle.length)) {
        return i;
      }
    }
    return -1;
  }
}
