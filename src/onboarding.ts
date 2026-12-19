import type { PermissionStatus } from '@/modules/murmure-native';

export type StepId = 'welcome' | 'microphone' | 'notifications' | 'overlay' | 'accessibility' | 'model' | 'done';

export const ONBOARDING_STEPS: StepId[] = ['welcome', 'microphone', 'notifications', 'overlay', 'accessibility', 'model', 'done'];

/** Étapes passables (non bloquantes). */
export const SKIPPABLE_STEPS: ReadonlySet<StepId> = new Set<StepId>(['notifications', 'overlay']);

/**
 * Étapes réellement montrées sur ce téléphone, pour la barre de progression :
 * pas de notifications avant Android 13, pas de modèle si le moteur est déjà prêt.
 */
export function visibleSteps(sdkInt: number, needsModel: boolean): StepId[] {
  return ONBOARDING_STEPS.filter((s) => (s !== 'notifications' || sdkInt >= 33) && (s !== 'model' || needsModel));
}

/**
 * Première étape encore à faire, en ignorant les étapes passables déjà vues/passées ([skipped]).
 * Ordre : welcome → microphone → notifications (API 33+) → overlay → accessibility → model → done.
 * L'aide « paramètres restreints » (API 33+) fait partie de l'étape accessibility : elle ne
 * s'affiche que si Android bloque vraiment l'interrupteur.
 */
export function nextOnboardingStep(
  s: PermissionStatus,
  modelInstalled: boolean,
  seenWelcome: boolean,
  skipped: ReadonlySet<StepId> = new Set()
): StepId {
  if (!seenWelcome) return 'welcome';
  if (!s.microphone) return 'microphone';
  if (s.sdkInt >= 33 && !s.notifications && !skipped.has('notifications')) return 'notifications';
  if (!s.overlay && !skipped.has('overlay')) return 'overlay';
  if (!s.accessibility) return 'accessibility';
  if (!modelInstalled) return 'model';
  return 'done';
}

export function isReady(s: PermissionStatus, modelInstalled: boolean): boolean {
  return s.microphone && s.accessibility && modelInstalled;
}
