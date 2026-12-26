/** Longueurs maximales des champs : identiques aux contraintes de l'API et des colonnes PostgreSQL. */
export const FIELD_LIMITS = {
  personName: 60,
  jobTitle: 80,
  projectName: 120,
  projectDescription: 2000,
  taskTitle: 150,
  taskDescription: 4000,
} as const;

/** Longueur minimale d'un mot de passe (même règle que le backend). */
export const PASSWORD_MIN_LENGTH = 8;

/** Délai avant de relancer une recherche pendant la saisie. */
export const SEARCH_DEBOUNCE_MS = 300;
