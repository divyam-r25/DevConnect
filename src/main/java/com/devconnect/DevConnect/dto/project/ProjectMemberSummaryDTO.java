package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;

import java.time.LocalDateTime;

/**
 * Bounded summary DTO representing a ProjectMember without exposing entity graphs.
 */
public class ProjectMemberSummaryDTO {

    private Long developerId;
    private String developerName;
    private MemberRole memberRole;
    private LocalDateTime joinedAt;

    public ProjectMemberSummaryDTO() {
    }

    public ProjectMemberSummaryDTO(Long developerId, String developerName, MemberRole memberRole, LocalDateTime joinedAt) {
        this.developerId = developerId;
        this.developerName = developerName;
        this.memberRole = memberRole;
        this.joinedAt = joinedAt;
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public void setDeveloperId(Long developerId) {
        this.developerId = developerId;
    }

    public String getDeveloperName() {
        return developerName;
    }

    public void setDeveloperName(String developerName) {
        this.developerName = developerName;
    }

    public MemberRole getMemberRole() {
        return memberRole;
    }

    public void setMemberRole(MemberRole memberRole) {
        this.memberRole = memberRole;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }
}
