package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared helper that resolves skill names to persisted {@link Skill} entities,
 * deduplicating case-insensitively and creating missing skills on demand.
 */
@Component
public class SkillResolver {

    private static final String DEFAULT_CATEGORY = "GENERAL";

    private final SkillRepository skillRepository;

    public SkillResolver(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    public List<Skill> resolveSkills(List<String> skillNames) {
        if (skillNames == null || skillNames.isEmpty()) {
            return new ArrayList<>();
        }

        Map<String, String> uniqueNames = new LinkedHashMap<>();
        for (String raw : skillNames) {
            if (raw != null && !raw.isBlank()) {
                String trimmed = raw.trim();
                uniqueNames.putIfAbsent(trimmed.toLowerCase(), trimmed);
            }
        }

        List<Skill> resolved = new ArrayList<>();
        for (String name : uniqueNames.values()) {
            Skill skill = skillRepository.findByNameIgnoreCase(name)
                    .orElseGet(() -> skillRepository.save(new Skill(name, DEFAULT_CATEGORY)));
            resolved.add(skill);
        }
        return resolved;
    }
}
