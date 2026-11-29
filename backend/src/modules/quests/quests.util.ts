import crypto from 'crypto';
import { QuestPeriod, type QuestMetric } from '../../generated/prisma/client.js';
import { DAY_MS, WEEK_MS, toUtcDay, toUtcWeek } from '../../common/utils/day.util.js';

export function getQuestPeriod(period: QuestPeriod, now: Date) {
  if (period === QuestPeriod.DAILY) {
    const start = toUtcDay(now);

    return {
      start,
      end: new Date(start.getTime() + DAY_MS),
    };
  }

  const start = toUtcWeek(now);

  return {
    start,
    end: new Date(start.getTime() + WEEK_MS),
  };
}

export function selectPeriodQuests<T extends { id: string; metric: QuestMetric }>(
  quests: T[],
  userId: string,
  period: QuestPeriod,
  periodStart: Date,
  limit: number,
): T[] {
  if (quests.length <= limit) {
    return quests;
  }

  const seed = `${userId}:${period}:${periodStart.toISOString()}`;
  const shuffled = quests
    .map((quest) => ({
      quest,
      rank: crypto.createHash('sha256').update(`${seed}:${quest.id}`).digest('hex'),
    }))
    .sort((a, b) => a.rank.localeCompare(b.rank))
    .map(({ quest }) => quest);

  const selected: T[] = [];
  const usedMetrics = new Set<QuestMetric>();
  const remaining: T[] = [];

  for (const quest of shuffled) {
    if (selected.length < limit && !usedMetrics.has(quest.metric)) {
      selected.push(quest);
      usedMetrics.add(quest.metric);
    } else {
      remaining.push(quest);
    }
  }

  for (const quest of remaining) {
    if (selected.length >= limit) {
      break;
    }

    selected.push(quest);
  }

  return selected;
}
