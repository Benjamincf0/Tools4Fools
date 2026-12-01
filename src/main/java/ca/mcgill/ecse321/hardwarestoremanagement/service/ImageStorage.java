package ca.mcgill.ecse321.hardwarestoremanagement.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;

/**
 * Saves uploaded images in a folder on disk (app.uploads.dir, "uploads" by default). Locations are
 * relative to that folder, e.g. "tool-types/3/drill.png", so the folder can move without changing the
 * database.
 */
@Component
public class ImageStorage {
  public static final int MAX_BYTES = 5 * 1024 * 1024;
  private static final int MAX_NAME_LENGTH = 60;

  /** The image formats accepted, recognised by the first bytes of the file rather than its name. */
  private enum ImageType {
    PNG("png", MediaType.IMAGE_PNG),
    JPEG("jpg", MediaType.IMAGE_JPEG),
    WEBP("webp", MediaType.parseMediaType("image/webp"));

    final String extension;
    final MediaType mediaType;

    ImageType(String extension, MediaType mediaType) {
      this.extension = extension;
      this.mediaType = mediaType;
    }

    static ImageType detect(byte[] b) {
      if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G')
        return PNG;
      if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF)
        return JPEG;
      if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
          && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P')
        return WEBP;
      return null;
    }

    static ImageType fromLocation(String location) {
      String extension = location.substring(location.lastIndexOf('.') + 1);
      for (ImageType type : values())
        if (type.extension.equals(extension))
          return type;
      return null;
    }
  }

  /** An image read back from disk, with the content type to send it with. */
  public record StoredImage(byte[] bytes, MediaType mediaType) {
  }

  private final Path root;

  public ImageStorage(@Value("${app.uploads.dir:uploads}") String uploadsDir) {
    root = Path.of(uploadsDir).toAbsolutePath().normalize();
  }

  /**
   * Saves an image in the given folder, named after the uploaded file, and returns its location.
   *
   * @throws HardwareStoreException 400 if the file is empty, too large, or not a PNG, JPEG or WebP image
   */
  public String save(String folder, String originalName, byte[] bytes) {
    if (bytes == null || bytes.length == 0)
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Image file is required.");
    if (bytes.length > MAX_BYTES)
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Image must be 5 MB or smaller.");
    ImageType type = ImageType.detect(bytes);
    if (type == null)
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Image must be a PNG, JPEG or WebP file.");

    String location = folder + "/" + safeName(originalName) + "." + type.extension;
    Path target = resolve(location);
    try {
      Files.createDirectories(target.getParent());
      Files.write(target, bytes);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not save image " + location, e);
    }
    return location;
  }

  /**
   * Reads a saved image.
   *
   * @throws HardwareStoreException 404 if the file is no longer there
   */
  public StoredImage load(String location) {
    Path file = resolve(location);
    ImageType type = ImageType.fromLocation(location);
    if (type == null || !Files.isRegularFile(file))
      throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Image not found.");
    try {
      return new StoredImage(Files.readAllBytes(file), type.mediaType);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read image " + location, e);
    }
  }

  /** Deletes a saved image. A file that is already gone is ignored. */
  public void delete(String location) {
    try {
      Files.deleteIfExists(resolve(location));
    } catch (IOException e) {
      // A leftover file is harmless, so a failed cleanup doesn't fail the request.
    }
  }

  /** Turns a location into a path, refusing anything that would land outside the uploads folder. */
  private Path resolve(String location) {
    Path path = root.resolve(location).normalize();
    if (!path.startsWith(root))
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Invalid image location.");
    return path;
  }

  /**
   * Keeps the readable part of the uploaded file's name: no folders or extension, and only letters,
   * digits, '-' and '_', e.g. "My Drill (1).PNG" becomes "My_Drill_1".
   */
  static String safeName(String originalName) {
    String name = originalName == null ? "" : originalName;
    name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
    int dot = name.lastIndexOf('.');
    if (dot > 0)
      name = name.substring(0, dot);
    name = name.replaceAll("[^A-Za-z0-9_-]+", "_").replaceAll("^_+|_+$", "");
    if (name.length() > MAX_NAME_LENGTH)
      name = name.substring(0, MAX_NAME_LENGTH);
    return name.isEmpty() ? "image" : name;
  }
}
