import { ProjectStatusLabelPipe, RoleLabelPipe, TaskPriorityLabelPipe, TaskStatusLabelPipe } from './label.pipes';
import { TASK_STATUS_LABELS, toOptions } from '../utils/labels';

describe('pipes de libellés', () => {
  it('traduisent les valeurs de l’API en français', () => {
    expect(new TaskStatusLabelPipe().transform('IN_PROGRESS')).toBe('En cours');
    expect(new TaskPriorityLabelPipe().transform('URGENT')).toBe('Urgente');
    expect(new ProjectStatusLabelPipe().transform('ARCHIVED')).toBe('Archivé');
    expect(new RoleLabelPipe().transform('PROJECT_MANAGER')).toBe('Chef de projet');
  });

  it('toOptions conserve l’ordre demandé', () => {
    expect(toOptions(TASK_STATUS_LABELS, ['DONE', 'TODO'])).toEqual([
      { value: 'DONE', label: 'Terminée' },
      { value: 'TODO', label: 'À faire' },
    ]);
  });
});
