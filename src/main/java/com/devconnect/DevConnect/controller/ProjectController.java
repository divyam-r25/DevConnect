package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponseDTO>> getAllProjects(
            @RequestParam(required = false) Long developerId
    ) {
        List<ProjectResponseDTO> projects = (developerId != null)
                ? projectService.getProjectsByDeveloperId(developerId)
                : projectService.getAllProjects();
        return ResponseEntity.ok(projects);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponseDTO> getProjectById(@PathVariable Long id) {
        return ResponseEntity.ok(projectService.getProjectById(id));
    }

    @GetMapping("/developer/{developerId}")
    public ResponseEntity<List<ProjectResponseDTO>> getProjectsByDeveloperId(@PathVariable Long developerId) {
        return ResponseEntity.ok(projectService.getProjectsByDeveloperId(developerId));
    }

    @GetMapping("/search")
    public ResponseEntity<List<ProjectResponseDTO>> getProjectsBySkill(@RequestParam String skill) {
        return ResponseEntity.ok(projectService.getProjectsBySkill(skill));
    }

    @PostMapping
    public ResponseEntity<ProjectResponseDTO> createProject(@RequestBody CreateProjectRequestDTO request) {
        ProjectResponseDTO created = projectService.createProject(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProjectResponseDTO> replaceProject(
            @PathVariable Long id,
            @RequestBody UpdateProjectRequestDTO request
    ) {
        return ResponseEntity.ok(projectService.replaceProject(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ProjectResponseDTO> partialUpdateProject(
            @PathVariable Long id,
            @RequestBody PatchProjectRequestDTO request
    ) {
        return ResponseEntity.ok(projectService.partialUpdateProject(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProject(@PathVariable Long id) {
        projectService.deleteProject(id);
        return ResponseEntity.noContent().build();
    }
}
