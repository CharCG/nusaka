import { Module } from '@nestjs/common';
import { APP_GUARD } from '@nestjs/core';
import { AppController } from './app.controller.js';
import { ConfigModule } from '@nestjs/config';
import { ScheduleModule } from '@nestjs/schedule';
import { ThrottlerGuard, ThrottlerModule } from '@nestjs/throttler';
import { PrismaModule } from './modules/prisma/prisma.module.js';
import { AuthModule } from './modules/auth/auth.module.js';
import { MailModule } from './modules/mail/mail.module.js';
import { UsersModule } from './modules/users/users.module.js';
import { LanguagesModule } from './modules/learning/languages/languages.module.js';
import { LessonsModule } from './modules/learning/lessons/lessons.module.js';
import { StoriesModule } from './modules/learning/stories/stories.module.js';
import { StreaksModule } from './modules/streaks/streaks.module.js';
import { RewardsModule } from './modules/rewards/rewards.module.js';
import { ShopModule } from './modules/shop/shop.module.js';
import { QuestsModule } from './modules/quests/quests.module.js';
import { LeaderboardModule } from './modules/leaderboard/leaderboard.module.js';
import { envSchema } from './config/env.config.js';

@Module({
  imports: [
    ConfigModule.forRoot({
      isGlobal: true,
      envFilePath: '.env',
      validate: (env) => envSchema.parse(env),
    }),
    ScheduleModule.forRoot(),
    ThrottlerModule.forRoot([
      {
        ttl: 60_000,
        limit: 60,
      },
    ]),
    PrismaModule,
    AuthModule,
    MailModule,
    UsersModule,
    LanguagesModule,
    LessonsModule,
    StoriesModule,
    StreaksModule,
    RewardsModule,
    ShopModule,
    QuestsModule,
    LeaderboardModule,
  ],
  controllers: [AppController],
  providers: [
    {
      provide: APP_GUARD,
      useClass: ThrottlerGuard,
    },
  ],
})
export class AppModule {}
