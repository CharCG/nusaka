import { BadRequestException, ConflictException, Injectable, Logger, UnauthorizedException } from '@nestjs/common';
import {
  PASSWORD_RESET_COOLDOWN_MS,
  PASSWORD_RESET_MAX_ATTEMPTS,
  PASSWORD_RESET_OTP_LENGTH,
  PASSWORD_RESET_OTP_TTL_MS,
  PASSWORD_RESET_TOKEN_TTL_MS,
  REFRESH_TOKEN_TTL_MS,
} from './auth.constants.js';
import { RegisterDto } from './dto/register.dto.js';
import { LoginDto } from './dto/login.dto.js';
import { RefreshTokenDto } from './dto/refresh-token.dto.js';
import { ForgotPasswordDto } from './dto/forgot-password.dto.js';
import { ResetPasswordDto } from './dto/reset-password.dto.js';
import { VerifyResetOtpDto } from './dto/verify-reset-otp.dto.js';
import { ConfigService } from '@nestjs/config';
import { PrismaService } from '../prisma/prisma.service.js';
import { JwtService } from '@nestjs/jwt';
import { MailService } from '../mail/mail.service.js';
import { Prisma } from '../../generated/prisma/client.js';

import argon2 from 'argon2';
import crypto from 'crypto';

@Injectable()
export class AuthService {
  private readonly logger = new Logger(AuthService.name);

  constructor(
    private readonly configService: ConfigService,
    private readonly prismaService: PrismaService,
    private readonly jwtService: JwtService,
    private readonly mailService: MailService,
  ) {}

  async register(dto: RegisterDto) {
    const username = dto.username.trim().toLowerCase();
    const email = dto.email.trim().toLowerCase();
    const nickname = dto.nickname?.trim() || username;

    const existingUser = await this.prismaService.user.findFirst({
      where: {
        OR: [{ username }, { email }],
      },
      select: {
        username: true,
        email: true,
      },
    });

    if (existingUser?.username === username) {
      throw new ConflictException('Username already taken');
    }

    if (existingUser?.email === email) {
      throw new ConflictException('Email already registered');
    }

    const passwordHash = await argon2.hash(dto.password);

    await this.prismaService.achievement.createMany({
      data: [
        {
          code: 'FIRST_STEP',
          name: 'First Step',
          description: 'Create your account',
        },
      ],
      skipDuplicates: true,
    });

    try {
      return await this.prismaService.user.create({
        data: {
          username,
          nickname,
          email,
          passwordHash,
          stats: {
            create: {},
          },
          inventory: {
            create: {},
          },
          achievements: {
            create: {
              achievement: {
                connect: { code: 'FIRST_STEP' },
              },
            },
          },
        },
        select: {
          id: true,
          username: true,
          nickname: true,
          email: true,
          role: true,
          createdAt: true,
        },
      });
    } catch (error) {
      if (error instanceof Prisma.PrismaClientKnownRequestError && error.code === 'P2002') {
        throw new ConflictException('Username or email already taken');
      }

      throw error;
    }
  }

  async login(dto: LoginDto) {
    const email = dto.email.trim().toLowerCase();

    const user = await this.prismaService.user.findUnique({
      where: { email },
      select: {
        id: true,
        passwordHash: true,
        role: true,
        tokenVersion: true,
      },
    });

    if (!user) {
      throw new UnauthorizedException('Invalid credentials');
    }

    const isPasswordValid = await argon2.verify(user.passwordHash, dto.password);
    if (!isPasswordValid) {
      throw new UnauthorizedException('Invalid credentials');
    }

    const refreshToken = crypto.randomBytes(32).toString('hex');
    const tokenHash = this.hashToken(refreshToken);
    const expiresAt = new Date(Date.now() + REFRESH_TOKEN_TTL_MS);

    await this.prismaService.refreshToken.create({
      data: {
        userId: user.id,
        tokenHash,
        expiresAt,
      },
    });

    const accessToken = await this.jwtService.signAsync({
      sub: user.id,
      role: user.role,
      tokenVersion: user.tokenVersion,
    });

    return {
      accessToken,
      refreshToken,
    };
  }

  async refreshTokens(dto: RefreshTokenDto) {
    const tokenHash = this.hashToken(dto.refreshToken);
    const now = new Date();

    const storedToken = await this.prismaService.refreshToken.findUnique({
      where: { tokenHash },
      select: {
        id: true,
        userId: true,
        expiresAt: true,
        user: {
          select: {
            id: true,
            role: true,
            tokenVersion: true,
          },
        },
      },
    });

    if (!storedToken || storedToken.expiresAt <= now) {
      throw new UnauthorizedException('Invalid or expired refresh token');
    }

    const nextRefreshToken = crypto.randomBytes(32).toString('hex');
    const nextTokenHash = this.hashToken(nextRefreshToken);
    const nextExpiresAt = new Date(Date.now() + REFRESH_TOKEN_TTL_MS);

    await this.prismaService.$transaction(async (tx) => {
      const consumed = await tx.refreshToken.deleteMany({
        where: {
          id: storedToken.id,
          expiresAt: { gt: now },
        },
      });

      if (consumed.count !== 1) {
        throw new UnauthorizedException('Invalid or expired refresh token');
      }

      await tx.refreshToken.create({
        data: {
          userId: storedToken.userId,
          tokenHash: nextTokenHash,
          expiresAt: nextExpiresAt,
        },
      });
    });

    const accessToken = await this.jwtService.signAsync({
      sub: storedToken.user.id,
      role: storedToken.user.role,
      tokenVersion: storedToken.user.tokenVersion,
    });

    return {
      accessToken,
      refreshToken: nextRefreshToken,
    };
  }

  async logout(dto: RefreshTokenDto) {
    const tokenHash = this.hashToken(dto.refreshToken);

    await this.prismaService.refreshToken.deleteMany({
      where: { tokenHash },
    });
  }

  async requestPasswordReset(dto: ForgotPasswordDto) {
    const email = dto.email.trim().toLowerCase();
    const meta = {
      cooldownSeconds: Math.floor(PASSWORD_RESET_COOLDOWN_MS / 1000),
      expiresInMinutes: Math.floor(PASSWORD_RESET_OTP_TTL_MS / 60_000),
    };

    const user = await this.prismaService.user.findUnique({
      where: { email },
      select: {
        id: true,
        email: true,
      },
    });

    if (!user) {
      return meta;
    }

    const recentToken = await this.prismaService.passwordResetToken.findFirst({
      where: {
        userId: user.id,
        verifiedAt: null,
        createdAt: { gt: new Date(Date.now() - PASSWORD_RESET_COOLDOWN_MS) },
      },
      select: { id: true },
    });

    if (recentToken) {
      return meta;
    }

    const otp = this.generateResetOtp();
    const tokenHash = this.hashResetOtp(user.id, otp);
    const expiresAt = new Date(Date.now() + PASSWORD_RESET_OTP_TTL_MS);

    await this.prismaService.$transaction([
      this.prismaService.passwordResetToken.deleteMany({
        where: { userId: user.id },
      }),
      this.prismaService.passwordResetToken.create({
        data: {
          tokenHash,
          expiresAt,
          userId: user.id,
        },
      }),
    ]);

    try {
      await this.mailService.sendPasswordResetOtp(user.email, otp, meta.expiresInMinutes);
    } catch (error) {
      this.logger.error(
        `Failed to send password reset email for user ${user.id}`,
        error instanceof Error ? (error.stack ?? error.message) : String(error),
      );
    }

    return meta;
  }

  async verifyPasswordResetOtp(dto: VerifyResetOtpDto) {
    const email = dto.email.trim().toLowerCase();

    const user = await this.prismaService.user.findUnique({
      where: { email },
      select: { id: true },
    });

    if (!user) {
      throw new BadRequestException('Invalid or expired OTP');
    }

    const expectedHash = this.hashResetOtp(user.id, dto.otp);

    const result = await this.prismaService.runSerializableTransaction(async (tx) => {
      const record = await tx.passwordResetToken.findFirst({
        where: {
          userId: user.id,
          verifiedAt: null,
        },
        orderBy: { createdAt: 'desc' },
        select: {
          id: true,
          tokenHash: true,
          attempts: true,
          expiresAt: true,
        },
      });

      if (!record) {
        return { ok: false as const };
      }

      const now = new Date();
      if (record.expiresAt <= now) {
        await tx.passwordResetToken.deleteMany({ where: { id: record.id } });
        return { ok: false as const };
      }

      if (!this.hashesEqual(record.tokenHash, expectedHash)) {
        const nextAttempts = record.attempts + 1;
        if (nextAttempts >= PASSWORD_RESET_MAX_ATTEMPTS) {
          await tx.passwordResetToken.deleteMany({ where: { id: record.id } });
        } else {
          await tx.passwordResetToken.update({
            where: { id: record.id },
            data: { attempts: nextAttempts },
          });
        }
        return { ok: false as const };
      }

      const resetToken = crypto.randomBytes(32).toString('hex');
      const resetTokenHash = this.hashResetToken(resetToken);
      const resetExpiresAt = new Date(now.getTime() + PASSWORD_RESET_TOKEN_TTL_MS);

      await tx.passwordResetToken.update({
        where: { id: record.id },
        data: {
          tokenHash: resetTokenHash,
          attempts: 0,
          verifiedAt: now,
          expiresAt: resetExpiresAt,
        },
      });

      return { ok: true as const, resetToken };
    });

    if (!result.ok) {
      throw new BadRequestException('Invalid or expired OTP');
    }

    return { resetToken: result.resetToken };
  }

  async resetPassword(dto: ResetPasswordDto) {
    const tokenHash = this.hashResetToken(dto.token);

    const resetToken = await this.prismaService.passwordResetToken.findUnique({
      where: { tokenHash },
      select: {
        id: true,
        userId: true,
        verifiedAt: true,
        expiresAt: true,
      },
    });

    if (!resetToken || resetToken.verifiedAt === null || resetToken.expiresAt <= new Date()) {
      throw new BadRequestException('Invalid or expired password reset token');
    }

    const passwordHash = await argon2.hash(dto.password);

    await this.prismaService.$transaction(async (tx) => {
      const consumed = await tx.passwordResetToken.deleteMany({
        where: {
          id: resetToken.id,
          verifiedAt: { not: null },
          expiresAt: { gt: new Date() },
        },
      });

      if (consumed.count !== 1) {
        throw new BadRequestException('Invalid or expired password reset token');
      }

      await tx.user.update({
        where: { id: resetToken.userId },
        data: {
          passwordHash,
          tokenVersion: { increment: 1 },
        },
      });

      await tx.passwordResetToken.deleteMany({
        where: { userId: resetToken.userId },
      });

      await tx.refreshToken.deleteMany({
        where: { userId: resetToken.userId },
      });
    });
  }

  private generateResetOtp(): string {
    return crypto
      .randomInt(0, 10 ** PASSWORD_RESET_OTP_LENGTH)
      .toString()
      .padStart(PASSWORD_RESET_OTP_LENGTH, '0');
  }

  private hashResetOtp(userId: string, otp: string): string {
    const secret = this.configService.getOrThrow<string>('JWT_SECRET');
    return crypto.createHmac('sha256', secret).update(`password-reset-otp:${userId}:${otp}`).digest('hex');
  }

  private hashResetToken(token: string): string {
    return crypto.createHash('sha256').update(`password-reset-token:${token}`).digest('hex');
  }

  private hashesEqual(a: string, b: string): boolean {
    const bufA = Buffer.from(a, 'hex');
    const bufB = Buffer.from(b, 'hex');
    return bufA.length === bufB.length && crypto.timingSafeEqual(bufA, bufB);
  }

  private hashToken(token: string): string {
    return crypto.createHash('sha256').update(token).digest('hex');
  }
}
