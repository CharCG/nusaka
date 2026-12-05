import { Injectable, InternalServerErrorException, Logger } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { Resend } from 'resend';

@Injectable()
export class MailService {
  private readonly logger = new Logger(MailService.name);
  private readonly resendClient: Resend;

  constructor(private readonly config: ConfigService) {
    this.resendClient = new Resend(this.config.getOrThrow<string>('RESEND_API_KEY'));
  }

  async sendPasswordResetOtp(email: string, otp: string, expiresInMinutes: number): Promise<void> {
    const { error } = await this.resendClient.emails.send({
      from: this.config.getOrThrow<string>('EMAIL_FROM'),
      to: email,
      subject: 'Kode Atur Ulang Kata Sandi Nusaka',
      html: `
        <p>Kamu meminta untuk mengatur ulang kata sandi akun Nusaka.</p>
        <p>Masukkan kode OTP berikut ke dalam aplikasi:</p>
        <p style="font-family:monospace;font-size:28px;font-weight:700;letter-spacing:6px;margin:16px 0;">${otp}</p>
        <p>Kode ini berlaku selama ${expiresInMinutes} menit. Jangan bagikan kode ini kepada siapa pun.</p>
        <p>Jika kamu tidak meminta atur ulang kata sandi, abaikan email ini.</p>
      `,
      text:
        `Kamu meminta untuk mengatur ulang kata sandi akun Nusaka.\n\n` +
        `Kode OTP: ${otp}\n\n` +
        `Kode ini berlaku selama ${expiresInMinutes} menit. Jangan bagikan kode ini kepada siapa pun.\n` +
        `Jika kamu tidak meminta atur ulang kata sandi, abaikan email ini.`,
    });

    if (error) {
      this.logger.error('Failed to send password reset OTP email', `${error.name}: ${error.message}`);
      throw new InternalServerErrorException('Failed to send password reset email');
    }
  }
}
