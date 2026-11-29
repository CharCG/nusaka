import { BadRequestException, ConflictException, Injectable, NotFoundException } from '@nestjs/common';
import { PurchaseItemDto } from './dto/purchase-item.dto.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { Prisma, ShopItemType, type ShopPurchase } from '../../generated/prisma/client.js';

@Injectable()
export class ShopService {
  constructor(private readonly prismaService: PrismaService) {}

  findAllShopItems() {
    return this.prismaService.shopItem.findMany({
      where: {
        isActive: true,
        type: { not: ShopItemType.GEMS },
      },
      orderBy: [{ type: 'asc' }, { sortOrder: 'asc' }],
      select: {
        id: true,
        code: true,
        type: true,
        name: true,
        description: true,
        amount: true,
        price: true,
      },
    });
  }

  async purchaseShopItem(userId: string, itemId: string, dto: PurchaseItemDto) {
    try {
      return await this.prismaService.runSerializableTransaction(async (tx) => {
        const existingPurchase = await tx.shopPurchase.findUnique({
          where: {
            userId_requestId: {
              userId,
              requestId: dto.requestId,
            },
          },
        });

        if (existingPurchase) {
          return this.buildExistingPurchaseResponse(tx, existingPurchase, itemId);
        }

        const item = await tx.shopItem.findUnique({
          where: { id: itemId },
        });

        if (!item || !item.isActive) {
          throw new NotFoundException('Shop item not found');
        }

        if (item.type === ShopItemType.GEMS) {
          throw new BadRequestException('Shop item not purchasable');
        }

        const stats = await tx.userStats.findUnique({
          where: { userId },
          select: { gems: true },
        });

        if (!stats) {
          throw new NotFoundException('User stats not found');
        }

        if (stats.gems < item.price) {
          throw new BadRequestException('Insufficient gems');
        }

        let updatedStats: { energy: number; gems: number };
        let updatedInventory: { streakFreeze: number };

        if (item.type === ShopItemType.ENERGY) {
          updatedStats = await tx.userStats.update({
            where: { userId },
            data: {
              gems: { decrement: item.price },
              energy: { increment: item.amount },
            },
            select: { energy: true, gems: true },
          });

          updatedInventory = await tx.userInventory.findUniqueOrThrow({
            where: { userId },
            select: { streakFreeze: true },
          });
        } else {
          updatedStats = await tx.userStats.update({
            where: { userId },
            data: {
              gems: { decrement: item.price },
            },
            select: { energy: true, gems: true },
          });

          updatedInventory = await tx.userInventory.update({
            where: { userId },
            data: {
              streakFreeze: { increment: item.amount },
            },
            select: { streakFreeze: true },
          });
        }

        const purchase = await tx.shopPurchase.create({
          data: {
            userId,
            shopItemId: item.id,
            requestId: dto.requestId,
            type: item.type,
            amount: item.amount,
            price: item.price,
          },
        });

        return {
          purchaseId: purchase.id,
          item: {
            id: purchase.shopItemId,
            type: purchase.type,
            amount: purchase.amount,
            price: purchase.price,
          },
          stats: updatedStats,
          inventory: updatedInventory,
        };
      });
    } catch (error) {
      if (error instanceof Prisma.PrismaClientKnownRequestError && error.code === 'P2002') {
        const existingPurchase = await this.prismaService.shopPurchase.findUnique({
          where: {
            userId_requestId: {
              userId,
              requestId: dto.requestId,
            },
          },
        });

        if (existingPurchase) {
          return this.buildExistingPurchaseResponse(this.prismaService, existingPurchase, itemId);
        }
      }

      throw error;
    }
  }

  private async buildExistingPurchaseResponse(tx: Prisma.TransactionClient, purchase: ShopPurchase, itemId: string) {
    if (purchase.shopItemId !== itemId) {
      throw new ConflictException('Request ID already used');
    }

    const [stats, inventory] = await Promise.all([
      tx.userStats.findUniqueOrThrow({
        where: { userId: purchase.userId },
        select: { energy: true, gems: true },
      }),
      tx.userInventory.findUniqueOrThrow({
        where: { userId: purchase.userId },
        select: { streakFreeze: true },
      }),
    ]);

    return {
      purchaseId: purchase.id,
      item: {
        id: purchase.shopItemId,
        type: purchase.type,
        amount: purchase.amount,
        price: purchase.price,
      },
      stats,
      inventory,
    };
  }
}
