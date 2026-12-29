package com.example.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;

import java.util.Locale;

public class HpDiffClient implements ClientModInitializer {
    private static PlayerEntity lastTarget = null;
    private static long lastHitTime = 0;

    @Override
    public void onInitializeClient() {
        // Запоминаем игрока, которого вы ударили
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && entity instanceof PlayerEntity target) {
                lastTarget = target;
                lastHitTime = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });

        // Рисуем текст под прицелом
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || lastTarget == null) return;

            // Скрываем через 5 секунд после последнего удара или если враг умер/вышел
            if (System.currentTimeMillis() - lastHitTime > 5000 || !lastTarget.isAlive() || lastTarget.isRemoved()) {
                lastTarget = null;
                return;
            }

            // Считаем ХП с учётом золотых сердец (Absorption)
            float myHp = client.player.getHealth() + client.player.getAbsorptionAmount();
            float targetHp = lastTarget.getHealth() + lastTarget.getAbsorptionAmount();
            float diff = myHp - targetHp;

            String text;
            int color;

            if (diff > 0.05f) {
                text = String.format(Locale.US, "Win %.1f", diff);
                color = 0x55FF55; // Зелёный
            } else if (diff < -0.05f) {
                text = String.format(Locale.US, "Lose %.1f", Math.abs(diff));
                color = 0xFF5555; // Красный
            } else {
                text = "Draw 0.0";
                color = 0xFFFF55; // Жёлтый
            }

            int centerX = client.getWindow().getScaledWidth() / 2;
            int centerY = client.getWindow().getScaledHeight() / 2;
            int textWidth = client.textRenderer.getWidth(text);

            // Рисуем текст на 12 пикселей ниже центра прицела
            drawContext.drawTextWithShadow(client.textRenderer, text, centerX - (textWidth / 2), centerY + 12, color);
        });
    }
}