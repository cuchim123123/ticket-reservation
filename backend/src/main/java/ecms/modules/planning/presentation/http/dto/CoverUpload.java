package ecms.modules.planning.presentation.http.dto;

import ecms.modules.planning.application.model.EventCover;
import ecms.shared.BusinessFailure;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.web.multipart.MultipartFile;

public final class CoverUpload {
  private static final int MAX_BYTES = 4 * 1024 * 1024;

  private static final int MAX_SIDE = 4096;
  private static final long MAX_PIXELS = 8_000_000;

  private CoverUpload() {}

  public static EventCover read(MultipartFile file) {
    try (var input = file.getInputStream()) {
      return read(input, file.getSize());
    } catch (IOException e) {
      throw invalid();
    }
  }

  public static EventCover read(java.io.InputStream stream, long size) {
    if (size <= 0 || size > MAX_BYTES)
      throw new BusinessFailure("INVALID_INPUT", "Choose an image up to 4 MiB.");
    try (var input = new MemoryCacheImageInputStream(stream)) {
      var readers = ImageIO.getImageReaders(input);
      if (!readers.hasNext()) throw invalid();
      var reader = readers.next();
      try {
        var format = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
        if (!format.equals("jpeg") && !format.equals("png")) throw invalid();
        reader.setInput(input, true, true);
        if (reader.getWidth(0) > MAX_SIDE
            || reader.getHeight(0) > MAX_SIDE
            || (long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS)
          throw new BusinessFailure(
              "INVALID_INPUT",
              "Cover images must be at most 4,096 pixels per side and 8 megapixels.");
        // Decode then encode the image to discard metadata and unrelated trailing data.
        var image = reader.read(0);
        var bytes = new ByteArrayOutputStream();
        if (!ImageIO.write(image, format, bytes) || bytes.size() > MAX_BYTES)
          throw new BusinessFailure("INVALID_INPUT", "Choose a smaller JPEG or PNG cover image.");
        return new EventCover("image/" + format, bytes.toByteArray());
      } finally {
        reader.dispose();
      }
    } catch (IOException ex) {
      throw invalid();
    }
  }

  private static BusinessFailure invalid() {
    return new BusinessFailure("INVALID_INPUT", "Choose a valid JPEG or PNG image.");
  }
}
