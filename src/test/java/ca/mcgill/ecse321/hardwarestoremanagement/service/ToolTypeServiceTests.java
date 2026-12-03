package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCategory;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CertificateRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EligibleToolTypeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeReviewRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.WorkshopRepository;

@ExtendWith(MockitoExtension.class)
public class ToolTypeServiceTests {

  @Mock
  private ToolTypeRepository toolTypeRepo;

  @Mock
  private ToolRepository toolRepo;

  @Mock
  private WorkshopRepository workshopRepo;

  @Mock
  private CertificateRepository certificateRepo;

  @Mock
  private EligibleToolTypeRepository eligibleToolTypeRepo;

  @Mock
  private ToolTypeReviewRepository reviewRepo;

  @Mock
  private ManagerService managerService;

  @Mock
  private ImageStorageService imageStorageService;

  @InjectMocks
  private ToolTypeService service;

  private static final int ID = 1;
  private static final String NAME = "Drill";
  private static final double RATE = 20.0;
  private static final String DESCRIPTION = "Cordless drill.\n\nIncludes two batteries.";
  private static final String MANAGER = "test-manager";
  private static final String NOT_MANAGER = "Only managers can perform this action";

  /** Creates a tool type with the given ID, as if it had been loaded from the database. */
  private static ToolType savedToolType(int id, String name) {
    ToolType t = new ToolType(name, RATE, false);
    t.setId(id);
    return t;
  }

  /** Asserts that the action throws a HardwareStoreException with the given status and message. */
  private static void assertFails(HttpStatus status, String message, Executable action) {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, action);
    assertEquals(status, e.getStatus());
    assertEquals(message, e.getMessage());
  }

  // createToolType

  @Test
  public void testCreateToolTypeSuccess() {
    // Arrange
    when(toolTypeRepo.save(any(ToolType.class))).thenAnswer(inv -> inv.getArgument(0));

    // Act
    ToolType created = service.createToolType(NAME, RATE, true, ToolCategory.POWER_TOOLS, DESCRIPTION, MANAGER);

    // Assert
    assertEquals(NAME, created.getName());
    assertEquals(RATE, created.getDailyRate());
    assertEquals(true, created.getRequiresCertification());
    assertEquals(ToolCategory.POWER_TOOLS, created.getCategory());
    assertNull(created.getImageLocation());
    assertEquals(DESCRIPTION, created.getDescription());
    verify(toolTypeRepo).save(created);
  }

  @Test
  public void testCreateToolTypeBlankDescriptionIsNone() {
    // Arrange
    when(toolTypeRepo.save(any(ToolType.class))).thenAnswer(inv -> inv.getArgument(0));

    // Act
    ToolType created = service.createToolType(NAME, RATE, false, null, " \n ", MANAGER);

    // Assert
    assertNull(created.getDescription());
  }

  @Test
  public void testCreateToolTypeLongestDescription() {
    // Arrange
    String longest = "a".repeat(ToolTypeService.MAX_DESCRIPTION_LENGTH);
    when(toolTypeRepo.save(any(ToolType.class))).thenAnswer(inv -> inv.getArgument(0));

    // Act
    ToolType created = service.createToolType(NAME, RATE, false, null, longest, MANAGER);

    // Assert
    assertEquals(longest, created.getDescription());
  }

  @Test
  public void testCreateToolTypeDescriptionTooLong() {
    String tooLong = "a".repeat(ToolTypeService.MAX_DESCRIPTION_LENGTH + 1);
    assertFails(HttpStatus.BAD_REQUEST, "Description must be 2000 characters or fewer.",
        () -> service.createToolType(NAME, RATE, false, null, tooLong, MANAGER));
    verify(toolTypeRepo, never()).save(any());
  }

  @Test
  public void testCreateToolTypeWithoutCategoryUsesOther() {
    // Arrange
    when(toolTypeRepo.save(any(ToolType.class))).thenAnswer(inv -> inv.getArgument(0));

    // Act
    ToolType created = service.createToolType(NAME, RATE, false, null, null, MANAGER);

    // Assert
    assertEquals(ToolCategory.OTHER, created.getCategory());
  }

  @Test
  public void testCreateToolTypeNullName() {
    assertFails(HttpStatus.BAD_REQUEST, "Name is required.",
        () -> service.createToolType(null, RATE, false, null, null, MANAGER));
    verify(toolTypeRepo, never()).save(any());
  }

  @Test
  public void testCreateToolTypeEmptyName() {
    assertFails(HttpStatus.BAD_REQUEST, "Name is required.",
        () -> service.createToolType("", RATE, false, null, null, MANAGER));
    verify(toolTypeRepo, never()).save(any());
  }

  @Test
  public void testCreateToolTypeZeroRate() {
    assertFails(HttpStatus.BAD_REQUEST, "Daily rate must be positive.",
        () -> service.createToolType(NAME, 0, false, null, null, MANAGER));
    verify(toolTypeRepo, never()).save(any());
  }

  @Test
  public void testCreateToolTypeNegativeRate() {
    assertFails(HttpStatus.BAD_REQUEST, "Daily rate must be positive.",
        () -> service.createToolType(NAME, -5, false, null, null, MANAGER));
    verify(toolTypeRepo, never()).save(any());
  }

  @Test
  public void testCreateToolTypeDuplicateName() {
    // Arrange
    when(toolTypeRepo.existsByName(NAME)).thenReturn(true);

    // Act and Assert
    assertFails(HttpStatus.CONFLICT, "Tool type already exists.",
        () -> service.createToolType(NAME, RATE, false, null, null, MANAGER));
    verify(toolTypeRepo, never()).save(any());
  }

  // updateToolType

  @Test
  public void testUpdateToolTypeSuccessNewName() {
    // Arrange
    ToolType existing = savedToolType(ID, NAME);
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);
    when(toolTypeRepo.save(existing)).thenReturn(existing);

    // Act
    ToolType updated =
        service.updateToolType(ID, "Hammer", 30.0, true, ToolCategory.HAND_TOOLS, DESCRIPTION, MANAGER);

    // Assert
    assertSame(existing, updated);
    assertEquals("Hammer", updated.getName());
    assertEquals(30.0, updated.getDailyRate());
    assertEquals(true, updated.getRequiresCertification());
    assertEquals(ToolCategory.HAND_TOOLS, updated.getCategory());
    assertEquals(DESCRIPTION, updated.getDescription());
    verify(toolTypeRepo).existsByName("Hammer");
  }

  @Test
  public void testUpdateToolTypeBlankDescriptionRemovesIt() {
    // Arrange
    ToolType existing = savedToolType(ID, NAME);
    existing.setDescription(DESCRIPTION);
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);
    when(toolTypeRepo.save(existing)).thenReturn(existing);

    // Act
    ToolType updated = service.updateToolType(ID, NAME, RATE, false, null, "", MANAGER);

    // Assert
    assertNull(updated.getDescription());
  }

  @Test
  public void testUpdateToolTypeDescriptionTooLong() {
    String tooLong = "a".repeat(ToolTypeService.MAX_DESCRIPTION_LENGTH + 1);
    assertFails(HttpStatus.BAD_REQUEST, "Description must be 2000 characters or fewer.",
        () -> service.updateToolType(ID, NAME, RATE, false, null, tooLong, MANAGER));
    verify(toolTypeRepo, never()).save(any());
  }

  @Test
  public void testUpdateToolTypeSuccessSameName() {
    // Arrange
    ToolType existing = savedToolType(ID, NAME);
    existing.setCategory(ToolCategory.PLUMBING);
    existing.setDescription(DESCRIPTION);
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);
    when(toolTypeRepo.save(existing)).thenReturn(existing);

    // Act
    ToolType updated = service.updateToolType(ID, NAME, 30.0, false, null, null, MANAGER);

    // Assert
    assertEquals(NAME, updated.getName());
    assertEquals(30.0, updated.getDailyRate());
    // Leaving out the category and description keeps the current ones
    assertEquals(ToolCategory.PLUMBING, updated.getCategory());
    assertEquals(DESCRIPTION, updated.getDescription());
    // Keeping its own name must not count as a duplicate
    verify(toolTypeRepo, never()).existsByName(anyString());
  }

  @Test
  public void testUpdateToolTypeNotFound() {
    // Arrange
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(null);

    // Act and Assert
    assertFails(HttpStatus.NOT_FOUND, "Tool type " + ID + " not found.",
        () -> service.updateToolType(ID, NAME, RATE, false, null, null, MANAGER));
    verify(toolTypeRepo, never()).save(any());
  }

  @Test
  public void testUpdateToolTypeDuplicateName() {
    // Arrange
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(savedToolType(ID, NAME));
    when(toolTypeRepo.existsByName("Saw")).thenReturn(true);

    // Act and Assert
    assertFails(HttpStatus.CONFLICT, "Tool type already exists.",
        () -> service.updateToolType(ID, "Saw", RATE, false, null, null, MANAGER));
    verify(toolTypeRepo, never()).save(any());
  }

  @Test
  public void testUpdateToolTypeInvalidData() {
    assertFails(HttpStatus.BAD_REQUEST, "Daily rate must be positive.",
        () -> service.updateToolType(ID, NAME, -1, false, null, null, MANAGER));
    verify(toolTypeRepo, never()).save(any());
  }

  // getAllToolTypes and getToolType

  @Test
  public void testGetAllToolTypes() {
    // Arrange
    ToolType drill = savedToolType(1, "Drill");
    ToolType saw = savedToolType(2, "Saw");
    when(toolTypeRepo.findAll()).thenReturn(List.of(drill, saw));

    // Act
    List<ToolType> all = service.getAllToolTypes();

    // Assert
    assertEquals(List.of(drill, saw), all);
  }

  @Test
  public void testGetAllToolTypesEmpty() {
    // Arrange
    when(toolTypeRepo.findAll()).thenReturn(List.of());

    // Act and Assert
    assertEquals(List.of(), service.getAllToolTypes());
  }

  @Test
  public void testGetToolTypeSuccess() {
    // Arrange
    ToolType existing = savedToolType(ID, NAME);
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);

    // Act and Assert
    assertSame(existing, service.getToolType(ID));
  }

  @Test
  public void testGetToolTypeNotFound() {
    // Arrange
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(null);

    // Act and Assert
    assertFails(HttpStatus.NOT_FOUND, "Tool type " + ID + " not found.", () -> service.getToolType(ID));
  }

  // deleteToolType

  @Test
  public void testDeleteToolTypeSuccess() {
    // Arrange
    ToolType existing = savedToolType(ID, NAME);
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);

    // Act
    service.deleteToolType(ID, MANAGER);

    // Assert
    verify(reviewRepo).deleteByToolType(existing);
    verify(toolTypeRepo).delete(existing);
  }

  @Test
  public void testDeleteToolTypeNotFound() {
    // Arrange
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(null);

    // Act and Assert
    assertFails(HttpStatus.NOT_FOUND, "Tool type " + ID + " not found.", () -> service.deleteToolType(ID, MANAGER));
    verify(toolTypeRepo, never()).delete(any());
  }

  @Test
  public void testDeleteToolTypeWithTools() {
    // Arrange
    ToolType existing = savedToolType(ID, NAME);
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);
    when(toolRepo.existsByType(existing)).thenReturn(true);

    // Act and Assert
    assertFails(HttpStatus.CONFLICT, "Tool type still has tools.", () -> service.deleteToolType(ID, MANAGER));
    verify(toolTypeRepo, never()).delete(any());
  }

  @Test
  public void testDeleteToolTypeUsedByWorkshop() {
    // Arrange
    ToolType existing = savedToolType(ID, NAME);
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);
    when(workshopRepo.existsByTeaches(existing)).thenReturn(true);

    // Act and Assert
    assertFails(HttpStatus.CONFLICT, "Tool type is used by a workshop.", () -> service.deleteToolType(ID, MANAGER));
    verify(toolTypeRepo, never()).delete(any());
  }

  @Test
  public void testDeleteToolTypeWithCertificates() {
    // Arrange
    ToolType existing = savedToolType(ID, NAME);
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);
    when(certificateRepo.existsByCertifiedFor(existing)).thenReturn(true);

    // Act and Assert
    assertFails(HttpStatus.CONFLICT, "Tool type has certificates issued for it.",
        () -> service.deleteToolType(ID, MANAGER));
    verify(toolTypeRepo, never()).delete(any());
  }

  @Test
  public void testDeleteToolTypeUsedByDiscount() {
    // Arrange
    ToolType existing = savedToolType(ID, NAME);
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);
    when(eligibleToolTypeRepo.existsByKey_ToolType(existing)).thenReturn(true);

    // Act and Assert
    assertFails(HttpStatus.CONFLICT, "Tool type is used by a discount.", () -> service.deleteToolType(ID, MANAGER));
    verify(toolTypeRepo, never()).delete(any());
  }

  @Test
  public void testDeleteToolTypeDeletesImage() {
    // Arrange
    ToolType existing = savedToolType(ID, NAME);
    existing.setImageLocation("tool-types/1/drill.png");
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);

    // Act
    service.deleteToolType(ID, MANAGER);

    // Assert
    verify(toolTypeRepo).delete(existing);
    verify(imageStorageService).delete("tool-types/1/drill.png");
  }

  // uploadImage and getImage

  private static final byte[] IMAGE = {1, 2, 3};

  @Test
  public void testUploadImageFirstTime() {
    // Arrange
    ToolType existing = savedToolType(ID, NAME);
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);
    when(imageStorageService.save("tool-types/1", "drill.png", IMAGE)).thenReturn("tool-types/1/drill.png");
    when(toolTypeRepo.save(existing)).thenReturn(existing);

    // Act
    ToolType updated = service.uploadImage(ID, "drill.png", IMAGE, MANAGER);

    // Assert
    assertEquals("tool-types/1/drill.png", updated.getImageLocation());
    verify(imageStorageService, never()).delete(anyString());
  }

  @Test
  public void testUploadImageReplacesOldImage() {
    // Arrange
    ToolType existing = savedToolType(ID, NAME);
    existing.setImageLocation("tool-types/1/old.png");
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);
    when(imageStorageService.save("tool-types/1", "drill.png", IMAGE)).thenReturn("tool-types/1/drill.png");
    when(toolTypeRepo.save(existing)).thenReturn(existing);

    // Act
    service.uploadImage(ID, "drill.png", IMAGE, MANAGER);

    // Assert
    assertEquals("tool-types/1/drill.png", existing.getImageLocation());
    verify(imageStorageService).delete("tool-types/1/old.png");
  }

  @Test
  public void testUploadImageSameNameKeepsFile() {
    // Arrange: the new file overwrote the old one, so it must not be deleted afterwards
    ToolType existing = savedToolType(ID, NAME);
    existing.setImageLocation("tool-types/1/drill.png");
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);
    when(imageStorageService.save("tool-types/1", "drill.png", IMAGE)).thenReturn("tool-types/1/drill.png");
    when(toolTypeRepo.save(existing)).thenReturn(existing);

    // Act
    service.uploadImage(ID, "drill.png", IMAGE, MANAGER);

    // Assert
    verify(imageStorageService, never()).delete(anyString());
  }

  @Test
  public void testUploadImageInvalidFile() {
    // Arrange
    ToolType existing = savedToolType(ID, NAME);
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);
    when(imageStorageService.save("tool-types/1", "notes.txt", IMAGE))
        .thenThrow(new HardwareStoreException(HttpStatus.BAD_REQUEST, "Image must be a PNG file."));

    // Act and Assert
    assertFails(HttpStatus.BAD_REQUEST, "Image must be a PNG file.",
        () -> service.uploadImage(ID, "notes.txt", IMAGE, MANAGER));
    assertNull(existing.getImageLocation());
    verify(toolTypeRepo, never()).save(any());
  }

  @Test
  public void testUploadImageToolTypeNotFound() {
    // Arrange
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(null);

    // Act and Assert
    assertFails(HttpStatus.NOT_FOUND, "Tool type " + ID + " not found.",
        () -> service.uploadImage(ID, "drill.png", IMAGE, MANAGER));
    verify(imageStorageService, never()).save(anyString(), anyString(), any());
  }

  @Test
  public void testGetImage() {
    // Arrange
    ToolType existing = savedToolType(ID, NAME);
    existing.setImageLocation("tool-types/1/drill.png");
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(existing);
    when(imageStorageService.load("tool-types/1/drill.png")).thenReturn(IMAGE);

    // Act and Assert
    assertSame(IMAGE, service.getImage(ID));
  }

  @Test
  public void testGetImageWithoutUpload() {
    // Arrange
    when(toolTypeRepo.findToolTypeById(ID)).thenReturn(savedToolType(ID, NAME));

    // Act and Assert
    assertFails(HttpStatus.NOT_FOUND, "Tool type " + ID + " has no image.", () -> service.getImage(ID));
  }

  // Manager-only writes

  /** Makes the manager check reject the caller, like it does for a non-manager account. */
  private void stubNotManager() {
    when(managerService.findManager(MANAGER)).thenThrow(new HardwareStoreException(HttpStatus.FORBIDDEN, NOT_MANAGER));
  }

  @Test
  public void testCreateToolTypeNotManager() {
    stubNotManager();
    assertFails(HttpStatus.FORBIDDEN, NOT_MANAGER, () -> service.createToolType(NAME, RATE, false, null, null, MANAGER));
    verify(toolTypeRepo, never()).save(any());
  }

  @Test
  public void testUpdateToolTypeNotManager() {
    stubNotManager();
    assertFails(HttpStatus.FORBIDDEN, NOT_MANAGER, () -> service.updateToolType(ID, NAME, RATE, false, null, null, MANAGER));
    verify(toolTypeRepo, never()).save(any());
  }

  @Test
  public void testDeleteToolTypeNotManager() {
    stubNotManager();
    assertFails(HttpStatus.FORBIDDEN, NOT_MANAGER, () -> service.deleteToolType(ID, MANAGER));
    verify(toolTypeRepo, never()).delete(any());
  }

  @Test
  public void testUploadImageNotManager() {
    stubNotManager();
    assertFails(HttpStatus.FORBIDDEN, NOT_MANAGER, () -> service.uploadImage(ID, "drill.png", IMAGE, MANAGER));
    verify(imageStorageService, never()).save(anyString(), anyString(), any());
  }
}
