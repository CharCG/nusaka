import { Module } from '@nestjs/common';
import { UsersController } from './users.controller.js';
import { UsersService } from './users.service.js';
import { StreaksModule } from '../streaks/streaks.module.js';

@Module({
  imports: [StreaksModule],
  controllers: [UsersController],
  providers: [UsersService],
})
export class UsersModule {}
