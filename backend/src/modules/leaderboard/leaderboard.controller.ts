import { Controller, Get, Query, UseGuards } from '@nestjs/common';
import { LeaderboardService } from './leaderboard.service.js';
import { JwtAuthGuard } from '../auth/guards/jwt-auth.guard.js';
import { CurrentUser } from '../../common/decorators/current-user.decorator.js';
import { CurrentUserDto } from '../../common/dto/current-user.dto.js';
import { PaginationQueryDto } from '../../common/dto/pagination-query.dto.js';

@Controller('leaderboard')
@UseGuards(JwtAuthGuard)
export class LeaderboardController {
  constructor(private readonly leaderboardService: LeaderboardService) {}

  @Get()
  findLeaderboard(@Query() dto: PaginationQueryDto) {
    return this.leaderboardService.findLeaderboard(dto);
  }

  @Get('me')
  findUserRank(@CurrentUser() user: CurrentUserDto) {
    return this.leaderboardService.findUserRank(user.id);
  }
}
