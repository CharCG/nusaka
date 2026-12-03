import { BadRequestException, ConflictException, Injectable, NotFoundException } from '@nestjs/common';
import { QUEST_LIMIT_BY_PERIOD } from './quests.constants.js';
import { getQuestPeriod, selectPeriodQuests } from './quests.util.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { Prisma, QuestPeriod, type QuestMetric } from '../../generated/prisma/client.js';

@Injectable()
export class QuestsService {
  constructor(private readonly prismaService: PrismaService) {}

  async findAllQuests(userId: string) {
    const now = new Date();
    const dailyPeriod = getQuestPeriod(QuestPeriod.DAILY, now);
    const weeklyPeriod = getQuestPeriod(QuestPeriod.WEEKLY, now);

    const userQuests = this.capQuestsByPeriod(
      await this.ensureAssignedQuests(this.prismaService, userId, dailyPeriod.start, weeklyPeriod.start),
    );

    return userQuests.map((userQuest) => {
      const { quest } = userQuest;
      const period = quest.period === QuestPeriod.DAILY ? dailyPeriod : weeklyPeriod;
      const progress = Math.min(userQuest.progress, quest.target);

      return {
        id: quest.id,
        code: quest.code,
        name: quest.name,
        description: quest.description,
        period: quest.period,
        metric: quest.metric,
        target: quest.target,
        rewardXp: quest.rewardXp,
        rewardGems: quest.rewardGems,
        rewardEnergy: quest.rewardEnergy,
        progress,
        isCompleted: progress >= quest.target,
        isClaimed: userQuest.claimedAt != null,
        resetsAt: period.end,
      };
    });
  }

  async claimQuest(userId: string, questId: string) {
    const quest = await this.prismaService.quest.findUnique({
      where: { id: questId },
      select: {
        id: true,
        period: true,
        target: true,
        rewardXp: true,
        rewardGems: true,
        rewardEnergy: true,
      },
    });

    if (!quest) {
      throw new NotFoundException('Quest not found');
    }

    return this.prismaService.runSerializableTransaction(async (tx) => {
      const now = new Date();
      const { start: periodStart } = getQuestPeriod(quest.period, now);

      const userQuest = await tx.userQuest.findUnique({
        where: {
          userId_questId_periodStart: {
            userId,
            questId,
            periodStart,
          },
        },
        select: {
          progress: true,
          claimedAt: true,
        },
      });

      if (!userQuest) {
        throw new NotFoundException('Quest not found');
      }

      if (userQuest.progress < quest.target) {
        throw new BadRequestException('Quest not completed');
      }

      const claimed = await tx.userQuest.updateMany({
        where: {
          userId,
          questId,
          periodStart,
          progress: { gte: quest.target },
          claimedAt: null,
        },
        data: { claimedAt: now },
      });

      if (claimed.count === 0) {
        throw new ConflictException('Quest already claimed');
      }

      try {
        const stats = await tx.userStats.update({
          where: { userId },
          data: {
            xp: { increment: quest.rewardXp },
            gems: { increment: quest.rewardGems },
            energy: { increment: quest.rewardEnergy },
          },
          select: {
            xp: true,
            gems: true,
            energy: true,
          },
        });

        return {
          questId,
          rewardXp: quest.rewardXp,
          rewardGems: quest.rewardGems,
          rewardEnergy: quest.rewardEnergy,
          stats,
        };
      } catch (error) {
        if (error instanceof Prisma.PrismaClientKnownRequestError && error.code === 'P2025') {
          throw new NotFoundException('User stats not found');
        }

        throw error;
      }
    });
  }

  async recordQuestProgress(
    tx: Prisma.TransactionClient,
    userId: string,
    progress: Partial<Record<QuestMetric, number>>,
    now: Date,
  ) {
    const hasPositiveProgress = Object.values(progress).some((amount) => amount != null && amount > 0);

    if (!hasPositiveProgress) {
      return;
    }

    const dailyStart = getQuestPeriod(QuestPeriod.DAILY, now).start;
    const weeklyStart = getQuestPeriod(QuestPeriod.WEEKLY, now).start;

    const assignedQuests = await this.ensureAssignedQuests(tx, userId, dailyStart, weeklyStart);

    for (const userQuest of assignedQuests) {
      const amount = progress[userQuest.quest.metric];

      if (!amount || amount <= 0) {
        continue;
      }

      await tx.userQuest.update({
        where: { id: userQuest.id },
        data: {
          progress: { increment: amount },
        },
      });
    }
  }

  private async ensureAssignedQuests(
    db: Prisma.TransactionClient,
    userId: string,
    dailyStart: Date,
    weeklyStart: Date,
  ) {
    const findAssignedQuests = () =>
      db.userQuest.findMany({
        where: {
          userId,
          OR: [
            { periodStart: dailyStart, quest: { period: QuestPeriod.DAILY } },
            { periodStart: weeklyStart, quest: { period: QuestPeriod.WEEKLY } },
          ],
        },
        orderBy: [{ quest: { period: 'asc' } }, { quest: { sortOrder: 'asc' } }, { quest: { code: 'asc' } }],
        select: {
          id: true,
          progress: true,
          claimedAt: true,
          quest: {
            select: {
              id: true,
              code: true,
              name: true,
              description: true,
              period: true,
              metric: true,
              target: true,
              rewardXp: true,
              rewardGems: true,
              rewardEnergy: true,
            },
          },
        },
      });

    const existing = await findAssignedQuests();

    const assignedPeriods = new Set(existing.map((item) => item.quest.period));
    const missingPeriods = [QuestPeriod.DAILY, QuestPeriod.WEEKLY].filter((period) => !assignedPeriods.has(period));

    if (missingPeriods.length === 0) {
      return existing;
    }

    const activeQuests = await db.quest.findMany({
      where: {
        isActive: true,
        period: { in: missingPeriods },
      },
      select: {
        id: true,
        period: true,
        metric: true,
      },
    });

    const rowsToCreate: Prisma.UserQuestCreateManyInput[] = [];

    for (const period of missingPeriods) {
      const pool = activeQuests.filter((quest) => quest.period === period);
      const periodStart = period === QuestPeriod.DAILY ? dailyStart : weeklyStart;
      const selected = selectPeriodQuests(pool, userId, period, periodStart, QUEST_LIMIT_BY_PERIOD[period]);

      for (const quest of selected) {
        rowsToCreate.push({
          userId,
          questId: quest.id,
          periodStart,
        });
      }
    }

    if (rowsToCreate.length === 0) {
      return existing;
    }

    await db.userQuest.createMany({
      data: rowsToCreate,
      skipDuplicates: true,
    });

    return findAssignedQuests();
  }

  private capQuestsByPeriod<
    T extends { progress: number; claimedAt: Date | null; quest: { period: QuestPeriod; target: number } },
  >(userQuests: T[]): T[] {
    const capPeriod = (period: QuestPeriod): T[] => {
      const rows = userQuests.filter((item) => item.quest.period === period);
      const limit = QUEST_LIMIT_BY_PERIOD[period];

      if (rows.length <= limit) {
        return rows;
      }

      return [...rows]
        .sort((a, b) => {
          const claimedDiff = Number(b.claimedAt != null) - Number(a.claimedAt != null);
          if (claimedDiff !== 0) {
            return claimedDiff;
          }

          const completedDiff =
            Number(b.progress >= b.quest.target) - Number(a.progress >= a.quest.target);
          if (completedDiff !== 0) {
            return completedDiff;
          }

          const aRatio = Math.min(a.progress, a.quest.target) / Math.max(a.quest.target, 1);
          const bRatio = Math.min(b.progress, b.quest.target) / Math.max(b.quest.target, 1);
          return bRatio - aRatio;
        })
        .slice(0, limit);
    };

    return [...capPeriod(QuestPeriod.DAILY), ...capPeriod(QuestPeriod.WEEKLY)];
  }
}
