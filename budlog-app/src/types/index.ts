export type FeedingType = "BREAST_DIRECT" | "BREAST_BOTTLE" | "FORMULA_BOTTLE";
export type BreastSide = "LEFT" | "RIGHT" | "BOTH";
export type DiaperType = "PEE" | "POOP" | "BOTH";
export type TaskStatus = "TODO" | "DONE" | "CANCELED";
export type TaskRecurrenceType = "ONCE" | "DAILY" | "WEEKLY";
export type TaskRecurrenceScope = "OCCURRENCE" | "SERIES";
export type EventType = "VACCINE" | "DOCUMENT" | "MOMENT" | "OTHER";

export interface Baby {
  id: number;
  name: string;
  birthTime: string;
  timezone: string;
  note?: string;
  ageDayNumber: number;
  ageDurationDays: number;
  ageDurationHours: number;
  ageMonths: number;
  ageRemainingDays: number;
}

export interface BabyInput {
  name: string;
  birthTime: string;
  timezone: string;
  note?: string;
}

export interface Milestone {
  id?: number;
  code: string;
  system: boolean;
  title: string;
  targetTime: string;
  daysDifference: number;
  note?: string;
}

export interface MilestoneInput {
  clientRequestId: string;
  title: string;
  targetTime: string;
  note?: string;
}

export interface FeedingRecord {
  id: number;
  clientRequestId: string;
  feedingType: FeedingType;
  breastSide?: BreastSide;
  startTime: string;
  endTime?: string;
  amountMl?: number;
  note?: string;
  durationMinutes?: number;
  minutesSincePrevious?: number;
  nextExpectedTime: string;
}

export interface FeedingInput {
  clientRequestId: string;
  feedingType: FeedingType;
  breastSide?: BreastSide;
  startTime: string;
  endTime?: string;
  amountMl?: number;
  note?: string;
}

export interface MilkStorageRecord {
  id: number;
  clientRequestId: string;
  storedAt: string;
  amountMl: number;
  note?: string;
}

export interface MilkStorageInput {
  clientRequestId: string;
  storedAt: string;
  amountMl: number;
  note?: string;
}

export interface DiaperRecord {
  id: number;
  clientRequestId: string;
  recordType: DiaperType;
  recordTime: string;
  note?: string;
}

export interface DiaperInput {
  clientRequestId: string;
  recordType: DiaperType;
  recordTime: string;
  note?: string;
}

export interface WeightRecord {
  id: number;
  clientRequestId: string;
  measuredAt: string;
  recordDate: string;
  weightKg: number;
  note?: string;
}

export interface WeightInput {
  clientRequestId: string;
  measuredAt: string;
  weightKg: number;
  note?: string;
}

export interface EventRecord {
  id: number;
  clientRequestId: string;
  eventType: EventType;
  title: string;
  occurredAt: string;
  note?: string;
}

export interface EventInput {
  clientRequestId: string;
  eventType: EventType;
  title: string;
  occurredAt: string;
  note?: string;
}

export interface TodoTask {
  id: number;
  clientRequestId: string;
  title: string;
  description?: string;
  dueTime: string;
  remindTime?: string;
  recurrenceType: TaskRecurrenceType;
  nextOccurrenceCreated: boolean;
  status: TaskStatus;
  completedAt?: string;
  overdue: boolean;
  reminderDue: boolean;
}

export interface TaskInput {
  clientRequestId: string;
  title: string;
  description?: string;
  dueTime: string;
  remindTime?: string;
  recurrenceType: TaskRecurrenceType;
}

export interface AppSetting {
  defaultFeedingIntervalMin: number;
  feedingIntervalAnchor: "START";
  reminderSoundEnabled: boolean;
  reminderVibrateEnabled: boolean;
}

export interface WhiteNoiseTrack {
  id: string;
  name: string;
  format: "MP3";
  sizeBytes: number;
  streamUrl: string;
}

export interface WhiteNoisePlaylist {
  id: string;
  name: string;
  tracks: WhiteNoiseTrack[];
}

export interface DailySummary {
  feedingCount: number;
  bottleAmountMl: number;
  directFeedingMinutes: number;
  milkStorageCount: number;
  storedMilkAmountMl: number;
  peeCount: number;
  poopCount: number;
  weightKg?: number;
  eventCount: number;
}

export interface TimelineItem {
  id: number;
  category: "FEEDING" | "DIAPER" | "MILK_STORAGE" | "TASK" | "WEIGHT" | "EVENT";
  recordType: string;
  eventTime: string;
  title: string;
  subtitle?: string;
  minutesSincePrevious?: number;
}

export interface Timeline {
  date: string;
  summary: DailySummary;
  items: TimelineItem[];
}

export interface TrendDay {
  date: string;
  bottleAmountMl: number;
  bottleCount: number;
  directMinutes: number;
  storedMilkAmountMl: number;
  storageCount: number;
  weightKg?: number | null;
}

export interface Dashboard {
  configured: boolean;
  date?: string;
  baby?: Baby;
  milestones: Milestone[];
  nextMilestone?: Milestone;
  lastFeeding?: FeedingRecord;
  lastFeedingMinutesAgo?: number;
  nextExpectedFeedingTime?: string;
  nextFeedingMinutesRemaining?: number;
  lastPee?: DiaperRecord;
  lastPeeMinutesAgo?: number;
  lastPoop?: DiaperRecord;
  lastPoopMinutesAgo?: number;
  todaySummary: DailySummary;
  tasks: TodoTask[];
  recentTimeline: TimelineItem[];
  settings: AppSetting;
}

export interface PageResult<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export type CalendarCategory = TimelineItem["category"] | "MILESTONE";

export interface CalendarItem {
  key: string;
  id?: number;
  category: CalendarCategory;
  recordType: string;
  date: string;
  eventTime: string;
  title: string;
  subtitle?: string;
  overdue: boolean;
}

export interface CalendarData {
  from: string;
  to: string;
  timezone: string;
  items: CalendarItem[];
}
