import { StreaksService } from './streaks.service.js';
import { DAY_MS } from '../../common/utils/day.util.js';
import type { PrismaService } from '../prisma/prisma.service.js';
import type { Prisma } from '../../generated/prisma/client.js';

function createMocks() {
  const tx = {
    userStats: {
      findUniqueOrThrow: vi.fn(),
      update: vi.fn(),
    },
    userInventory: {
      findUniqueOrThrow: vi.fn(),
      update: vi.fn(),
    },
  };

  const prismaService = {
    userStats: {
      findMany: vi.fn(),
    },
    runSerializableTransaction: vi
      .fn()
      .mockImplementation(async (fn: (client: typeof tx) => Promise<unknown>) => fn(tx)),
  };

  const service = new StreaksService(prismaService as unknown as PrismaService);

  return { service, prismaService, tx };
}

describe('StreaksService', () => {
  describe('recordStreakActivity', () => {
    it('increments streak and updates longestStreak on a new UTC day', async () => {
      const { service, tx } = createMocks();
      const today = new Date('2026-11-28T10:00:00.000Z');
      const yesterday = new Date('2026-11-27T00:00:00.000Z');

      tx.userStats.findUniqueOrThrow.mockResolvedValue({
        currentStreak: 3,
        longestStreak: 3,
        lastStreakDate: yesterday,
      });

      await service.recordStreakActivity(tx as unknown as Prisma.TransactionClient, 'user-1', today);

      expect(tx.userStats.update).toHaveBeenCalledWith({
        where: { userId: 'user-1' },
        data: {
          currentStreak: 4,
          longestStreak: 4,
          lastStreakDate: new Date('2026-11-28T00:00:00.000Z'),
        },
      });
    });

    it('is a no-op if streak activity was already recorded today', async () => {
      const { service, tx } = createMocks();
      const today = new Date('2026-11-28T10:00:00.000Z');

      tx.userStats.findUniqueOrThrow.mockResolvedValue({
        currentStreak: 4,
        longestStreak: 4,
        lastStreakDate: new Date('2026-11-28T00:00:00.000Z'),
      });

      await service.recordStreakActivity(tx as unknown as Prisma.TransactionClient, 'user-1', today);

      expect(tx.userStats.update).not.toHaveBeenCalled();
    });
  });

  describe('reconcileUserStreak', () => {
    it('preserves streak, decrements freezes, and advances lastStreakDate to yesterday when freezes cover missed days', async () => {
      const { service, tx } = createMocks();
      const now = new Date();
      const today = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()));
      const twoDaysAgo = new Date(today.getTime() - 2 * DAY_MS);
      const yesterday = new Date(today.getTime() - DAY_MS);

      tx.userStats.findUniqueOrThrow.mockResolvedValue({
        currentStreak: 5,
        longestStreak: 5,
        lastStreakDate: twoDaysAgo,
      });
      tx.userInventory.findUniqueOrThrow.mockResolvedValue({ streakFreeze: 2 });
      tx.userStats.update.mockResolvedValue({
        currentStreak: 5,
        longestStreak: 5,
        lastStreakDate: yesterday,
      });

      const result = await service.reconcileUserStreak('user-1');

      expect(tx.userInventory.update).toHaveBeenCalledWith({
        where: { userId: 'user-1' },
        data: { streakFreeze: { decrement: 1 } },
      });
      expect(tx.userStats.update).toHaveBeenCalledWith({
        where: { userId: 'user-1' },
        data: { lastStreakDate: yesterday },
        select: { currentStreak: true, longestStreak: true, lastStreakDate: true },
      });
      expect(result).toEqual({
        currentStreak: 5,
        longestStreak: 5,
        lastStreakDate: yesterday,
        streakFreeze: 1,
      });
    });

    it('resets currentStreak to 0 without overwriting lastStreakDate when freezes are insufficient', async () => {
      const { service, tx } = createMocks();
      const now = new Date();
      const today = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()));
      const fiveDaysAgo = new Date(today.getTime() - 5 * DAY_MS);

      tx.userStats.findUniqueOrThrow.mockResolvedValue({
        currentStreak: 10,
        longestStreak: 10,
        lastStreakDate: fiveDaysAgo,
      });
      tx.userInventory.findUniqueOrThrow.mockResolvedValue({ streakFreeze: 1 });
      tx.userStats.update.mockResolvedValue({
        currentStreak: 0,
        longestStreak: 10,
        lastStreakDate: fiveDaysAgo,
      });

      const result = await service.reconcileUserStreak('user-1');

      expect(tx.userInventory.update).toHaveBeenCalledWith({
        where: { userId: 'user-1' },
        data: { streakFreeze: { decrement: 1 } },
      });
      expect(tx.userStats.update).toHaveBeenCalledWith({
        where: { userId: 'user-1' },
        data: { currentStreak: 0 },
        select: { currentStreak: true, longestStreak: true, lastStreakDate: true },
      });
      expect(result).toEqual({
        currentStreak: 0,
        longestStreak: 10,
        lastStreakDate: fiveDaysAgo,
        streakFreeze: 0,
      });
    });
  });

  describe('processMissedDays', () => {
    it('processes stale users in bounded batches', async () => {
      const { service, prismaService, tx } = createMocks();

      prismaService.userStats.findMany.mockResolvedValueOnce([{ userId: 'user-1' }, { userId: 'user-2' }]);
      tx.userStats.findUniqueOrThrow.mockResolvedValue({
        currentStreak: 0,
        longestStreak: 0,
        lastStreakDate: null,
      });

      await service.processMissedDays();

      expect(prismaService.userStats.findMany).toHaveBeenCalledTimes(1);
      expect(prismaService.runSerializableTransaction).toHaveBeenCalledTimes(2);
    });
  });
});
