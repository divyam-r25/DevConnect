package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.*;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillResolver skillResolver
    ) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll().stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long projectId) {
        validatePositiveId(projectId, "projectId");
        return toResponseDTO(findProjectOrThrow(projectId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        validatePositiveId(developerId, "developerId");
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer not found with id: " + developerId);
        }
        return projectRepository.findProjectsByDeveloperId(developerId).stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new BadRequestException("skill query parameter is required and must not be blank");
        }
        return projectRepository.findProjectsBySkill(skill.trim()).stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new BadRequestException("Request body must not be null");
        }
        validateRequiredFields(requestDTO.getTitle(), requestDTO.getDescription(), requestDTO.getOwnerId());

        Developer owner = findDeveloperOrThrow(requestDTO.getOwnerId(), "ownerId");
        String trimmedTitle = requestDTO.getTitle().trim();

        if (projectRepository.existsByTitleIgnoreCaseAndOwnerDeveloperId(trimmedTitle, owner.getDeveloperId())) {
            throw new ConflictException("Owner " + owner.getDeveloperId()
                    + " already has a project titled '" + trimmedTitle + "'");
        }

        Project project = new Project();
        project.setTitle(trimmedTitle);
        project.setDescription(requestDTO.getDescription().trim());
        project.setStatus(requestDTO.getStatus() != null ? requestDTO.getStatus() : ProjectStatus.OPEN);
        project.setOwner(owner);
        project.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));
        project.setMembers(buildMembers(project, requestDTO.getMembers()));

        Project saved = projectRepository.save(project);
        return toResponseDTO(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO requestDTO) {
        validatePositiveId(projectId, "projectId");
        if (requestDTO == null) {
            throw new BadRequestException("Request body must not be null");
        }
        validateRequiredFields(requestDTO.getTitle(), requestDTO.getDescription(), requestDTO.getOwnerId());
        if (requestDTO.getStatus() == null) {
            throw new BadRequestException("status is required for full update");
        }

        Project existing = findProjectOrThrow(projectId);
        Developer owner = findDeveloperOrThrow(requestDTO.getOwnerId(), "ownerId");
        String trimmedTitle = requestDTO.getTitle().trim();

        if (projectRepository.existsByTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                trimmedTitle, owner.getDeveloperId(), projectId)) {
            throw new ConflictException("Owner " + owner.getDeveloperId()
                    + " already has a project titled '" + trimmedTitle + "'");
        }

        existing.setTitle(trimmedTitle);
        existing.setDescription(requestDTO.getDescription().trim());
        existing.setStatus(requestDTO.getStatus());
        existing.setOwner(owner);
        existing.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));
        replaceMembers(existing, requestDTO.getMembers());

        Project saved = projectRepository.save(existing);
        return toResponseDTO(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO partialUpdateProject(Long projectId, PatchProjectRequestDTO requestDTO) {
        validatePositiveId(projectId, "projectId");
        if (requestDTO == null) {
            throw new BadRequestException("Request body must not be null");
        }

        Project existing = findProjectOrThrow(projectId);

        if (requestDTO.getTitle() != null && requestDTO.getTitle().isBlank()) {
            throw new BadRequestException("title must not be blank");
        }
        if (requestDTO.getDescription() != null && requestDTO.getDescription().isBlank()) {
            throw new BadRequestException("description must not be blank");
        }

        Developer targetOwner = existing.getOwner();
        if (requestDTO.getOwnerId() != null) {
            validatePositiveId(requestDTO.getOwnerId(), "ownerId");
            targetOwner = findDeveloperOrThrow(requestDTO.getOwnerId(), "ownerId");
        }

        String targetTitle = requestDTO.getTitle() != null
                ? requestDTO.getTitle().trim()
                : existing.getTitle();

        if (projectRepository.existsByTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                targetTitle, targetOwner.getDeveloperId(), projectId)) {
            throw new ConflictException("Owner " + targetOwner.getDeveloperId()
                    + " already has a project titled '" + targetTitle + "'");
        }

        existing.setTitle(targetTitle);
        if (requestDTO.getDescription() != null) {
            existing.setDescription(requestDTO.getDescription().trim());
        }
        if (requestDTO.getStatus() != null) {
            existing.setStatus(requestDTO.getStatus());
        }
        if (requestDTO.getOwnerId() != null) {
            existing.setOwner(targetOwner);
        }
        if (requestDTO.getSkills() != null) {
            existing.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));
        }
        if (requestDTO.getMembers() != null) {
            replaceMembers(existing, requestDTO.getMembers());
        }

        Project saved = projectRepository.save(existing);
        return toResponseDTO(saved);
    }

    @Override
    @Transactional
    public void deleteProject(Long projectId) {
        validatePositiveId(projectId, "projectId");
        if (!projectRepository.existsById(projectId)) {
            throw new ResourceNotFoundException("Project not found with id: " + projectId);
        }
        projectRepository.deleteById(projectId);
    }

    private Project findProjectOrThrow(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));
    }

    private Developer findDeveloperOrThrow(Long developerId, String fieldName) {
        validatePositiveId(developerId, fieldName);
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));
    }

    private void validatePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new BadRequestException(fieldName + " must be a positive number");
        }
    }

    private void validateRequiredFields(String title, String description, Long ownerId) {
        if (title == null || title.isBlank()) {
            throw new BadRequestException("title is required and must not be blank");
        }
        if (description == null || description.isBlank()) {
            throw new BadRequestException("description is required and must not be blank");
        }
        validatePositiveId(ownerId, "ownerId");
    }

    private void replaceMembers(Project project, List<ProjectMemberRequestDTO> memberDTOs) {
        project.getMembers().clear();
        // Flush orphan removals before re-inserting so uc_project_memner unique constraint is respected
        projectRepository.flush();
        List<ProjectMember> rebuilt = buildMembers(project, memberDTOs);
        project.getMembers().addAll(rebuilt);
    }

    private List<ProjectMember> buildMembers(Project project, List<ProjectMemberRequestDTO> memberDTOs) {
        if (memberDTOs == null || memberDTOs.isEmpty()) {
            return new ArrayList<>();
        }

        Map<Long, MemberRole> deduplicated = new LinkedHashMap<>();
        for (ProjectMemberRequestDTO dto : memberDTOs) {
            if (dto == null || dto.getDeveloperId() == null) {
                throw new BadRequestException("Each project member entry must include a valid developerId");
            }
            validatePositiveId(dto.getDeveloperId(), "member developerId");
            MemberRole role = dto.getMemberRole() != null ? dto.getMemberRole() : MemberRole.CONTRIBUTOR;
            deduplicated.put(dto.getDeveloperId(), role);
        }

        List<ProjectMember> members = new ArrayList<>();
        for (Map.Entry<Long, MemberRole> entry : deduplicated.entrySet()) {
            Developer dev = findDeveloperOrThrow(entry.getKey(), "member developerId");
            ProjectMember member = new ProjectMember();
            member.setProject(project);
            member.setDeveloper(dev);
            member.setMemberRole(entry.getValue());
            members.add(member);
        }
        return members;
    }

    private ProjectResponseDTO toResponseDTO(Project project) {
        ProjectResponseDTO dto = new ProjectResponseDTO();
        dto.setProjectId(project.getProjectId());
        dto.setTitle(project.getTitle());
        dto.setDescription(project.getDescription());
        dto.setStatus(project.getStatus());
        dto.setCreatedAt(project.getCreatedAt());
        dto.setUpdatedAt(project.getUpdatedAt());

        if (project.getOwner() != null) {
            dto.setOwnerId(project.getOwner().getDeveloperId());
            dto.setOwnerName(project.getOwner().getName());
        }
        if (project.getSkills() != null) {
            dto.setSkills(project.getSkills().stream()
                    .map(Skill::getName)
                    .toList());
        }
        if (project.getMembers() != null) {
            dto.setMembers(project.getMembers().stream()
                    .map(m -> new ProjectMemberSummaryDTO(
                            m.getDeveloper().getDeveloperId(),
                            m.getDeveloper().getName(),
                            m.getMemberRole(),
                            m.getJoinedAt()))
                    .toList());
        }
        return dto;
    }
}
