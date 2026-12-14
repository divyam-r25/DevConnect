package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Developer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    Optional<Developer> findByEmailIgnoreCase(String email);

    List<Developer> findByEmailContainingIgnoreCase(String domainName);

    Optional<Developer> findByPhoneNumber(String phoneNumber);

    Optional<Developer> findByEmailIgnoreCaseOrPhoneNumber(String email, String phoneNumber);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByLinkedInURLIgnoreCase(String linkedInURL);

    boolean existsByGithubInURLIgnoreCase(String githubInURL);

    boolean existsByEmailIgnoreCaseAndDeveloperIdNot(String email, Long developerId);

    boolean existsByPhoneNumberAndDeveloperIdNot(String phoneNumber, Long developerId);

    boolean existsByLinkedInURLIgnoreCaseAndDeveloperIdNot(String linkedInURL, Long developerId);

    boolean existsByGithubInURLIgnoreCaseAndDeveloperIdNot(String githubInURL, Long developerId);

    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s WHERE LOWER(s.name) = LOWER(:skillName)")
    List<Developer> findDevelopersBySkill(@Param("skillName") String skillName);

    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s " +
            "WHERE LOWER(s.name) = LOWER(:skillName) " +
            "AND LOWER(d.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<Developer> findDevelopersBySkillAndName(
            @Param("skillName") String skillName,
            @Param("name") String name
    );
}
