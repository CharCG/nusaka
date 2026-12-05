import 'reflect-metadata';
import { GUARDS_METADATA } from '@nestjs/common/constants.js';
import { LanguagesController } from './languages.controller.js';
import { JwtAuthGuard } from '../../auth/guards/jwt-auth.guard.js';

describe('LanguagesController', () => {
  it('keeps GET /languages public and protects GET /languages/:languageCode/path with JwtAuthGuard', () => {
    const classGuards = (Reflect.getMetadata(GUARDS_METADATA, LanguagesController) as unknown[] | undefined) ?? [];
    const listMethod = Object.getOwnPropertyDescriptor(LanguagesController.prototype, 'findAllLanguages')?.value as object;
    const pathMethod = Object.getOwnPropertyDescriptor(LanguagesController.prototype, 'findLanguagePath')?.value as object;
    const listGuards = (Reflect.getMetadata(GUARDS_METADATA, listMethod) as unknown[] | undefined) ?? [];
    const pathGuards = (Reflect.getMetadata(GUARDS_METADATA, pathMethod) as unknown[] | undefined) ?? [];

    expect(classGuards).not.toContain(JwtAuthGuard);
    expect(listGuards).not.toContain(JwtAuthGuard);
    expect(pathGuards).toContain(JwtAuthGuard);
  });
});
