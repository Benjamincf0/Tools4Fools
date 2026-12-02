package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import java.io.IOException;
import java.security.Principal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolTypeRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolTypeResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.service.RentalService;
import ca.mcgill.ecse321.hardwarestoremanagement.service.ToolTypeService;

@RestController
@RequestMapping("/tool-types")
public class ToolTypeController {
    @Autowired
    private ToolTypeService service;
    @Autowired
    private RentalService rentalService;

    @GetMapping
    public List<ToolTypeResponseDto> getAll() {
        return service.getAllToolTypes().stream().map(ToolTypeResponseDto::new).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ToolTypeResponseDto create(@RequestBody ToolTypeRequestDto req, Principal principal) {
        return new ToolTypeResponseDto(
                service.createToolType(
                        req.name(), req.dailyRate(), req.requiresCertification(), req.category(), req.description(),
                        principal.getName()));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ToolTypeResponseDto update(@RequestBody ToolTypeRequestDto req, @PathVariable int id, Principal principal) {
        return new ToolTypeResponseDto(
            service.updateToolType(
                id, req.name(), req.dailyRate(), req.requiresCertification(), req.category(), req.description(),
                principal.getName())
        );
    }

    @GetMapping("/{id}")
    public ToolTypeResponseDto get(@PathVariable int id) {
        return new ToolTypeResponseDto(service.getToolType(id));
    }

    @GetMapping("/{id}/availability")
    public boolean isAvailable(@PathVariable int id, @RequestParam LocalDate startDate, @RequestParam LocalDate endDate,
            @RequestParam(defaultValue = "1") int quantity) {
        return rentalService.isToolTypeAvailable(id, quantity, Date.valueOf(startDate), Date.valueOf(endDate));
    }

    // Multipart form with the PNG image in a "file" field.
    @PostMapping(path = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ToolTypeResponseDto uploadImage(
            @PathVariable int id, @RequestParam("file") MultipartFile file, Principal principal) throws IOException {
        return new ToolTypeResponseDto(
            service.uploadImage(id, file.getOriginalFilename(), file.getBytes(), principal.getName()));
    }

    // The content type is set on the response rather than with produces, so a 404 can still send JSON errors.
    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> getImage(@PathVariable int id) {
        // no-cache: re-uploading a file with the same name must still show the new image.
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.noCache())
            .body(service.getImage(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable int id, Principal principal) {
        service.deleteToolType(id, principal.getName());
    }
}
