import { LessonAttemptStatus } from '../../../generated/prisma/client.js';
import type { PrismaService } from '../../prisma/prisma.service.js';
import type { QuestsService } from '../../quests/quests.service.js';
import type { StreaksService } from '../../streaks/streaks.service.js';
import { LessonsService } from './lessons.service.js';

function createMocks() {
  const tx = {
    lessonAttempt: {
      findFirst: vi.fn(),
      update: vi.fn(),
    },
    lessonProgress: {
      createMany: vi.fn(),
    },
    userStats: {
      findUnique: vi.fn(),
      update: vi.fn(),
    },
  };

  const prismaService = {
    runSerializableTransaction: vi
      .fn()
      .mockImplementation(async (fn: (client: typeof tx) => Promise<unknown>) => fn(tx)),
  };

  const streaksService = {
    recordStreakActivity: vi.fn().mockResolvedValue(undefined),
  };

  const questsService = {
    recordQuestProgress: vi.fn().mockResolvedValue(undefined),
  };

  const service = new LessonsService(
    prismaService as unknown as PrismaService,
    streaksService as unknown as StreaksService,
    questsService as unknown as QuestsService,
  );

  return { service, tx, streaksService, questsService };
}

describe('LessonsService', () => {
  describe('finishLessonAttempt', () => {
    it('returns currentStreak and longestStreak on first completion', async () => {
      const { service, tx } = createMocks();
      const finishedAt = new Date('2026-12-01T12:00:00.000Z');

      tx.lessonAttempt.findFirst.mockResolvedValue({
        id: 'attempt-1',
        userId: 'user-1',
        lessonId: 'lesson-1',
        status: LessonAttemptStatus.IN_PROGRESS,
        mistakes: 0,
      });
      tx.lessonProgress.createMany.mockResolvedValue({ count: 1 });
      tx.userStats.update.mockResolvedValue({
        xp: 15,
        energy: 4,
        gems: 30,
        currentStreak: 3,
        longestStreak: 5,
      });
      tx.lessonAttempt.update.mockResolvedValue({
        id: 'attempt-1',
        lessonId: 'lesson-1',
        status: LessonAttemptStatus.COMPLETED,
        mistakes: 0,
        finishedAt,
      });

      const result = await service.finishLessonAttempt('user-1', 'attempt-1', {
        completed: true,
        mistakes: 0,
      });

      expect(result.firstCompletion).toBe(true);
      expect(result.stats).toEqual({
        xp: 15,
        energy: 4,
        gems: 30,
        currentStreak: 3,
        longestStreak: 5,
      });
    });

    it('returns currentStreak and longestStreak on replay', async () => {
      const { service, tx } = createMocks();
      const finishedAt = new Date('2026-12-01T12:00:00.000Z');

      tx.lessonAttempt.findFirst.mockResolvedValue({
        id: 'attempt-2',
        userId: 'user-1',
        lessonId: 'lesson-1',
        status: LessonAttemptStatus.IN_PROGRESS,
        mistakes: 0,
      });
      tx.lessonProgress.createMany.mockResolvedValue({ count: 0 });
      tx.userStats.findUnique.mockResolvedValue({
        xp: 15,
        energy: 3,
        gems: 30,
        currentStreak: 4,
        longestStreak: 5,
      });
      tx.lessonAttempt.update.mockResolvedValue({
        id: 'attempt-2',
        lessonId: 'lesson-1',
        status: LessonAttemptStatus.COMPLETED,
        mistakes: 1,
        finishedAt,
      });

      const result = await service.finishLessonAttempt('user-1', 'attempt-2', {
        completed: true,
        mistakes: 1,
      });

      expect(result.firstCompletion).toBe(false);
      expect(result.rewards).toEqual({ xp: 0, gems: 0 });
      expect(result.stats).toEqual({
        xp: 15,
        energy: 3,
        gems: 30,
        currentStreak: 4,
        longestStreak: 5,
      });
    });

    it('returns currentStreak and longestStreak when attempt is already ended', async () => {
      const { service, tx } = createMocks();
      const finishedAt = new Date('2026-12-01T12:00:00.000Z');

      tx.lessonAttempt.findFirst.mockResolvedValue({
        id: 'attempt-3',
        userId: 'user-1',
        lessonId: 'lesson-1',
        status: LessonAttemptStatus.COMPLETED,
        mistakes: 0,
        finishedAt,
      });
      tx.userStats.findUnique.mockResolvedValue({
        xp: 20,
        energy: 2,
        gems: 35,
        currentStreak: 2,
        longestStreak: 5,
      });

      const result = await service.finishLessonAttempt('user-1', 'attempt-3', {
        completed: true,
        mistakes: 0,
      });

      expect(result.firstCompletion).toBe(false);
      expect(result.stats).toEqual({
        xp: 20,
        energy: 2,
        gems: 35,
        currentStreak: 2,
        longestStreak: 5,
      });
    });
  });
});
