import { ProjectStatus } from '../../core/models/project.model';
import { TaskPriority, TaskStatus } from '../../core/models/task.model';
import { Role } from '../../core/models/user.model';

/** Libellés français affichés dans l'interface (source unique, utilisée par les pipes et les listes). */
export const TASK_STATUS_LABELS: Record<TaskStatus, string> = {
  TODO: 'À faire',
  IN_PROGRESS: 'En cours',
  REVIEW: 'En revue',
  DONE: 'Terminée',
};

export const TASK_PRIORITY_LABELS: Record<TaskPriority, string> = {
  LOW: 'Basse',
  MEDIUM: 'Moyenne',
  HIGH: 'Haute',
  URGENT: 'Urgente',
};

export const PROJECT_STATUS_LABELS: Record<ProjectStatus, string> = {
  ACTIVE: 'Actif',
  ON_HOLD: 'En pause',
  COMPLETED: 'Terminé',
  ARCHIVED: 'Archivé',
};

export const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'Administrateur',
  PROJECT_MANAGER: 'Chef de projet',
  TEAM_MEMBER: "Membre d'équipe",
};

export interface Option<T> {
  value: T;
  label: string;
}

/** Transforme un dictionnaire de libellés en liste d'options pour les listes déroulantes. */
export function toOptions<T extends string>(labels: Record<T, string>, keys?: T[]): Option<T>[] {
  const values = keys ?? (Object.keys(labels) as T[]);
  return values.map((value) => ({ value, label: labels[value] }));
}
