import { Injectable, NotFoundException } from '@nestjs/common';
import { PrismaService } from '../prisma/prisma.service.js';
import { PaginationQueryDto } from '../../common/dto/pagination-query.dto.js';
import { Paginated } from '../../common/dto/paginated-response.dto.js';

@Injectable()
export class LeaderboardService {
  constructor(private readonly prismaService: PrismaService) {}

  // shortcut: indexed Postgres query; add Redis ZSET or short cache if leaderboard read QPS saturates DB
  async findLeaderboard(dto: PaginationQueryDto) {
    const [entries, total] = await Promise.all([
      this.prismaService.userStats.findMany({
        select: {
          userId: true,
          xp: true,
          currentStreak: true,
          user: {
            select: {
              username: true,
              nickname: true,
            },
          },
        },
        orderBy: [{ xp: 'desc' }, { userId: 'asc' }],
        skip: dto.skip,
        take: dto.limit,
      }),
      this.prismaService.userStats.count(),
    ]);

    const items = entries.map(({ userId, xp, currentStreak, user }, index) => ({
      rank: dto.skip + index + 1,
      userId,
      username: user.username,
      nickname: user.nickname,
      xp,
      currentStreak,
    }));

    return new Paginated(items, total, dto.page, dto.limit);
  }

  async findUserRank(userId: string) {
    const stats = await this.prismaService.userStats.findUnique({
      where: { userId },
      select: {
        userId: true,
        xp: true,
        currentStreak: true,
        user: {
          select: {
            username: true,
            nickname: true,
          },
        },
      },
    });

    if (!stats) {
      throw new NotFoundException('User stats not found');
    }

    const higherRankedCount = await this.prismaService.userStats.count({
      where: {
        OR: [{ xp: { gt: stats.xp } }, { xp: stats.xp, userId: { lt: userId } }],
      },
    });

    return {
      rank: higherRankedCount + 1,
      userId: stats.userId,
      username: stats.user.username,
      nickname: stats.user.nickname,
      xp: stats.xp,
      currentStreak: stats.currentStreak,
    };
  }
}
