package tn.essat.projectflow.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Projet piloté par un responsable (owner) et réalisé par des membres.
 */
@Entity
@Table(name = "projects")
public class Project extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate deadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProjectStatus status = ProjectStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProjectMember> members = new ArrayList<>();

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Task> tasks = new ArrayList<>();

    public boolean isOwnedBy(User user) {
        return owner != null && user != null && Objects.equals(owner.getId(), user.getId());
    }

    public boolean hasMember(User user) {
        return user != null && members.stream()
                .anyMatch(member -> Objects.equals(member.getUser().getId(), user.getId()));
    }

    /** Une tâche peut être affectée au responsable ou à un membre du projet. */
    public boolean acceptsAssignee(User user) {
        return isOwnedBy(user) || hasMember(user);
    }

    public boolean isArchived() {
        return status == ProjectStatus.ARCHIVED;
    }

    /** Date limite dépassée alors que le projet n'est ni terminé ni archivé. */
    public boolean isOverdue(LocalDate today) {
        return deadline.isBefore(today) && status != ProjectStatus.COMPLETED && !isArchived();
    }

    public long countCompletedTasks() {
        return tasks.stream().filter(task -> task.getStatus().isCompleted()).count();
    }

    public void addMember(ProjectMember member) {
        members.add(member);
        member.setProject(this);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public ProjectStatus getStatus() { return status; }
    public void setStatus(ProjectStatus status) { this.status = status; }
    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }
    public List<ProjectMember> getMembers() { return members; }
    public List<Task> getTasks() { return tasks; }
}
