package ecms.planning.presentation.http.dto;

import ecms.planning.application.model.EventCover;
import ecms.shared.BusinessFailure;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.web.multipart.MultipartFile;

public final class CoverUpload {
  private static final int MAX_BYTES = 4 * 1024 * 1024;

  private CoverUpload() {}

  public static EventCover read(MultipartFile file) {
    if (file.isEmpty() || file.getSize() > MAX_BYTES)
      throw new BusinessFailure("INVALID_INPUT", "Choose an image up to 4 MiB.");
    try (var input = new MemoryCacheImageInputStream(file.getInputStream())) {
      var readers = ImageIO.getImageReaders(input);
      if (!readers.hasNext()) throw invalid();
      var reader = readers.next();
      try {
        var format = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
        if (!format.equals("jpeg") && !format.equals("png")) throw invalid();
        reader.setInput(input, true, true);
        if (reader.getWidth(0) > 4096
            || reader.getHeight(0) > 4096
            || (long) reader.getWidth(0) * reader.getHeight(0) > 8_000_000)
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
