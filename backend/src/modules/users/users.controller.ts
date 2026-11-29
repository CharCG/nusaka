import { Body, Controller, Get, Patch, UseGuards } from '@nestjs/common';
import { UsersService } from './users.service.js';
import { CurrentUser } from '../../common/decorators/current-user.decorator.js';
import { CurrentUserDto } from '../../common/dto/current-user.dto.js';
import { JwtAuthGuard } from '../auth/guards/jwt-auth.guard.js';
import { UpdateProfileDto } from './dto/update-profile.dto.js';

@Controller('users')
@UseGuards(JwtAuthGuard)
export class UsersController {
  constructor(private readonly usersService: UsersService) {}

  @Get('me')
  findUserProfile(@CurrentUser() user: CurrentUserDto) {
    return this.usersService.findUserProfile(user.id);
  }

  @Patch('me')
  updateUserProfile(@CurrentUser() user: CurrentUserDto, @Body() dto: UpdateProfileDto) {
    return this.usersService.updateUserProfile(user.id, dto);
  }
}
