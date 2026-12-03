import { BadRequestException } from '@nestjs/common';
import type { ConfigService } from '@nestjs/config';
import type { JwtService } from '@nestjs/jwt';
import crypto from 'crypto';
import type { MailService } from '../mail/mail.service.js';
import type { PrismaService } from '../prisma/prisma.service.js';
import { PASSWORD_RESET_MAX_ATTEMPTS } from './auth.constants.js';
import { AuthService } from './auth.service.js';

const TEST_SECRET = 'test-secret-key-with-at-least-32-chars';

function expectedOtpHash(userId: string, otp: string) {
  return crypto.createHmac('sha256', TEST_SECRET).update(`password-reset-otp:${userId}:${otp}`).digest('hex');
}

function expectedResetTokenHash(token: string) {
  return crypto.createHash('sha256').update(`password-reset-token:${token}`).digest('hex');
}

function createMocks() {
  const userFindUnique = vi.fn();
  const userUpdate = vi.fn();
  const passwordResetFindFirst = vi.fn();
  const passwordResetFindUnique = vi.fn();
  const passwordResetDeleteMany = vi.fn();
  const passwordResetCreate = vi.fn();
  const passwordResetUpdate = vi.fn();
  const refreshTokenDeleteMany = vi.fn();

  const tx = {
    user: { update: userUpdate },
    passwordResetToken: {
      findFirst: passwordResetFindFirst,
      deleteMany: passwordResetDeleteMany,
      update: passwordResetUpdate,
    },
    refreshToken: { deleteMany: refreshTokenDeleteMany },
  };

  const prismaTransaction = vi.fn().mockImplementation(async (arg: unknown) => {
    if (Array.isArray(arg)) {
      return Promise.all(arg);
    }
    if (typeof arg === 'function') {
      return (arg as (client: typeof tx) => Promise<unknown>)(tx);
    }
    return undefined;
  });

  const runSerializableTransaction = vi
    .fn()
    .mockImplementation(async (fn: (client: typeof tx) => Promise<unknown>) => fn(tx));

  const prismaService = {
    user: { findUnique: userFindUnique },
    passwordResetToken: {
      findFirst: passwordResetFindFirst,
      findUnique: passwordResetFindUnique,
      deleteMany: passwordResetDeleteMany,
      create: passwordResetCreate,
    },
    $transaction: prismaTransaction,
    runSerializableTransaction,
  };

  const configGetOrThrow = vi.fn().mockReturnValue(TEST_SECRET);
  const configService = { getOrThrow: configGetOrThrow };

  const sendPasswordResetOtp = vi.fn().mockResolvedValue(undefined);
  const mailService = { sendPasswordResetOtp };

  const service = new AuthService(
    configService as unknown as ConfigService,
    prismaService as unknown as PrismaService,
    {} as JwtService,
    mailService as unknown as MailService,
  );

  return {
    service,
    userFindUnique,
    userUpdate,
    passwordResetFindFirst,
    passwordResetFindUnique,
    passwordResetDeleteMany,
    passwordResetCreate,
    passwordResetUpdate,
    refreshTokenDeleteMany,
    sendPasswordResetOtp,
  };
}

describe('AuthService password reset OTP flow', () => {
  it('generates a 6-digit OTP, stores keyed HMAC hash, and emails the user', async () => {
    const mocks = createMocks();
    mocks.userFindUnique.mockResolvedValue({ id: 'user-1', email: 'user@example.com' });
    mocks.passwordResetFindFirst.mockResolvedValue(null);
    mocks.passwordResetDeleteMany.mockResolvedValue({ count: 0 });
    mocks.passwordResetCreate.mockResolvedValue({ id: 'prt-1' });

    const result = await mocks.service.requestPasswordReset({ email: ' User@Example.com ' });

    expect(result).toEqual({ cooldownSeconds: 60, expiresInMinutes: 10 });
    expect(mocks.sendPasswordResetOtp).toHaveBeenCalledTimes(1);

    const [sentEmail, otp, expiresInMinutes] = mocks.sendPasswordResetOtp.mock.calls[0] as [string, string, number];
    expect(sentEmail).toBe('user@example.com');
    expect(otp).toMatch(/^\d{6}$/);
    expect(expiresInMinutes).toBe(10);

    const createCall = mocks.passwordResetCreate.mock.calls[0]?.[0] as { data: { tokenHash: string; userId: string } };
    expect(createCall.data.userId).toBe('user-1');
    expect(createCall.data.tokenHash).toBe(expectedOtpHash('user-1', otp));
    expect(createCall.data.tokenHash).not.toBe(otp);
  });

  it('returns uniform metadata without emailing when user is missing or cooldown is active', async () => {
    const mocks = createMocks();
    mocks.userFindUnique.mockResolvedValueOnce(null);

    const missingResult = await mocks.service.requestPasswordReset({ email: 'nobody@example.com' });
    expect(missingResult).toEqual({ cooldownSeconds: 60, expiresInMinutes: 10 });

    mocks.userFindUnique.mockResolvedValueOnce({ id: 'user-1', email: 'user@example.com' });
    mocks.passwordResetFindFirst.mockResolvedValueOnce({ id: 'recent-otp' });

    const cooldownResult = await mocks.service.requestPasswordReset({ email: 'user@example.com' });
    expect(cooldownResult).toEqual({ cooldownSeconds: 60, expiresInMinutes: 10 });
    expect(mocks.sendPasswordResetOtp).not.toHaveBeenCalled();
  });

  it('verifies matching OTP and promotes record to a verified reset token', async () => {
    const mocks = createMocks();
    mocks.userFindUnique.mockResolvedValue({ id: 'user-1' });
    mocks.passwordResetFindFirst.mockResolvedValue({
      id: 'prt-1',
      tokenHash: expectedOtpHash('user-1', '123456'),
      attempts: 0,
      expiresAt: new Date(Date.now() + 60_000),
    });
    mocks.passwordResetUpdate.mockResolvedValue({ id: 'prt-1' });

    const res = await mocks.service.verifyPasswordResetOtp({ email: 'user@example.com', otp: '123456' });

    expect(res.resetToken).toMatch(/^[a-f0-9]{64}$/);
    expect(mocks.passwordResetUpdate).toHaveBeenCalledWith({
      where: { id: 'prt-1' },
      data: expect.objectContaining({
        tokenHash: expectedResetTokenHash(res.resetToken),
        attempts: 0,
        verifiedAt: expect.any(Date),
        expiresAt: expect.any(Date),
      }),
    });
  });

  it('increments attempts on wrong OTP and throws BadRequestException', async () => {
    const mocks = createMocks();
    mocks.userFindUnique.mockResolvedValue({ id: 'user-1' });
    mocks.passwordResetFindFirst.mockResolvedValue({
      id: 'prt-1',
      tokenHash: expectedOtpHash('user-1', '123456'),
      attempts: 1,
      expiresAt: new Date(Date.now() + 60_000),
    });

    await expect(mocks.service.verifyPasswordResetOtp({ email: 'user@example.com', otp: '000000' })).rejects.toThrow(
      BadRequestException,
    );

    expect(mocks.passwordResetUpdate).toHaveBeenCalledWith({
      where: { id: 'prt-1' },
      data: { attempts: 2 },
    });
  });

  it('deletes OTP record after reaching max failed attempts', async () => {
    const mocks = createMocks();
    mocks.userFindUnique.mockResolvedValue({ id: 'user-1' });
    mocks.passwordResetFindFirst.mockResolvedValue({
      id: 'prt-1',
      tokenHash: expectedOtpHash('user-1', '123456'),
      attempts: PASSWORD_RESET_MAX_ATTEMPTS - 1,
      expiresAt: new Date(Date.now() + 60_000),
    });

    await expect(mocks.service.verifyPasswordResetOtp({ email: 'user@example.com', otp: '000000' })).rejects.toThrow(
      BadRequestException,
    );

    expect(mocks.passwordResetDeleteMany).toHaveBeenCalledWith({ where: { id: 'prt-1' } });
    expect(mocks.passwordResetUpdate).not.toHaveBeenCalled();
  });

  it('rejects unverified reset token and resets password on verified token', async () => {
    const mocks = createMocks();
    mocks.passwordResetFindUnique.mockResolvedValueOnce({
      id: 'prt-unverified',
      userId: 'user-1',
      verifiedAt: null,
      expiresAt: new Date(Date.now() + 60_000),
    });

    await expect(mocks.service.resetPassword({ token: 'some-token', password: 'newpassword123' })).rejects.toThrow(
      BadRequestException,
    );

    const rawResetToken = 'ab'.repeat(32);
    mocks.passwordResetFindUnique.mockResolvedValueOnce({
      id: 'prt-verified',
      userId: 'user-1',
      verifiedAt: new Date(),
      expiresAt: new Date(Date.now() + 60_000),
    });
    mocks.passwordResetDeleteMany.mockResolvedValue({ count: 1 });
    mocks.userUpdate.mockResolvedValue({ id: 'user-1' });
    mocks.refreshTokenDeleteMany.mockResolvedValue({ count: 1 });

    await mocks.service.resetPassword({ token: rawResetToken, password: 'newpassword123' });

    expect(mocks.passwordResetFindUnique).toHaveBeenLastCalledWith({
      where: { tokenHash: expectedResetTokenHash(rawResetToken) },
      select: { id: true, userId: true, verifiedAt: true, expiresAt: true },
    });
    expect(mocks.userUpdate).toHaveBeenCalledWith({
      where: { id: 'user-1' },
      data: expect.objectContaining({
        passwordHash: expect.any(String),
        tokenVersion: { increment: 1 },
      }),
    });
    expect(mocks.refreshTokenDeleteMany).toHaveBeenCalledWith({ where: { userId: 'user-1' } });
  });
});
