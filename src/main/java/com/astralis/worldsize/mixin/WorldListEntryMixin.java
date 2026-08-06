package com.astralis.worldsize.mixin;

import com.astralis.worldsize.WorldSizeHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Mixin(WorldSelectionList.WorldListEntry.class)
public abstract class WorldListEntryMixin {

    @Unique
    private static final Logger LOGGER = LoggerFactory.getLogger("world-size-display");

    @Shadow @Final private LevelSummary summary;
    @Shadow @Final private WorldSelectionList list;

    @Unique
    private String cachedSizeText = null;
    @Unique
    private boolean sizeCalculating = false;

    @Inject(method = "extractContent", at = @At("TAIL"))
    private void renderWorldSize(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a, CallbackInfo ci) {
        try {
            Minecraft client = Minecraft.getInstance();
            if (!hovered) return;

            if (cachedSizeText == null && !sizeCalculating) {
                sizeCalculating = true;
                CompletableFuture.runAsync(() -> {
                    try {
                        Path savesDir = client.getLevelSource().getBaseDir();
                        Path worldDir = savesDir.resolve(summary.getLevelId());
                        long size = WorldSizeHelper.getFolderSize(worldDir);
                        cachedSizeText = "   " + WorldSizeHelper.formatSize(size);
                    } catch (Exception e) {
                        LOGGER.error("WorldSize size calculation error", e);
                        cachedSizeText = "   ?";
                    }
                });
            }

            if (cachedSizeText == null) return;

            List<?> children = list.children();
            int realIndex = children.indexOf(this);
            if (realIndex == -1) return;

            int realY = list.getRowTop(realIndex);
            int realX = list.getRowLeft();
            int nameWidth = client.font.width(summary.getLevelName());

            graphics.text(client.font, Component.literal(cachedSizeText), realX + 32 + nameWidth, realY + 3, 0xFF888888);
        } catch (Exception e) {
            LOGGER.error("WorldSize mixin error", e);
        }
    }
}