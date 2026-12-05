import { ConflictException, Injectable, NotFoundException } from '@nestjs/common';
import { UpdateProfileDto } from './dto/update-profile.dto.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { StreaksService } from '../streaks/streaks.service.js';
import { DAY_MS, toUtcDay } from '../../common/utils/day.util.js';
import { Prisma } from '../../generated/prisma/client.js';

@Injectable()
export class UsersService {
  constructor(
    private readonly prismaService: PrismaService,
    private readonly streaksService: StreaksService,
  ) {}

  async findUserProfile(userId: string) {
    const user = await this.prismaService.user.findUnique({
      where: { id: userId },
      select: {
        id: true,
        username: true,
        nickname: true,
        email: true,
        role: true,
        createdAt: true,
        stats: {
          select: {
            xp: true,
            energy: true,
            gems: true,
            currentStreak: true,
            longestStreak: true,
            lastStreakDate: true,
          },
        },
        inventory: true,
        achievements: {
          select: {
            unlockedAt: true,
            achievement: {
              select: {
                code: true,
                name: true,
                description: true,
              },
            },
          },
          orderBy: { unlockedAt: 'asc' },
        },
      },
    });

    if (!user) {
      throw new NotFoundException('User not found');
    }

    const yesterday = new Date(toUtcDay(new Date()).getTime() - DAY_MS);

    if (
      user.stats &&
      user.stats.currentStreak > 0 &&
      user.stats.lastStreakDate &&
      user.stats.lastStreakDate.getTime() < yesterday.getTime()
    ) {
      const reconciled = await this.streaksService.reconcileUserStreak(userId);
      user.stats.currentStreak = reconciled.currentStreak;
      user.stats.longestStreak = reconciled.longestStreak;
      user.stats.lastStreakDate = reconciled.lastStreakDate;

      if (user.inventory && reconciled.streakFreeze !== undefined) {
        user.inventory.streakFreeze = reconciled.streakFreeze;
      }
    }

    return {
      ...user,
      stats: user.stats
        ? {
            xp: user.stats.xp,
            energy: user.stats.energy,
            gems: user.stats.gems,
            currentStreak: user.stats.currentStreak,
            longestStreak: user.stats.longestStreak,
            lastStreakDate: user.stats.lastStreakDate
              ? user.stats.lastStreakDate.toISOString().slice(0, 10)
              : null,
          }
        : null,
    };
  }

  async updateUserProfile(userId: string, dto: UpdateProfileDto) {
    try {
      await this.prismaService.user.update({
        where: { id: userId },
        data: {
          username: dto.username?.trim().toLowerCase(),
          nickname: dto.nickname?.trim(),
        },
        select: { id: true },
      });
    } catch (error) {
      if (error instanceof Prisma.PrismaClientKnownRequestError) {
        if (error.code === 'P2002') {
          throw new ConflictException('Username already taken');
        }

        if (error.code === 'P2025') {
          throw new NotFoundException('User not found');
        }
      }

      throw error;
    }

    return this.findUserProfile(userId);
  }
}
