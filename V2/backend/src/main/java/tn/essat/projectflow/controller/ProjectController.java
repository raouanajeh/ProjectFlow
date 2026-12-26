package tn.essat.projectflow.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.essat.projectflow.dto.project.AddMemberRequest;
import tn.essat.projectflow.dto.project.MemberResponse;
import tn.essat.projectflow.dto.project.ProjectRequest;
import tn.essat.projectflow.dto.project.ProjectResponse;
import tn.essat.projectflow.entity.ProjectStatus;
import tn.essat.projectflow.service.ProjectMemberService;
import tn.essat.projectflow.service.ProjectService;

@RestController
@RequestMapping("/api/projects")
@Tag(name = "Projets")
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectMemberService memberService;

    public ProjectController(ProjectService projectService, ProjectMemberService memberService) {
        this.projectService = projectService;
        this.memberService = memberService;
    }

    @GetMapping
    @Operation(summary = "Lister les projets visibles")
    public List<ProjectResponse> list(@RequestParam(required = false) String search,
                                      @RequestParam(required = false) ProjectStatus status) {
        return projectService.listProjects(search, status);
    }

    @GetMapping("/{id}")
    public ProjectResponse get(@PathVariable Long id) {
        return projectService.getProject(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un projet (ADMIN ou PROJECT_MANAGER)")
    public ProjectResponse create(@Valid @RequestBody ProjectRequest request) {
        return projectService.createProject(request);
    }

    @PutMapping("/{id}")
    public ProjectResponse update(@PathVariable Long id, @Valid @RequestBody ProjectRequest request) {
        return projectService.updateProject(id, request);
    }

    @PatchMapping("/{id}/archive")
    @Operation(summary = "Archiver un projet")
    public ProjectResponse archive(@PathVariable Long id) {
        return projectService.archiveProject(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        projectService.deleteProject(id);
    }

    @GetMapping("/{id}/members")
    public List<MemberResponse> members(@PathVariable Long id) {
        return memberService.listMembers(id);
    }

    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter un membre au projet")
    public MemberResponse addMember(@PathVariable Long id, @Valid @RequestBody AddMemberRequest request) {
        return memberService.addMember(id, request.userId());
    }

    @DeleteMapping("/{id}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@PathVariable Long id, @PathVariable Long userId) {
        memberService.removeMember(id, userId);
    }
}
