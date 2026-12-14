package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillResolver skillResolver) {
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll().stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperByID(Long developerId) {
        validatePositiveId(developerId);
        Developer developer = findDeveloperOrThrow(developerId);
        return toResponseDTO(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill, String name, int count) {
        if (skill == null || skill.isBlank()) {
            throw new BadRequestException("skill query parameter is required and must not be blank");
        }
        if (count < 0) {
            throw new BadRequestException("count must not be negative");
        }

        String trimmedSkill = skill.trim();
        List<Developer> matches = (name != null && !name.isBlank())
                ? developerRepository.findDevelopersBySkillAndName(trimmedSkill, name.trim())
                : developerRepository.findDevelopersBySkill(trimmedSkill);

        return (count > 0 ? matches.stream().limit(count) : matches.stream())
                .map(this::toResponseDTO)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new BadRequestException("Request body must not be null");
        }
        validateRequiredFields(requestDTO.getName(), requestDTO.getEmail(), requestDTO.getPhoneNumber(),
                requestDTO.getBio(), requestDTO.getYearsOfExperience());

        String normalizedEmail = requestDTO.getEmail().trim();
        String normalizedPhone = requestDTO.getPhoneNumber().trim();
        String normalizedLinkedIn = normalizeOptional(requestDTO.getLinkedInUrl());
        String normalizedGitHub = normalizeOptional(requestDTO.getGitHubUrl());

        checkUniqueConstraints(null, normalizedEmail, normalizedPhone, normalizedLinkedIn, normalizedGitHub);

        Developer developer = new Developer();
        developer.setName(requestDTO.getName().trim());
        developer.setEmail(normalizedEmail);
        developer.setPhoneNumber(normalizedPhone);
        developer.setBio(requestDTO.getBio().trim());
        developer.setCity(normalizeOptional(requestDTO.getCity()));
        developer.setYearsOfExperience(requestDTO.getYearsOfExperience());
        developer.setLinkedInURL(normalizedLinkedIn);
        developer.setGithubInURL(normalizedGitHub);
        developer.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));

        Developer saved = developerRepository.save(developer);
        return toResponseDTO(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO requestDTO) {
        validatePositiveId(developerId);
        if (requestDTO == null) {
            throw new BadRequestException("Request body must not be null");
        }
        validateRequiredFields(requestDTO.getName(), requestDTO.getEmail(), requestDTO.getPhoneNumber(),
                requestDTO.getBio(), requestDTO.getYearsOfExperience());

        Developer existing = findDeveloperOrThrow(developerId);

        String normalizedEmail = requestDTO.getEmail().trim();
        String normalizedPhone = requestDTO.getPhoneNumber().trim();
        String normalizedLinkedIn = normalizeOptional(requestDTO.getLinkedInUrl());
        String normalizedGitHub = normalizeOptional(requestDTO.getGitHubUrl());

        checkUniqueConstraints(developerId, normalizedEmail, normalizedPhone, normalizedLinkedIn, normalizedGitHub);

        existing.setName(requestDTO.getName().trim());
        existing.setEmail(normalizedEmail);
        existing.setPhoneNumber(normalizedPhone);
        existing.setBio(requestDTO.getBio().trim());
        existing.setCity(normalizeOptional(requestDTO.getCity()));
        existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        existing.setLinkedInURL(normalizedLinkedIn);
        existing.setGithubInURL(normalizedGitHub);
        existing.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));

        Developer saved = developerRepository.save(existing);
        return toResponseDTO(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO requestDTO) {
        validatePositiveId(developerId);
        if (requestDTO == null) {
            throw new BadRequestException("Request body must not be null");
        }

        Developer existing = findDeveloperOrThrow(developerId);

        validateOptionalNotBlank(requestDTO.getName(), "name");
        validateOptionalNotBlank(requestDTO.getEmail(), "email");
        validateOptionalNotBlank(requestDTO.getPhoneNumber(), "phoneNumber");
        validateOptionalNotBlank(requestDTO.getBio(), "bio");
        validateExperience(requestDTO.getYearsOfExperience());

        String emailToCheck = requestDTO.getEmail() != null ? requestDTO.getEmail().trim() : null;
        String phoneToCheck = requestDTO.getPhoneNumber() != null ? requestDTO.getPhoneNumber().trim() : null;
        String linkedInToCheck = requestDTO.getLinkedInUrl() != null ? normalizeOptional(requestDTO.getLinkedInUrl()) : null;
        String gitHubToCheck = requestDTO.getGitHubUrl() != null ? normalizeOptional(requestDTO.getGitHubUrl()) : null;

        checkUniqueConstraints(developerId, emailToCheck, phoneToCheck, linkedInToCheck, gitHubToCheck);

        if (requestDTO.getName() != null) {
            existing.setName(requestDTO.getName().trim());
        }
        if (emailToCheck != null) {
            existing.setEmail(emailToCheck);
        }
        if (phoneToCheck != null) {
            existing.setPhoneNumber(phoneToCheck);
        }
        if (requestDTO.getBio() != null) {
            existing.setBio(requestDTO.getBio().trim());
        }
        if (requestDTO.getCity() != null) {
            existing.setCity(normalizeOptional(requestDTO.getCity()));
        }
        if (requestDTO.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        }
        if (requestDTO.getLinkedInUrl() != null) {
            existing.setLinkedInURL(linkedInToCheck);
        }
        if (requestDTO.getGitHubUrl() != null) {
            existing.setGithubInURL(gitHubToCheck);
        }
        if (requestDTO.getSkills() != null) {
            existing.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));
        }

        Developer saved = developerRepository.save(existing);
        return toResponseDTO(saved);
    }

    @Override
    @Transactional
    public void deleteDeveloper(Long developerId) {
        validatePositiveId(developerId);
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer not found with id: " + developerId);
        }
        developerRepository.deleteById(developerId);
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));
    }

    private void validatePositiveId(Long id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("developerId must be a positive number");
        }
    }

    private void validateRequiredFields(
            String name,
            String email,
            String phoneNumber,
            String bio,
            Double yearsOfExperience
    ) {
        if (name == null || name.isBlank()) {
            throw new BadRequestException("name is required and must not be blank");
        }
        if (email == null || email.isBlank()) {
            throw new BadRequestException("email is required and must not be blank");
        }
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new BadRequestException("phoneNumber is required and must not be blank");
        }
        if (bio == null || bio.isBlank()) {
            throw new BadRequestException("bio is required and must not be blank");
        }
        validateExperience(yearsOfExperience);
    }

    private void validateOptionalNotBlank(String value, String fieldName) {
        if (value != null && value.isBlank()) {
            throw new BadRequestException(fieldName + " must not be blank");
        }
    }

    private void validateExperience(Double yearsOfExperience) {
        if (yearsOfExperience != null && (yearsOfExperience < 0 || yearsOfExperience > 60)) {
            throw new BadRequestException("yearsOfExperience must be between 0 and 60");
        }
    }

    private void checkUniqueConstraints(
            Long excludedDeveloperId,
            String email,
            String phoneNumber,
            String linkedInURL,
            String githubInURL
    ) {
        boolean emailConflict = email != null && (excludedDeveloperId == null
                ? developerRepository.existsByEmailIgnoreCase(email)
                : developerRepository.existsByEmailIgnoreCaseAndDeveloperIdNot(email, excludedDeveloperId));
        if (emailConflict) {
            throw new ConflictException("A developer with email '" + email + "' already exists");
        }

        boolean phoneConflict = phoneNumber != null && (excludedDeveloperId == null
                ? developerRepository.existsByPhoneNumber(phoneNumber)
                : developerRepository.existsByPhoneNumberAndDeveloperIdNot(phoneNumber, excludedDeveloperId));
        if (phoneConflict) {
            throw new ConflictException("A developer with phone number '" + phoneNumber + "' already exists");
        }

        boolean linkedInConflict = linkedInURL != null && (excludedDeveloperId == null
                ? developerRepository.existsByLinkedInURLIgnoreCase(linkedInURL)
                : developerRepository.existsByLinkedInURLIgnoreCaseAndDeveloperIdNot(linkedInURL, excludedDeveloperId));
        if (linkedInConflict) {
            throw new ConflictException("A developer with LinkedIn URL '" + linkedInURL + "' already exists");
        }

        boolean githubConflict = githubInURL != null && (excludedDeveloperId == null
                ? developerRepository.existsByGithubInURLIgnoreCase(githubInURL)
                : developerRepository.existsByGithubInURLIgnoreCaseAndDeveloperIdNot(githubInURL, excludedDeveloperId));
        if (githubConflict) {
            throw new ConflictException("A developer with GitHub URL '" + githubInURL + "' already exists");
        }
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private DeveloperResponseDTO toResponseDTO(Developer developer) {
        DeveloperResponseDTO dto = new DeveloperResponseDTO();
        dto.setDeveloperId(developer.getDeveloperId());
        dto.setName(developer.getName());
        dto.setEmail(developer.getEmail());
        dto.setBio(developer.getBio());
        dto.setCity(developer.getCity());
        dto.setLinkedInURL(developer.getLinkedInURL());
        dto.setGithubInURL(developer.getGithubInURL());
        dto.setYearsOfExperience(developer.getYearsOfExperience());
        dto.setCreatedAt(developer.getCreatedAt());
        dto.setUpdatedAt(developer.getUpdatedAt());

        if (developer.getSkills() != null) {
            dto.setSkills(developer.getSkills().stream()
                    .map(Skill::getName)
                    .toList());
        }
        if (developer.getOwnedProjects() != null) {
            dto.setOwnedProjectIds(developer.getOwnedProjects().stream()
                    .map(Project::getProjectId)
                    .toList());
        }
        return dto;
    }
}
