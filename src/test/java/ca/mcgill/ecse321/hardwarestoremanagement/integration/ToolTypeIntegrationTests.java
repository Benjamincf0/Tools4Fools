package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ErrorResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolTypeRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolTypeResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCategory;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;

public class ToolTypeIntegrationTests extends AuthenticatedIntegrationTest {

  @Autowired
  private ToolTypeRepository toolTypeRepo;

  @Autowired
  private ToolRepository toolRepo;

  private static final int MISSING_ID = -1;

  @BeforeEach
  @AfterEach
  public void clearDatabase() {
    toolRepo.deleteAll();
    toolTypeRepo.deleteAll();
  }

  /** Sends a request as the logged-in test employee. */
  /** It uses the saved authHeaders in from the @BeforeEach. */
  private <T> ResponseEntity<T> send(HttpMethod method, String url, Object body, Class<T> responseType) {
    return client.exchange(url, method, new HttpEntity<>(body, authHeaders), responseType);
  }

  /** Sends a request as a logged-in manager, for the manager-only endpoints. */
  private <T> ResponseEntity<T> sendAsManager(HttpMethod method, String url, Object body, Class<T> responseType) {
    return client.exchange(url, method, new HttpEntity<>(body, logInAsManager()), responseType);
  }

  /** Saves a tool type directly through the persistence layer and returns its generated ID. */
  private int existingToolType(String name) {
    return toolTypeRepo.save(new ToolType(name, 20.0, false)).getId();
  }

  /** The first bytes of a PNG file, which is all the backend's format check reads. */
  private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0};

  /** Uploads a file as the image of a tool type, as a browser form would. */
  private <T> ResponseEntity<T> uploadImage(int id, String filename, byte[] bytes, HttpHeaders auth, Class<T> responseType) {
    HttpHeaders headers = new HttpHeaders();
    headers.addAll(auth);
    headers.setContentType(MediaType.MULTIPART_FORM_DATA);
    MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
    body.add("file", new ByteArrayResource(bytes) {
      @Override
      public String getFilename() {
        return filename;
      }
    });
    return client.exchange("/tool-types/" + id + "/image", HttpMethod.POST, new HttpEntity<>(body, headers), responseType);
  }

  // POST /tool-types

  @Test
  public void testCreateToolType() {
    // Arrange
    String description = "Cordless drill.\n\nIncludes two batteries.";
    ToolTypeRequestDto request = new ToolTypeRequestDto("Drill", 20.0, true, ToolCategory.POWER_TOOLS, description);

    // Act
    ResponseEntity<ToolTypeResponseDto> response =
        sendAsManager(HttpMethod.POST, "/tool-types", request, ToolTypeResponseDto.class);

    // Assert
    assertEquals(HttpStatus.CREATED, response.getStatusCode());
    ToolTypeResponseDto body = response.getBody();
    assertNotNull(body);
    assertTrue(body.id() > 0);
    assertEquals("Drill", body.name());
    assertEquals(20.0, body.dailyRate());
    assertEquals(true, body.requiresCertification());
    assertEquals(ToolCategory.POWER_TOOLS, body.category());
    assertNull(body.imageName());
    assertEquals(description, body.description());
    ToolType saved = toolTypeRepo.findToolTypeById(body.id());
    assertEquals(ToolCategory.POWER_TOOLS, saved.getCategory());
    assertEquals(description, saved.getDescription());
  }

  @Test
  public void testCreateToolTypeDescriptionTooLong() {
    // Arrange
    ToolTypeRequestDto request = new ToolTypeRequestDto("Drill", 20.0, false, null, "a".repeat(2001));

    // Act
    ResponseEntity<ErrorResponseDto> response = sendAsManager(HttpMethod.POST, "/tool-types", request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(List.of("Description must be 2000 characters or fewer."), response.getBody().getErrors());
    assertEquals(0, toolTypeRepo.count());
  }

  @Test
  public void testCreateToolTypeWithoutCategory() {
    // Arrange
    ToolTypeRequestDto request = new ToolTypeRequestDto("Drill", 20.0, false);

    // Act
    ResponseEntity<ToolTypeResponseDto> response =
        sendAsManager(HttpMethod.POST, "/tool-types", request, ToolTypeResponseDto.class);

    // Assert
    assertEquals(HttpStatus.CREATED, response.getStatusCode());
    assertEquals(ToolCategory.OTHER, response.getBody().category());
  }

  @Test
  public void testCreateToolTypeInvalidCategory() {
    // Arrange
    Map<String, Object> request =
        Map.of("name", "Drill", "dailyRate", 20.0, "requiresCertification", false, "category", "SPACESHIPS");

    // Act
    ResponseEntity<ErrorResponseDto> response = sendAsManager(HttpMethod.POST, "/tool-types", request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(0, toolTypeRepo.count());
  }

  @Test
  public void testCreateToolTypeInvalidRate() {
    // Arrange
    ToolTypeRequestDto request = new ToolTypeRequestDto("Drill", 0, false);

    // Act
    ResponseEntity<ErrorResponseDto> response = sendAsManager(HttpMethod.POST, "/tool-types", request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(List.of("Daily rate must be positive."), response.getBody().getErrors());
  }

  @Test
  public void testCreateToolTypeDuplicateName() {
    // Arrange
    existingToolType("Drill");
    ToolTypeRequestDto request = new ToolTypeRequestDto("Drill", 20.0, false);

    // Act
    ResponseEntity<ErrorResponseDto> response = sendAsManager(HttpMethod.POST, "/tool-types", request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals(List.of("Tool type already exists."), response.getBody().getErrors());
  }

  // GET /tool-types

  @Test
  public void testGetAllToolTypes() {
    // Arrange
    existingToolType("Drill");
    existingToolType("Saw");

    // Act
    ResponseEntity<ToolTypeResponseDto[]> response =
        send(HttpMethod.GET, "/tool-types", null, ToolTypeResponseDto[].class);

    // Assert
    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(2, response.getBody().length);
  }

  @Test
  public void testGetAllToolTypesWithoutLogin() {
    existingToolType("Drill");

    ResponseEntity<ToolTypeResponseDto[]> response = client.getForEntity("/tool-types", ToolTypeResponseDto[].class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(1, response.getBody().length);
  }

  // GET /tool-types/{id}

  @Test
  public void testGetToolType() {
    // Arrange
    int id = existingToolType("Drill");

    // Act
    ResponseEntity<ToolTypeResponseDto> response =
        send(HttpMethod.GET, "/tool-types/" + id, null, ToolTypeResponseDto.class);

    // Assert
    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(id, response.getBody().id());
    assertEquals("Drill", response.getBody().name());
  }

  @Test
  public void testGetToolTypeWithoutLogin() {
    int id = existingToolType("Drill");

    ResponseEntity<ToolTypeResponseDto> response = client.getForEntity("/tool-types/" + id, ToolTypeResponseDto.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(id, response.getBody().id());
  }

  @Test
  public void testGetToolTypeNotFound() {
    // Act
    ResponseEntity<ErrorResponseDto> response = send(HttpMethod.GET, "/tool-types/" + MISSING_ID, null, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals(List.of("Tool type " + MISSING_ID + " not found."), response.getBody().getErrors());
  }

  // PUT /tool-types/{id}

  @Test
  public void testUpdateToolType() {
    // Arrange
    int id = existingToolType("Drill");
    ToolTypeRequestDto request =
        new ToolTypeRequestDto("Hammer Drill", 35.0, true, ToolCategory.POWER_TOOLS, "For concrete.\nCorded.");

    // Act
    ResponseEntity<ToolTypeResponseDto> response = sendAsManager(HttpMethod.PUT, "/tool-types/" + id, request, ToolTypeResponseDto.class);

    // Assert
    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals("Hammer Drill", response.getBody().name());
    assertEquals(ToolCategory.POWER_TOOLS, response.getBody().category());
    ToolType saved = toolTypeRepo.findToolTypeById(id);
    assertEquals("Hammer Drill", saved.getName());
    assertEquals(35.0, saved.getDailyRate());
    assertEquals(true, saved.getRequiresCertification());
    assertEquals(ToolCategory.POWER_TOOLS, saved.getCategory());
    assertEquals("For concrete.\nCorded.", saved.getDescription());
  }

  @Test
  public void testUpdateToolTypeWithoutCategoryKeepsIt() {
    // Arrange
    ToolType existing = new ToolType("Drill", 20.0, false);
    existing.setCategory(ToolCategory.HAND_TOOLS);
    int id = toolTypeRepo.save(existing).getId();
    ToolTypeRequestDto request = new ToolTypeRequestDto("Drill", 25.0, false);

    // Act
    ResponseEntity<ToolTypeResponseDto> response = sendAsManager(HttpMethod.PUT, "/tool-types/" + id, request, ToolTypeResponseDto.class);

    // Assert
    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(ToolCategory.HAND_TOOLS, response.getBody().category());
    assertEquals(ToolCategory.HAND_TOOLS, toolTypeRepo.findToolTypeById(id).getCategory());
  }

  @Test
  public void testUpdateToolTypeNotFound() {
    // Arrange
    ToolTypeRequestDto request = new ToolTypeRequestDto("Drill", 20.0, false);

    // Act
    ResponseEntity<ErrorResponseDto> response = sendAsManager(HttpMethod.PUT, "/tool-types/" + MISSING_ID, request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
  }

  @Test
  public void testUpdateToolTypeDuplicateName() {
    // Arrange
    int id = existingToolType("Drill");
    existingToolType("Saw");
    ToolTypeRequestDto request = new ToolTypeRequestDto("Saw", 20.0, false);

    // Act
    ResponseEntity<ErrorResponseDto> response = sendAsManager(HttpMethod.PUT, "/tool-types/" + id, request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals("Drill", toolTypeRepo.findToolTypeById(id).getName());
  }

  // DELETE /tool-types/{id}

  @Test
  public void testDeleteToolType() {
    // Arrange
    int id = existingToolType("Drill");

    // Act
    ResponseEntity<Void> response = sendAsManager(HttpMethod.DELETE, "/tool-types/" + id, null, Void.class);

    // Assert
    assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    assertEquals(null, toolTypeRepo.findToolTypeById(id));
  }

  @Test
  public void testDeleteToolTypeWithTools() {
    // Arrange
    int id = existingToolType("Drill");
    toolRepo.save(new Tool("DRILL-001", Tool.ToolStatus.IN_CIRCULATION, ToolCondition.NEW,
        toolTypeRepo.findToolTypeById(id)));

    // Act
    ResponseEntity<ErrorResponseDto> response = sendAsManager(HttpMethod.DELETE, "/tool-types/" + id, null, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals(List.of("Tool type still has tools."), response.getBody().getErrors());
    assertNotNull(toolTypeRepo.findToolTypeById(id));
  }

  @Test
  public void testDeleteToolTypeNotFound() {
    // Act
    ResponseEntity<ErrorResponseDto> response =
        sendAsManager(HttpMethod.DELETE, "/tool-types/" + MISSING_ID, null, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
  }

  // POST and GET /tool-types/{id}/image

  @Test
  public void testUploadAndGetImage() {
    // Arrange
    int id = existingToolType("Drill");

    // Act
    ResponseEntity<ToolTypeResponseDto> upload = uploadImage(id, "drill.png", PNG, logInAsManager(), ToolTypeResponseDto.class);
    ResponseEntity<byte[]> image = client.getForEntity("/tool-types/" + id + "/image", byte[].class);

    // Assert
    assertEquals(HttpStatus.OK, upload.getStatusCode());
    assertEquals("drill.png", upload.getBody().imageName());
    assertEquals("tool-types/" + id + "/drill.png", toolTypeRepo.findToolTypeById(id).getImageLocation());
    // Anyone can view the image, like the rest of the tool type
    assertEquals(HttpStatus.OK, image.getStatusCode());
    assertEquals(MediaType.IMAGE_PNG, image.getHeaders().getContentType());
    assertArrayEquals(PNG, image.getBody());
  }

  @Test
  public void testUploadImageNotAnImage() {
    // Arrange
    int id = existingToolType("Drill");

    // Act
    ResponseEntity<ErrorResponseDto> response =
        uploadImage(id, "notes.png", "hello".getBytes(), logInAsManager(), ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(List.of("Image must be a PNG file."), response.getBody().getErrors());
    assertNull(toolTypeRepo.findToolTypeById(id).getImageLocation());
  }

  @Test
  public void testUploadImageToolTypeNotFound() {
    ResponseEntity<ErrorResponseDto> response =
        uploadImage(MISSING_ID, "drill.png", PNG, logInAsManager(), ErrorResponseDto.class);

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
  }

  @Test
  public void testGetImageWithoutUpload() {
    // Arrange
    int id = existingToolType("Drill");

    // Act
    ResponseEntity<String> response = client.getForEntity("/tool-types/" + id + "/image", String.class);

    // Assert
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
  }

  // Manager-only writes: the logged-in test employee is not a manager

  @Test
  public void testUploadImageNotManager() {
    // Arrange
    int id = existingToolType("Drill");

    // Act
    ResponseEntity<ErrorResponseDto> response = uploadImage(id, "drill.png", PNG, authHeaders, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertNull(toolTypeRepo.findToolTypeById(id).getImageLocation());
  }

  @Test
  public void testCreateToolTypeNotManager() {
    // Arrange
    ToolTypeRequestDto request = new ToolTypeRequestDto("Drill", 20.0, false);

    // Act
    ResponseEntity<ErrorResponseDto> response = send(HttpMethod.POST, "/tool-types", request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals(List.of("Only managers can perform this action"), response.getBody().getErrors());
    assertEquals(0, toolTypeRepo.count());
  }

  @Test
  public void testUpdateToolTypeNotManager() {
    // Arrange
    int id = existingToolType("Drill");
    ToolTypeRequestDto request = new ToolTypeRequestDto("Hammer Drill", 35.0, true);

    // Act
    ResponseEntity<ErrorResponseDto> response = send(HttpMethod.PUT, "/tool-types/" + id, request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals("Drill", toolTypeRepo.findToolTypeById(id).getName());
  }

  @Test
  public void testDeleteToolTypeNotManager() {
    // Arrange
    int id = existingToolType("Drill");

    // Act
    ResponseEntity<ErrorResponseDto> response = send(HttpMethod.DELETE, "/tool-types/" + id, null, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertNotNull(toolTypeRepo.findToolTypeById(id));
  }
}
