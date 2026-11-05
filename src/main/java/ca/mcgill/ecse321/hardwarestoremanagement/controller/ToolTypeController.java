package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolTypeRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolTypeResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.service.ToolTypeService;

@RestController
@RequestMapping("/tool-types")
public class ToolTypeController {
    @Autowired
    private ToolTypeService service;

    @GetMapping
    public List<ToolTypeResponseDto> getAll() {
        return service.getAllToolTypes().stream().map(ToolTypeResponseDto::new).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ToolTypeResponseDto create(@RequestBody ToolTypeRequestDto req) {
        return new ToolTypeResponseDto(
                service.createToolType(req.name(), req.dailyRate(), req.requiresCertification()));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ToolTypeResponseDto update(@RequestBody ToolTypeRequestDto req, @PathVariable int id) {
        return new ToolTypeResponseDto(
            service.updateToolType(id, req.name(), req.dailyRate(), req.requiresCertification())
        );
    }

    @GetMapping("/{id}")
    public ToolTypeResponseDto get(@PathVariable int id) {
        return new ToolTypeResponseDto(service.getToolType(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable int id) {
        service.deleteToolType(id);
    }
}
