import { CdkDragDrop } from '@angular/cdk/drag-drop';
import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { of, throwError } from 'rxjs';
import { Task, TaskStatus } from '../../core/models/task.model';
import { AuthService } from '../../core/services/auth.service';
import { NotifyService } from '../../core/services/notify.service';
import { TaskService } from '../../core/services/task.service';
import { KanbanBoardComponent } from './kanban-board.component';

const task = (id: number, status: TaskStatus): Task => ({
  id, title: `Tâche ${id}`, description: null, status, priority: 'HIGH', dueDate: null, projectId: 1,
  projectName: 'Projet', assignee: { id: 9, fullName: 'Mehdi Jlassi', email: 'm@test.tn', role: 'TEAM_MEMBER', jobTitle: null },
  createdBy: { id: 1, fullName: 'Sana Trabelsi', email: 's@test.tn', role: 'PROJECT_MANAGER', jobTitle: null },
  overdue: false, createdAt: '', updatedAt: '', completedAt: null,
});

describe('KanbanBoardComponent (logique de glisser-déposer)', () => {
  const taskService = { search: jest.fn(), changeStatus: jest.fn() };
  const notify = { httpError: jest.fn(), success: jest.fn() };
  let component: KanbanBoardComponent;

  beforeEach(() => {
    jest.clearAllMocks();
    taskService.search.mockReturnValue(of([task(1, 'TODO'), task(2, 'IN_PROGRESS')]));
    TestBed.configureTestingModule({
      providers: [
        KanbanBoardComponent,
        { provide: TaskService, useValue: taskService },
        { provide: NotifyService, useValue: notify },
        { provide: MatDialog, useValue: {} },
        { provide: AuthService, useValue: { currentUser: () => ({ id: 9 }), canManageProjects: () => false } },
      ],
    });
    component = TestBed.inject(KanbanBoardComponent);
    component.load();
  });

  const dropEvent = (from: TaskStatus, to: TaskStatus) => {
    const board = component.board();
    return {
      previousContainer: { data: board[from] },
      container: { data: board[to] },
      previousIndex: 0,
      currentIndex: 0,
    } as unknown as CdkDragDrop<Task[]>;
  };

  it('range les tâches par colonne de statut', () => {
    expect(component.board().TODO.length).toBe(1);
    expect(component.board().IN_PROGRESS.length).toBe(1);
    expect(component.total()).toBe(2);
  });

  it('déplace la carte et enregistre le nouveau statut', () => {
    taskService.changeStatus.mockReturnValue(of(task(1, 'IN_PROGRESS')));
    component.drop(dropEvent('TODO', 'IN_PROGRESS'), 'IN_PROGRESS');
    expect(taskService.changeStatus).toHaveBeenCalledWith(1, 'IN_PROGRESS');
    expect(component.board().TODO.length).toBe(0);
    expect(component.board().IN_PROGRESS.length).toBe(2);
  });

  it('remet la carte à sa place si le serveur refuse (403)', () => {
    taskService.changeStatus.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 403 })));
    component.drop(dropEvent('IN_PROGRESS', 'DONE'), 'DONE');
    expect(component.board().DONE.length).toBe(0);
    expect(component.board().IN_PROGRESS.length).toBe(1);
    expect(notify.httpError).toHaveBeenCalled();
  });

  it('n’autorise le déplacement que des tâches affectées à un membre', () => {
    expect(component.canDrag(task(1, 'TODO'))).toBe(true);
    expect(component.canDrag({ ...task(3, 'TODO'), assignee: null })).toBe(false);
  });
});
