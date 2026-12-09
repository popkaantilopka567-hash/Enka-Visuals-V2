package dev.enka.visuals.effects;

import dev.enka.visuals.module.Module;
import dev.enka.visuals.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;

/**
 * Кастомные анимации удара от первого лица (как в PvP-визуалах): ванильный замах полностью заменяется.
 * Анимация идёт по своему таймеру в реальном времени (плавно при любом FPS), длительность настраивается.
 * Все повороты - вокруг точки хвата, то есть вокруг своей оси предмета.
 */
public final class HandAnim {
    public static final String[] STYLES = {"Vanilla", "Smooth", "Swipe", "Chop", "Stab", "Spin", "Roll", "Swank", "Exhibition", "Slide"};

    private static final long[] START = new long[2];
    private static final float[] LAST_RAW = new float[2];
    private static final float[] PROGRESS = {-1f, -1f};
    private static final boolean[] REPLACED = new boolean[2];

    private HandAnim() {
    }

    private static boolean enabled() {
        return ModuleManager.on("handanim");
    }

    /**
     * Получает ванильный прогресс замаха. Возвращает значение, которое увидит ванильный код:
     * 0, если анимация заменяется (ванильный замах выключается), иначе исходное.
     */
    public static float onSwing(Hand hand, ItemStack item, float raw) {
        int i = hand == Hand.OFF_HAND ? 1 : 0;
        Module m = enabled() ? ModuleManager.get("handanim") : null;
        boolean replace = m != null && m.mode("style") != 0 && item != null && !item.isEmpty();
        REPLACED[i] = replace;
        long now = System.nanoTime();

        // начало нового замаха: прогресс появился или откатился назад (повторный клик)
        if (raw > 0f && (LAST_RAW[i] <= 0f || raw < LAST_RAW[i] - 0.15f)) {
            START[i] = now;
            PROGRESS[i] = 0f;
        }
        LAST_RAW[i] = raw;

        if (PROGRESS[i] >= 0f && m != null) {
            float dur = Math.max(0.08f, m.num("duration") / 1000f);
            float p = (now - START[i]) / 1e9f / dur;
            PROGRESS[i] = p >= 1f ? -1f : p;
        }
        return replace ? 0f : raw;
    }

    /** Применяется сразу после ванильного смещения хвата. */
    public static void apply(MatrixStack m, Hand hand) {
        if (!enabled()) return;
        Module mod = ModuleManager.get("handanim");
        int i = hand == Hand.OFF_HAND ? 1 : 0;

        MinecraftClient mc = MinecraftClient.getInstance();
        Arm main = mc.player != null ? mc.player.getMainArm() : Arm.RIGHT;
        Arm arm = i == 0 ? main : main.getOpposite();
        float side = arm == Arm.RIGHT ? 1f : -1f;

        // положение и размер предмета в руке
        m.translate(side * mod.num("x"), mod.num("y"), mod.num("z"));
        float sc = mod.num("scale");
        if (sc != 1f) m.scale(sc, sc, sc);

        if (!REPLACED[i] || PROGRESS[i] < 0f) return;
        animate(m, mod.mode("style"), PROGRESS[i], side, mod.num("intensity"));
    }

    // ------------------------------------------------------------------ стили

    private static void rx(MatrixStack m, float d) {
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(d));
    }

    private static void ry(MatrixStack m, float d) {
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(d));
    }

    private static void rz(MatrixStack m, float d) {
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(d));
    }

    private static float smooth(float t) {
        return t * t * (3f - 2f * t);
    }

    private static void animate(MatrixStack m, int style, float p, float s, float k) {
        final float PI = (float) Math.PI;
        float a = (float) Math.sin(PI * p);                     // 0 -> 1 -> 0
        float f1 = (float) Math.sin(Math.sqrt(p) * PI);         // быстрый старт, как у ванили
        float f = (float) Math.sin(p * p * PI);                 // медленный старт
        float e = 1f - (1f - p) * (1f - p) * (1f - p);          // ease-out 0 -> 1
        float sm = (float) Math.sin(PI * smooth(p));            // мягкий 0 -> 1 -> 0

        switch (style) {
            case 1 -> { // Smooth: плавная дуга вниз-вперёд
                m.translate(0f, -0.04f * k * sm, -0.10f * k * sm);
                ry(m, s * 45f);
                rx(m, -70f * k * sm);
                rz(m, s * -18f * k * sm);
                ry(m, s * -45f);
            }
            case 2 -> { // Swipe: горизонтальный мах справа налево
                float q = (float) Math.sqrt(a);
                m.translate(s * (0.26f - 0.52f * p) * k * q, 0f, -0.12f * k * a);
                ry(m, s * (38f - 76f * p) * k * q);
                rz(m, s * -28f * k * a);
            }
            case 3 -> { // Chop: рубящий сверху вниз
                m.translate(0f, 0.06f * k * f1, -0.06f * k * f1);
                ry(m, s * 30f);
                rx(m, -110f * k * f1);
                ry(m, s * -30f);
            }
            case 4 -> { // Stab: выпад вперёд
                m.translate(s * -0.04f * k * a, 0.04f * k * a, -0.50f * k * a);
                rx(m, -12f * k * a);
            }
            case 5 -> { // Spin: полный оборот вокруг своей оси X
                m.translate(0f, 0.05f * a * k, -0.10f * a * k);
                rx(m, -360f * e);
            }
            case 6 -> { // Roll: оборот вокруг своей оси Z (бочка)
                m.translate(0f, 0.03f * a * k, -0.08f * a * k);
                rz(m, s * 360f * e);
                rx(m, -20f * k * a);
            }
            case 7 -> { // Swank
                m.translate(0f, 0.08f * f1 * k, 0f);
                ry(m, s * 45f);
                rx(m, -55f * k * f1);
                rz(m, s * 35f * k * f1);
                ry(m, s * -45f);
            }
            case 8 -> { // Exhibition
                m.translate(0f, 0.10f * f1 * k, -0.05f * f1 * k);
                rx(m, -48f * k * f1);
                ry(m, s * 25f * k * f);
                rz(m, s * -15f * k * f1);
            }
            case 9 -> { // Slide: рука уходит в сторону и вниз
                m.translate(s * -0.12f * k * a, -0.08f * k * a, -0.06f * k * a);
                ry(m, s * 45f);
                rx(m, -60f * k * f1);
                ry(m, s * -45f);
                rz(m, s * -20f * k * f1);
            }
            default -> {
            }
        }
    }
}
