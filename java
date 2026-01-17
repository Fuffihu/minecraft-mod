=====================================================
PROJECT: ServerExpansionForge
TYPE: Minecraft Forge Server Mod
MC VERSION: 1.21.1
FORGE: 1.21.1
=====================================================

PACKAGE: ru.serverexpansion

-----------------------------------------------------
FILE: ServerExpansionMod.java
-----------------------------------------------------
package ru.serverexpansion;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.eventbus.api.IEventBus;
import ru.serverexpansion.economy.EconomyManager;

@Mod("serverexpansion")
public class ServerExpansionMod {
    public static final String MOD_ID = "serverexpansion";

    public ServerExpansionMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        EconomyManager.init();
    }
}

-----------------------------------------------------
FILE: economy/EconomyManager.java
-----------------------------------------------------
package ru.serverexpansion.economy;

import net.minecraft.server.level.ServerPlayer;
import java.util.UUID;
import java.util.HashMap;

public class EconomyManager {

    private static final HashMap<UUID, Integer> balances = new HashMap<>();

    public static void init() {}

    public static int get(ServerPlayer player) {
        return balances.getOrDefault(player.getUUID(), 0);
    }

    public static void add(ServerPlayer player, int amount) {
        balances.put(player.getUUID(), get(player) + amount);
    }

    public static boolean take(ServerPlayer player, int amount) {
        int bal = get(player);
        if (bal < amount) return false;
        balances.put(player.getUUID(), bal - amount);
        return true;
    }
}

-----------------------------------------------------
FILE: commands/MoneyCommand.java
-----------------------------------------------------
package ru.serverexpansion.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import ru.serverexpansion.economy.EconomyManager;

public class MoneyCommand {

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("money")
            .executes(ctx -> {
                var p = ctx.getSource().getPlayerOrException();
                ctx.getSource().sendSuccess(
                    () -> net.minecraft.network.chat.Component.literal(
                        "Баланс: " + EconomyManager.get(p)
                    ), false
                );
                return 1;
            })
        );
    }
}

-----------------------------------------------------
FILE: weapons/BulletEntity.java
-----------------------------------------------------
package ru.serverexpansion.weapons;

import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class BulletEntity extends Projectile {

    public BulletEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        super.tick();

        Vec3 v = getDeltaMovement();
        setDeltaMovement(
            v.x * 0.99,
            v.y - 0.05,
            v.z * 0.99
        );

        moveTo(position().add(getDeltaMovement()));

        if (tickCount > 60) discard();
    }
}

-----------------------------------------------------
FILE: weapons/PistolItem.java
-----------------------------------------------------
package ru.serverexpansion.weapons;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.level.Level;

public class PistolItem extends Item {

    public PistolItem(Properties props) {
        super(props.stacksTo(1));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 15;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
}

-----------------------------------------------------
FILE: npc/TraderNPCEntity.java
-----------------------------------------------------
package ru.serverexpansion.npc;

import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import ru.serverexpansion.economy.EconomyManager;

public class TraderNPCEntity extends Villager {

    public int price = 50;

    public TraderNPCEntity(Level level) {
        super(level);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide) {
            if (EconomyManager.take(
                (net.minecraft.server.level.ServerPlayer) player,
                price
            )) {
                player.sendSystemMessage(
                    net.minecraft.network.chat.Component.literal(
                        "Покупка успешна! Цена: " + price
                    )
                );
            } else {
                player.sendSystemMessage(
                    net.minecraft.network.chat.Component.literal(
                        "Недостаточно денег"
                    )
                );
            }
        }
        return InteractionResult.SUCCESS;
    }
}

-----------------------------------------------------
FILE: dev/DebugStickItem.java
-----------------------------------------------------
package ru.serverexpansion.dev;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.InteractionResult;
import ru.serverexpansion.npc.TraderNPCEntity;

public class DebugStickItem extends Item {

    public DebugStickItem(Properties props) {
        super(props.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getPlayer() != null
            && ctx.getPlayer().isCreative()
            && ctx.getLevel().getEntity(ctx.getClickedPos()) instanceof TraderNPCEntity npc) {

            npc.price += 10;
            ctx.getPlayer().sendSystemMessage(
                net.minecraft.network.chat.Component.literal(
                    "Цена NPC изменена: " + npc.price
                )
            );
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
}

=====================================================
END OF FILE
=====================================================
