import { QuestsService } from './quests.service.js';
import type { PrismaService } from '../prisma/prisma.service.js';
import { QuestMetric, QuestPeriod } from '../../generated/prisma/client.js';

function makeQuestRow(
  id: string,
  period: QuestPeriod,
  metric: QuestMetric,
  target: number,
  progress = 0,
  claimedAt: Date | null = null,
) {
  return {
    id: `uq-${id}`,
    progress,
    claimedAt,
    quest: {
      id,
      code: id.toUpperCase(),
      name: `Quest ${id}`,
      description: null,
      period,
      metric,
      target,
      rewardXp: 10,
      rewardGems: 5,
      rewardEnergy: 0,
    },
  };
}

function createMocks() {
  const prismaService = {
    userQuest: {
      findMany: vi.fn(),
      createMany: vi.fn(),
    },
    quest: {
      findMany: vi.fn(),
    },
  };

  const service = new QuestsService(prismaService as unknown as PrismaService);

  return { service, prismaService };
}

describe('QuestsService', () => {
  it('assigns 3 daily quests and 1 weekly quest when none are assigned yet', async () => {
    const { service, prismaService } = createMocks();

    const pool = [
      { id: 'd1', period: QuestPeriod.DAILY, metric: QuestMetric.LESSONS_COMPLETED },
      { id: 'd2', period: QuestPeriod.DAILY, metric: QuestMetric.PERFECT_LESSONS_COMPLETED },
      { id: 'd3', period: QuestPeriod.DAILY, metric: QuestMetric.STORIES_COMPLETED },
      { id: 'd4', period: QuestPeriod.DAILY, metric: QuestMetric.XP_EARNED },
      { id: 'w1', period: QuestPeriod.WEEKLY, metric: QuestMetric.LESSONS_COMPLETED },
      { id: 'w2', period: QuestPeriod.WEEKLY, metric: QuestMetric.STORIES_COMPLETED },
    ];

    prismaService.userQuest.findMany
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([
        makeQuestRow('d1', QuestPeriod.DAILY, QuestMetric.LESSONS_COMPLETED, 1),
        makeQuestRow('d2', QuestPeriod.DAILY, QuestMetric.PERFECT_LESSONS_COMPLETED, 1),
        makeQuestRow('d3', QuestPeriod.DAILY, QuestMetric.STORIES_COMPLETED, 1),
        makeQuestRow('w1', QuestPeriod.WEEKLY, QuestMetric.LESSONS_COMPLETED, 5),
      ]);
    prismaService.quest.findMany.mockResolvedValueOnce(pool);
    prismaService.userQuest.createMany.mockResolvedValueOnce({ count: 4 });

    const quests = await service.findAllQuests('user-1');

    const createArgs = prismaService.userQuest.createMany.mock.calls[0]?.[0] as {
      data: Array<{ questId: string }>;
    };
    const assignedDaily = createArgs.data.filter((row) => row.questId.startsWith('d'));
    const assignedWeekly = createArgs.data.filter((row) => row.questId.startsWith('w'));

    expect(assignedDaily).toHaveLength(3);
    expect(assignedWeekly).toHaveLength(1);
    expect(quests.filter((q) => q.period === QuestPeriod.DAILY)).toHaveLength(3);
    expect(quests.filter((q) => q.period === QuestPeriod.WEEKLY)).toHaveLength(1);
  });

  it('caps legacy 5 assigned weekly quests down to 1 while keeping 3 daily quests', async () => {
    const { service, prismaService } = createMocks();

    prismaService.userQuest.findMany.mockResolvedValueOnce([
      makeQuestRow('d1', QuestPeriod.DAILY, QuestMetric.LESSONS_COMPLETED, 1, 1),
      makeQuestRow('d2', QuestPeriod.DAILY, QuestMetric.PERFECT_LESSONS_COMPLETED, 2, 0),
      makeQuestRow('d3', QuestPeriod.DAILY, QuestMetric.XP_EARNED, 20, 10),
      makeQuestRow('w1', QuestPeriod.WEEKLY, QuestMetric.LESSONS_COMPLETED, 5, 1),
      makeQuestRow('w2', QuestPeriod.WEEKLY, QuestMetric.LESSONS_COMPLETED, 10, 4),
      makeQuestRow('w3', QuestPeriod.WEEKLY, QuestMetric.STORIES_COMPLETED, 2, 2, new Date('2026-12-02T00:00:00.000Z')),
      makeQuestRow('w4', QuestPeriod.WEEKLY, QuestMetric.XP_EARNED, 100, 50),
      makeQuestRow('w5', QuestPeriod.WEEKLY, QuestMetric.PERFECT_LESSONS_COMPLETED, 3, 0),
    ]);

    const quests = await service.findAllQuests('user-1');

    const daily = quests.filter((q) => q.period === QuestPeriod.DAILY);
    const weekly = quests.filter((q) => q.period === QuestPeriod.WEEKLY);

    expect(daily).toHaveLength(3);
    expect(weekly).toHaveLength(1);
    expect(weekly[0]?.id).toBe('w3');
  });
});
