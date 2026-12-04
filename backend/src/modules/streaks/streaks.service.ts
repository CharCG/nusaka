import { Injectable, Logger } from '@nestjs/common';
import { Cron } from '@nestjs/schedule';
import { STREAK_PROCESS_BATCH_SIZE, STREAK_PROCESS_CRON } from './streaks.constants.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { Prisma } from '../../generated/prisma/client.js';
import { DAY_MS, toUtcDay } from '../../common/utils/day.util.js';

@Injectable()
export class StreaksService {
  private readonly logger = new Logger(StreaksService.name);

  constructor(private readonly prismaService: PrismaService) {}

  async recordStreakActivity(tx: Prisma.TransactionClient, userId: string, now: Date): Promise<void> {
    const today = toUtcDay(now);

    const { stats } = await this.reconcileMissedDays(tx, userId, today);

    if (stats.lastStreakDate && stats.lastStreakDate.getTime() >= today.getTime()) {
      return;
    }

    const currentStreak = stats.currentStreak + 1;

    await tx.userStats.update({
      where: { userId },
      data: {
        currentStreak,
        longestStreak: Math.max(stats.longestStreak, currentStreak),
        lastStreakDate: today,
      },
    });
  }

  async reconcileUserStreak(userId: string) {
    const today = toUtcDay(new Date());

    return this.prismaService.runSerializableTransaction(async (tx) => {
      const { stats, streakFreeze } = await this.reconcileMissedDays(tx, userId, today);

      return {
        currentStreak: stats.currentStreak,
        longestStreak: stats.longestStreak,
        lastStreakDate: stats.lastStreakDate,
        streakFreeze,
      };
    });
  }

  @Cron(STREAK_PROCESS_CRON, {
    timeZone: 'UTC',
    waitForCompletion: true,
  })
  async processMissedDays() {
    try {
      const today = toUtcDay(new Date());
      const yesterday = new Date(today.getTime() - DAY_MS);

      let lastUserId: string | undefined;

      while (true) {
        const users = await this.prismaService.userStats.findMany({
          where: {
            currentStreak: { gt: 0 },
            lastStreakDate: { lt: yesterday },
            ...(lastUserId ? { userId: { gt: lastUserId } } : {}),
          },
          select: { userId: true },
          orderBy: { userId: 'asc' },
          take: STREAK_PROCESS_BATCH_SIZE,
        });

        if (users.length === 0) {
          break;
        }

        for (const { userId } of users) {
          try {
            await this.prismaService.runSerializableTransaction(async (tx) => {
              await this.reconcileMissedDays(tx, userId, toUtcDay(new Date()));
            });
          } catch (error) {
            this.logger.error(
              `Failed to reconcile streak for user ${userId}`,
              error instanceof Error ? (error.stack ?? error.message) : String(error),
            );
          }
        }

        lastUserId = users[users.length - 1].userId;

        if (users.length < STREAK_PROCESS_BATCH_SIZE) {
          break;
        }
      }
    } catch (error) {
      this.logger.error(
        'Failed to process daily streaks',
        error instanceof Error ? (error.stack ?? error.message) : String(error),
      );
    }
  }

  private async reconcileMissedDays(tx: Prisma.TransactionClient, userId: string, today: Date) {
    const stats = await tx.userStats.findUniqueOrThrow({
      where: { userId },
      select: {
        currentStreak: true,
        longestStreak: true,
        lastStreakDate: true,
      },
    });

    if (!stats.lastStreakDate || stats.currentStreak === 0) {
      return { stats, streakFreeze: undefined };
    }

    const elapsedDays = Math.round((today.getTime() - stats.lastStreakDate.getTime()) / DAY_MS);

    if (elapsedDays <= 1) {
      return { stats, streakFreeze: undefined };
    }

    const missedDays = elapsedDays - 1;

    const inventory = await tx.userInventory.findUniqueOrThrow({
      where: { userId },
      select: { streakFreeze: true },
    });

    const freezesUsed = Math.min(missedDays, inventory.streakFreeze);
    const remainingFreezes = inventory.streakFreeze - freezesUsed;

    if (freezesUsed > 0) {
      await tx.userInventory.update({
        where: { userId },
        data: {
          streakFreeze: { decrement: freezesUsed },
        },
      });
    }

    const streakPreserved = freezesUsed === missedDays;

    const updatedStats = await tx.userStats.update({
      where: { userId },
      data: streakPreserved
        ? {
            lastStreakDate: new Date(today.getTime() - DAY_MS),
          }
        : {
            currentStreak: 0,
          },
      select: {
        currentStreak: true,
        longestStreak: true,
        lastStreakDate: true,
      },
    });

    return { stats: updatedStats, streakFreeze: remainingFreezes };
  }
}
