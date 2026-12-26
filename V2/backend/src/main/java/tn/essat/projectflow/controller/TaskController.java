package tn.essat.projectflow.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.essat.projectflow.dto.task.AssignTaskRequest;
import tn.essat.projectflow.dto.task.TaskFilter;
import tn.essat.projectflow.dto.task.TaskRequest;
import tn.essat.projectflow.dto.task.TaskResponse;
import tn.essat.projectflow.dto.task.UpdateTaskStatusRequest;
import tn.essat.projectflow.service.TaskCommandService;
import tn.essat.projectflow.service.TaskQueryService;
import tn.essat.projectflow.service.TaskWorkflowService;

@RestController
@RequestMapping("/api/tasks")
@Tag(name = "Tâches")
public class TaskController {

    private final TaskQueryService queryService;
    private final TaskCommandService commandService;
    private final TaskWorkflowService workflowService;

    public TaskController(TaskQueryService queryService, TaskCommandService commandService,
                          TaskWorkflowService workflowService) {
        this.queryService = queryService;
        this.commandService = commandService;
        this.workflowService = workflowService;
    }

    @GetMapping
    @Operation(summary = "Rechercher et filtrer les tâches visibles")
    public List<TaskResponse> search(@ParameterObject @ModelAttribute TaskFilter filter) {
        return queryService.search(filter);
    }

    @GetMapping("/{id}")
    public TaskResponse get(@PathVariable Long id) {
        return queryService.getTask(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer une tâche")
    public TaskResponse create(@Valid @RequestBody TaskRequest request) {
        return commandService.create(request);
    }

    @PutMapping("/{id}")
    public TaskResponse update(@PathVariable Long id, @Valid @RequestBody TaskRequest request) {
        return commandService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Changer le statut d'une tâche")
    public TaskResponse changeStatus(@PathVariable Long id, @Valid @RequestBody UpdateTaskStatusRequest request) {
        return workflowService.changeStatus(id, request.status());
    }

    @PatchMapping("/{id}/assignee")
    @Operation(summary = "Affecter une tâche à un membre")
    public TaskResponse assign(@PathVariable Long id, @RequestBody AssignTaskRequest request) {
        return workflowService.assign(id, request.assigneeId());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        commandService.delete(id);
    }
}
