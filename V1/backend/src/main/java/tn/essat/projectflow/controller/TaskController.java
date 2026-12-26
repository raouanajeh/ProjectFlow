package tn.essat.projectflow.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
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
import tn.essat.projectflow.dto.task.AssignTaskRequest;
import tn.essat.projectflow.dto.task.TaskRequest;
import tn.essat.projectflow.dto.task.TaskResponse;
import tn.essat.projectflow.dto.task.UpdateTaskStatusRequest;
import tn.essat.projectflow.service.TaskService;

@RestController
@RequestMapping("/api/tasks")
@Tag(name = "Tâches")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    @Operation(summary = "Rechercher et filtrer les tâches visibles")
    public List<TaskResponse> search(@RequestParam(required = false) String search,
                                     @RequestParam(required = false) String status,
                                     @RequestParam(required = false) String priority,
                                     @RequestParam(required = false) Long projectId,
                                     @RequestParam(required = false) Long assigneeId,
                                     @RequestParam(required = false)
                                     @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueFrom,
                                     @RequestParam(required = false)
                                     @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueTo,
                                     @RequestParam(required = false) Boolean overdue) {
        return taskService.searchTasks(search, status, priority, projectId, assigneeId, dueFrom, dueTo, overdue);
    }

    @GetMapping("/{id}")
    public TaskResponse get(@PathVariable Long id) {
        return taskService.getTask(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer une tâche")
    public TaskResponse create(@Valid @RequestBody TaskRequest request) {
        return taskService.createTask(request.title(), request.description(), request.priority(),
                request.status(), request.dueDate(), request.projectId(), request.assigneeId());
    }

    @PutMapping("/{id}")
    public TaskResponse update(@PathVariable Long id, @Valid @RequestBody TaskRequest request) {
        return taskService.updateTask(id, request.title(), request.description(), request.priority(),
                request.status(), request.dueDate(), request.assigneeId());
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Changer le statut d'une tâche")
    public TaskResponse changeStatus(@PathVariable Long id, @Valid @RequestBody UpdateTaskStatusRequest request) {
        return taskService.changeStatus(id, request.status());
    }

    @PatchMapping("/{id}/assignee")
    @Operation(summary = "Affecter une tâche à un membre")
    public TaskResponse assign(@PathVariable Long id, @RequestBody AssignTaskRequest request) {
        return taskService.assignTask(id, request.assigneeId());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        taskService.deleteTask(id);
    }
}
