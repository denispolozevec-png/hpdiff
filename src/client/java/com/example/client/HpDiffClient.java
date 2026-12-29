package com.example.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.EntityHitResult;

import java.util.Locale;

public class HpDiffClient implements ClientModInitializer {
    private static PlayerEntity lastTarget = null;
    private static long lastHitTime = 0;

    @Override
    public void onInitializeClient() {
        // Запоминаем реального игрока при ударе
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
            if (client.player == null) return;

            // Если навели прицел на игрока — сразу обновляем цель
            if (client.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof PlayerEntity lookedAt) {
                lastTarget = lookedAt;
                lastHitTime = System.currentTimeMillis();
            }

            if (lastTarget == null) return;

            // Скрываем через 5 секунд или если враг умер/вышел
            if (System.currentTimeMillis() - lastHitTime > 5000 || !lastTarget.isAlive() || lastTarget.isRemoved()) {
                lastTarget = null;
                return;
            }

            float myHp = client.player.getHealth() + client.player.getAbsorptionAmount();
            float targetHp = lastTarget.getHealth() + lastTarget.getAbsorptionAmount();
            float diff = myHp - targetHp;

            String text;
            int color;

            if (diff > 0.05f) {
                text = String.format(Locale.US, "Win %.1f", diff);
                color = 0xFF55FF55; // Непрозрачный зелёный
            } else if (diff < -0.05f) {
                text = String.format(Locale.US, "Lose %.1f", Math.abs(diff));
                color = 0xFFFF5555; // Непрозрачный красный
            } else {
                text = "Draw 0.0";
                color = 0xFFFFFF55; // Непрозрачный жёлтый
            }

            int centerX = client.getWindow().getScaledWidth() / 2;
            int centerY = client.getWindow().getScaledHeight() / 2;
            int textWidth = client.textRenderer.getWidth(text);

            drawContext.drawTextWithShadow(client.textRenderer, text, centerX - (textWidth / 2), centerY + 12, color);
        });
    }
}
