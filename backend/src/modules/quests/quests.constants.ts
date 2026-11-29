import { QuestPeriod } from '../../generated/prisma/client.js';

export const QUEST_LIMIT_BY_PERIOD: Record<QuestPeriod, number> = {
  [QuestPeriod.DAILY]: 3,
  [QuestPeriod.WEEKLY]: 5,
};
