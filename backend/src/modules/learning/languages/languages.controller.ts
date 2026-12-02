import { Controller, Get, Param, UseGuards } from '@nestjs/common';
import { LanguagesService } from './languages.service.js';
import { JwtAuthGuard } from '../../auth/guards/jwt-auth.guard.js';
import { CurrentUser } from '../../../common/decorators/current-user.decorator.js';
import { CurrentUserDto } from '../../../common/dto/current-user.dto.js';

@Controller('languages')
export class LanguagesController {
  constructor(private readonly languagesService: LanguagesService) {}

  @Get()
  findAllLanguages() {
    return this.languagesService.findAllLanguages();
  }

  @Get(':languageCode/path')
  @UseGuards(JwtAuthGuard)
  findLanguagePath(@CurrentUser() user: CurrentUserDto, @Param('languageCode') languageCode: string) {
    return this.languagesService.findLanguagePath(user.id, languageCode);
  }
}
