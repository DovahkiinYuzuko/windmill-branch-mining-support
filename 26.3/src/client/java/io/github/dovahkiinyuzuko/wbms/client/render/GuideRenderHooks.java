package io.github.dovahkiinyuzuko.wbms.client.render;

import com.mojang.renderpearl.api.commands.RenderPass;
import java.util.function.Consumer;

public final class GuideRenderHooks {
    private static volatile Consumer<RenderPass> drawHandler = pass -> {};
    private static volatile Runnable closeHandler = () -> {};

    private GuideRenderHooks() {}

    public static void register(Consumer<RenderPass> onDraw, Runnable onClose) {
        drawHandler = onDraw;
        closeHandler = onClose;
    }

    public static void onDraw(RenderPass renderPass) {
        drawHandler.accept(renderPass);
    }

    public static void onClose() {
        closeHandler.run();
    }
}