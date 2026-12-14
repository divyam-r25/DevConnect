package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;

import java.util.List;

/**
 * Service contract for Project operations using DTOs at the API boundary.
 */
public interface ProjectService {

    List<ProjectResponseDTO> getAllProjects();

    ProjectResponseDTO getProjectById(Long projectId);

    List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId);

    List<ProjectResponseDTO> getProjectsBySkill(String skill);

    ProjectResponseDTO createProject(CreateProjectRequestDTO requestDTO);

    ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO requestDTO);

    ProjectResponseDTO partialUpdateProject(Long projectId, PatchProjectRequestDTO requestDTO);

    void deleteProject(Long projectId);
}
