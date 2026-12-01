package ca.mcgill.ecse321.hardwarestoremanagement.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;

/**
 * Saves uploaded PNG images in a folder on disk (app.uploads.dir, "uploads" by default). Locations are
 * relative to that folder, e.g. "tool-types/3/drill.png", so the folder can move without changing the
 * database.
 */
@Service
public class ImageStorageService {
  public static final int MAX_BYTES = 5 * 1024 * 1024;
  private static final int MAX_NAME_LENGTH = 60;
  /** Every PNG file starts with these bytes, so the check doesn't rely on the file's name. */
  private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

  private final Path root;

  public ImageStorageService(@Value("${app.uploads.dir:uploads}") String uploadsDir) {
    root = Path.of(uploadsDir).toAbsolutePath().normalize();
  }

  /**
   * Saves a PNG image in the given folder, named after the uploaded file, and returns its location.
   *
   * @throws HardwareStoreException 400 if the file is empty, too large, or not a PNG image
   */
  public String save(String folder, String originalName, byte[] bytes) {
    if (bytes == null || bytes.length == 0)
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Image file is required.");
    if (bytes.length > MAX_BYTES)
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Image must be 5 MB or smaller.");
    if (!isPng(bytes))
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Image must be a PNG file.");

    String location = folder + "/" + safeName(originalName) + ".png";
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
  public byte[] load(String location) {
    Path file = resolve(location);
    if (!Files.isRegularFile(file))
      throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Image not found.");
    try {
      return Files.readAllBytes(file);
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

  private static boolean isPng(byte[] bytes) {
    return bytes.length >= PNG_SIGNATURE.length
        && Arrays.equals(bytes, 0, PNG_SIGNATURE.length, PNG_SIGNATURE, 0, PNG_SIGNATURE.length);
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
