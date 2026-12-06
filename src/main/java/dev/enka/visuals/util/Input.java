package dev.enka.visuals.util;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/**
 * Прямой опрос клавиатуры/мыши через GLFW. Меню и HUD-редактор используют его вместо
 * переопределения keyPressed/mouseClicked, чтобы не зависеть от смены сигнатур между версиями.
 */
public final class Input {
    private Input() {
    }

    private static long handle() {
        return MinecraftClient.getInstance().getWindow().getHandle();
    }

    public static boolean key(int glfwKey) {
        return GLFW.glfwGetKey(handle(), glfwKey) == GLFW.GLFW_PRESS;
    }

    public static boolean mouse(int button) {
        return GLFW.glfwGetMouseButton(handle(), button) == GLFW.GLFW_PRESS;
    }

    public static final int[] MENU_KEY_CODES = {
            GLFW.GLFW_KEY_RIGHT_SHIFT, GLFW.GLFW_KEY_INSERT, GLFW.GLFW_KEY_RIGHT_ALT,
            GLFW.GLFW_KEY_RIGHT_CONTROL, GLFW.GLFW_KEY_HOME
    };
}
