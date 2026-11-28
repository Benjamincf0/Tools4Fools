package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import java.security.Principal;
import java.util.List;
import java.time.LocalDate;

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
import org.springframework.web.bind.annotation.RequestParam;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolNoteResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolVerificationRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.service.ToolService;

@RestController
@RequestMapping("/tools")
public class ToolController {

    @Autowired
    private ToolService toolService;

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ToolResponseDto get(@PathVariable int id) {
        return new ToolResponseDto(toolService.getToolById(id));
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<ToolResponseDto> getAll(@RequestParam(name = "status", required = false) List<ToolStatus> status) {
        return toolService.getTools(status).stream().map(ToolResponseDto::new).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ToolResponseDto create(@RequestBody ToolRequestDto req, Principal principal) {
        return new ToolResponseDto(toolService.createTool(req.serialNumber(), req.status(), req.condition(), req.typeId(),
                principal.getName()));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ToolResponseDto update(@PathVariable int id, @RequestBody ToolRequestDto req, Principal principal) {
        return new ToolResponseDto(toolService.updateTool(id, req.serialNumber(), req.status(), req.condition(), req.typeId(),
                principal.getName()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable int id, Principal principal) {
        toolService.removeTool(id, principal.getName());
    }

    @PostMapping("/{toolId}/verification")
    public ToolResponseDto verifyToolReady(@PathVariable("toolId") int toolId,
            @RequestBody ToolVerificationRequestDto request, Principal principal) {
        return new ToolResponseDto(toolService.verifyToolReady(toolId, request, principal.getName()));
    }

    @GetMapping("/{toolId}/notes")
    public List<ToolNoteResponseDto> getToolNotes(@PathVariable("toolId") int toolId, Principal principal) {
        return toolService.describeToolNotes(toolId, principal.getName());
    }

    @GetMapping("/{toolId}/availability")
    @ResponseStatus(HttpStatus.OK)
    public boolean isAvailable(
      @PathVariable int toolId,
      @RequestParam LocalDate startDate,
      @RequestParam LocalDate endDate) {

        return toolService.isAvailable(toolId, java.sql.Date.valueOf(startDate), java.sql.Date.valueOf(endDate));
    }
}
