// Contrats de l'API Spring Boot (Akili-backend, package services.dto). À garder alignés avec le backend.

export interface Subject {
  code: string;
  label: string;
  /** Nom d'icône Lucide en kebab-case, résolu par `subject-icons.ts`. */
  icon: string;
  color: string;
  sortOrder: number;
  active: boolean;
}

export interface GradeSubject {
  subjectCode: string;
  sortOrder: number;
  defaultSelected: boolean;
}

/** Classe : le code (« 6e », « Terminale ») est aussi le nom affiché. */
export interface Grade {
  code: string;
  sortOrder: number;
  active: boolean;
  subjects: GradeSubject[];
}

export interface Catalog {
  grades: Grade[];
  subjects: Subject[];
}

export type LegalDocumentType = 'TERMS' | 'PRIVACY' | 'PARENTAL_CONSENT';

export interface LegalDocumentSummary {
  id: string;
  type: LegalDocumentType;
  version: string;
  title: string;
  publishedAt: string;
}

export interface LegalDocument extends LegalDocumentSummary {
  content: string;
}

export interface Consent {
  document: LegalDocumentSummary;
  method: 'SIGNUP' | 'IN_APP';
  acceptedAt: string;
}

export interface Profile {
  id: string;
  email: string | null;
  firstName: string | null;
  grade: { code: string } | null;
  subjects: Subject[];
  admin: boolean;
  onboardingRequired: boolean;
  pendingConsents: LegalDocumentSummary[];
  /** Espaces du compte : `student`, `admin`, `specialist_teacher`, `establishment_manager`. */
  roles: AccountRole[];
}

export type AccountRole = 'student' | 'admin' | 'specialist_teacher' | 'establishment_manager';

export interface UpdateProfileRequest {
  firstName?: string;
  gradeCode?: string;
  subjectCodes?: string[];
}

export type QuestionType = 'MULTIPLE_CHOICE' | 'TRUE_FALSE' | 'SHORT_ANSWER';
export type AttemptStatus = 'IN_PROGRESS' | 'COMPLETED' | 'ABANDONED';

/** Séance de révision : générée et corrigée par le backend (IA locale ou n8n). */
export interface SessionSummary {
  id: string;
  notebookId: string;
  subject: Subject | null;
  title: string;
  questionCount: number;
  createdAt: string;
  attemptsCompleted: number;
  bestScorePercent: number | null;
  inProgressAttemptId: string | null;
}

export interface QuizOption {
  key: string;
  text: string;
}

export interface AnswerState {
  answer: string | null;
  correct: boolean | null;
  tries: number;
  hintUsed: boolean;
  revealed: boolean;
  locked: boolean;
  correctAnswer: string | null;
  explanation: string | null;
}

export interface AttemptQuestion {
  id: string;
  position: number;
  type: QuestionType;
  prompt: string;
  options: QuizOption[];
  hasHint: boolean;
  state: AnswerState | null;
}

export interface Attempt {
  id: string;
  session: SessionSummary;
  status: AttemptStatus;
  startedAt: string;
  completedAt: string | null;
  maxTries: number;
  questions: AttemptQuestion[];
}

export interface AnswerResult {
  questionId: string;
  correct: boolean | null;
  tries: number;
  remainingTries: number;
  locked: boolean;
  revealed: boolean;
  correctAnswer: string | null;
  explanation: string | null;
}

export type XpReason = 'QUESTIONS' | 'ATTEMPT_COMPLETED' | 'PERFECT_BONUS' | 'DAILY_STREAK_BONUS' | 'ADMIN_ADJUSTMENT';

export interface Level {
  level: number;
  title: string;
  xpThreshold: number;
}

export interface ProgressSummary {
  totalXp: number;
  level: Level | null;
  nextLevel: Level | null;
  xpToNextLevel: number | null;
  progressPercent: number;
}

export interface Correction {
  questionId: string;
  position: number;
  type: QuestionType;
  prompt: string;
  options: QuizOption[];
  yourAnswer: string | null;
  correct: boolean;
  revealed: boolean;
  hintUsed: boolean;
  correctAnswer: string | null;
  explanation: string | null;
}

export interface XpGain {
  total: number;
  breakdown: { reason: XpReason; label: string; amount: number }[];
  /** Présent quand aucun XP n'est accordé (limite quotidienne de répétitions atteinte). */
  message: string | null;
}

export interface LevelUp {
  previousLevel: number;
  newLevel: number;
  title: string;
}

export interface AttemptResult {
  attemptId: string;
  sessionId: string;
  sessionTitle: string;
  correctCount: number;
  questionCount: number;
  scorePercent: number;
  durationSeconds: number;
  xp: XpGain;
  levelUp: LevelUp | null;
  progress: ProgressSummary;
  corrections: Correction[];
}

export interface XpActivity {
  at: string;
  amount: number;
  reason: XpReason;
  label: string;
  subjectCode: string | null;
  note: string | null;
}

export interface Progress {
  summary: ProgressSummary;
  streak: { current: number; best: number; activeToday: boolean; lastActivityDate: string | null };
  subjects: { subject: Subject; xp: number; attemptsCompleted: number; averageScore: number | null }[];
  last7Days: { date: string; xp: number }[];
  recentActivity: XpActivity[];
  attemptsCompleted: number;
  averageScore: number | null;
}

export interface GameRule {
  key: string;
  value: number;
  description: string;
  defaultValue: number;
  min: number;
  max: number;
}

// Quiz du Studio : tables public.quizzes / quiz_questions, générées par l'Edge Function generate-quiz.
export interface QuizCorrection {
  questionId: string;
  number: number;
  prompt: string;
  options: QuizOption[];
  yourOptionId: string | null;
  correct: boolean;
  correctOptionId: string | null;
  correctAnswer: string | null;
  explanation: string | null;
  hintUsed: boolean;
}

export interface QuizResult {
  quizId: string;
  quizTitle: string;
  correctCount: number;
  questionCount: number;
  scorePercent: number;
  durationSeconds: number;
  xp: XpGain;
  levelUp: LevelUp | null;
  progress: ProgressSummary;
  corrections: QuizCorrection[];
}

export interface QuizResultRequest {
  quizId: string;
  answers: { questionId: string; optionId: string }[];
  hintsUsed: string[];
  durationSeconds: number;
}

export interface AdminStudent {
  userId: string;
  firstName: string | null;
  email: string | null;
  grade: { code: string } | null;
  subjectCount: number;
  totalXp: number;
  level: number;
  sessionsCompleted: number;
  lastActivityAt: string | null;
  registeredAt: string;
  /** Adaptation pédagogique appliquée : l'administration ne voit jamais les besoins cochés. */
  adaptationActive: boolean;
}

export interface AdminStudentDetail {
  student: AdminStudent;
  subjects: Subject[];
  progress: Progress;
  consents: Consent[];
}

export interface AdminStats {
  students: number;
  activeStudentsLast7Days: number;
  sessionsCompletedLast7Days: number;
  quizzesCompletedLast7Days: number;
  studentsByGrade: { gradeCode: string; gradeLabel: string; students: number }[];
}

// --- Établissements (administration) -----------------------------------------------------------

export type StaffRole = 'ESTABLISHMENT_MANAGER' | 'SPECIALIST_TEACHER';

export interface Establishment {
  id: string;
  name: string;
  city: string | null;
  active: boolean;
  staffCount: number;
  studentCount: number;
}

export interface StaffMember {
  id: string;
  role: StaffRole;
  email: string;
  displayName: string | null;
  /** La personne s'est déjà connectée avec cet email. */
  linked: boolean;
  /** Élèves suivis (enseignant spécialisé). */
  studentIds: string[];
}

export interface EstablishmentStudent {
  userId: string;
  firstName: string | null;
  email: string | null;
  gradeCode: string | null;
  adaptationActive: boolean;
}

export interface EstablishmentDetail {
  establishment: Establishment;
  staff: StaffMember[];
  students: EstablishmentStudent[];
}

// --- Adaptation (espace enseignant spécialisé) ---------------------------------------------------

export type ParameterValueType = 'BOOL' | 'INT' | 'ENUM';
export type ParameterScope = 'FRONT' | 'AI' | 'BOTH';

export interface AdaptationParameter {
  key: string;
  label: string;
  description: string | null;
  scope: ParameterScope;
  valueType: ParameterValueType;
  allowedValues: string[] | null;
  min: number | null;
  max: number | null;
  defaultValue: string;
  studentEditable: boolean;
}

export interface AdaptationCatalog {
  families: { code: string; label: string; profiles: { code: string; label: string; description: string | null }[] }[];
  parameters: AdaptationParameter[];
}

export interface TeacherAccount {
  email: string | null;
  displayName: string | null;
  establishments: string[];
}

export interface TeacherStudent {
  userId: string;
  firstName: string | null;
  gradeCode: string | null;
  establishmentName: string | null;
  adaptationEnabled: boolean;
  profileLabels: string[];
}

export interface StudentAdaptation {
  userId: string;
  firstName: string | null;
  gradeCode: string | null;
  enabled: boolean;
  profiles: string[];
  overrides: Record<string, string>;
  /** `source` : DEFAULT, FAMILY:<code>, PROFILE:<code>, TEACHER ou STUDENT. */
  effective: { key: string; value: string; source: string }[];
  signature: string;
  updatedAt: string | null;
}

export interface UpdateStudentAdaptationRequest {
  enabled: boolean;
  profiles: string[];
  overrides: Record<string, string>;
}

export interface AdaptationHistoryEntry {
  changedAt: string;
  changedBy: string | null;
  enabled: boolean;
  profiles: string[];
  overrides: Record<string, string>;
}

// --- Réglages de lecture (tous les élèves) -------------------------------------------------------

export type ReadingValue = boolean | number | string;

export interface ReadingPreferences {
  /** Valeurs à appliquer à l'affichage. */
  values: Record<string, ReadingValue>;
  /** Réglages que l'élève peut changer. */
  editable: {
    key: string;
    label: string;
    description: string | null;
    valueType: ParameterValueType;
    allowedValues: string[] | null;
    min: number | null;
    max: number | null;
    value: ReadingValue;
    /** L'élève a lui-même changé ce réglage. */
    custom: boolean;
  }[];
}
