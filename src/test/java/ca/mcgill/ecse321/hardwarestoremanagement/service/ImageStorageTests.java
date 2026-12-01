package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;

public class ImageStorageTests {

  /** The first bytes of a PNG file, which is all the format check reads. */
  static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0};
  private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0};

  @TempDir
  Path uploads;

  private ImageStorage storage;

  @BeforeEach
  public void createStorage() {
    storage = new ImageStorage(uploads.toString());
  }

  private static void assertFails(HttpStatus status, String message, Runnable action) {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, action::run);
    assertEquals(status, e.getStatus());
    assertEquals(message, e.getMessage());
  }

  @Test
  public void testSaveAndLoadPng() {
    // Act
    String location = storage.save("tool-types/1", "drill.png", PNG);

    // Assert
    assertEquals("tool-types/1/drill.png", location);
    assertTrue(Files.isRegularFile(uploads.resolve("tool-types/1/drill.png")));
    ImageStorage.StoredImage image = storage.load(location);
    assertArrayEquals(PNG, image.bytes());
    assertEquals(MediaType.IMAGE_PNG, image.mediaType());
  }

  @Test
  public void testExtensionComesFromContentNotName() {
    // A JPEG uploaded as "photo.png" is saved as .jpg, so it is served with the right type
    String location = storage.save("tool-types/1", "photo.png", JPEG);

    assertEquals("tool-types/1/photo.jpg", location);
    assertEquals(MediaType.IMAGE_JPEG, storage.load(location).mediaType());
  }

  @Test
  public void testUnsafeNameIsCleanedUp() {
    // Folders in the name are dropped, so the file can't be written outside its folder
    assertEquals("tool-types/1/My_Drill_1.png", storage.save("tool-types/1", "My Drill (1).PNG", PNG));
    assertEquals("tool-types/1/secret.png", storage.save("tool-types/1", "..\\..\\secret.png", PNG));
    assertEquals("tool-types/1/image.png", storage.save("tool-types/1", "...png", PNG));
    assertEquals("tool-types/1/image.png", storage.save("tool-types/1", null, PNG));
  }

  @Test
  public void testRejectsFileThatIsNotAnImage() {
    assertFails(HttpStatus.BAD_REQUEST, "Image must be a PNG, JPEG or WebP file.",
        () -> storage.save("tool-types/1", "notes.png", "hello".getBytes()));
  }

  @Test
  public void testRejectsEmptyFile() {
    assertFails(HttpStatus.BAD_REQUEST, "Image file is required.", () -> storage.save("tool-types/1", "a.png", new byte[0]));
  }

  @Test
  public void testRejectsLargeFile() {
    byte[] large = new byte[ImageStorage.MAX_BYTES + 1];
    System.arraycopy(PNG, 0, large, 0, PNG.length);

    assertFails(HttpStatus.BAD_REQUEST, "Image must be 5 MB or smaller.", () -> storage.save("tool-types/1", "a.png", large));
  }

  @Test
  public void testRejectsLocationOutsideUploadsFolder() {
    assertFails(HttpStatus.BAD_REQUEST, "Invalid image location.", () -> storage.load("../outside.png"));
  }

  @Test
  public void testLoadMissingFile() {
    assertFails(HttpStatus.NOT_FOUND, "Image not found.", () -> storage.load("tool-types/1/gone.png"));
  }

  @Test
  public void testDelete() {
    // Arrange
    String location = storage.save("tool-types/1", "drill.png", PNG);

    // Act
    storage.delete(location);
    storage.delete(location); // already gone: ignored

    // Assert
    assertFalse(Files.exists(uploads.resolve(location)));
  }
}
