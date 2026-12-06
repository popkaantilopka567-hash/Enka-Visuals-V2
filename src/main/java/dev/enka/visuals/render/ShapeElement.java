package dev.enka.visuals.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import org.joml.Matrix3x2f;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Один квад SDF-фигуры в очереди GUI-рендера Minecraft.
 *
 * <p>Интерфейс {@link SimpleGuiElementRenderState} реализован через {@link Proxy}: методы определяются
 * по типу возвращаемого значения, а не по имени. Так код не зависит от внутренних имён методов
 * интерфейса, которые менялись между версиями. Для движка элемент выглядит как обычный
 * GUI-элемент, поэтому порядок слоёв, обрезка и прозрачность работают как у ванильных.
 *
 * <p>Параметры фигуры едут в вершинах: UV0 - локальные координаты от центра, UV1 - полуразмеры * 8,
 * UV2 - радиус и параметр режима * 8, цвет - по вершине (так получаются градиенты).
 */
final class ShapeElement implements InvocationHandler {
    private static final Field STATE_FIELD = findStateField();

    private final RenderPipeline pipeline;
    private final Matrix3x2f pose;
    private final ScreenRect bounds;
    private final float cx, cy, qw, qh, cos, sin, hw, hh, radius, param;
    /** Цвета углов в порядке TL, TR, BR, BL. */
    private final int[] colors;

    private ShapeElement(RenderPipeline pipeline, Matrix3x2f pose, ScreenRect bounds,
                         float cx, float cy, float qw, float qh, float cos, float sin,
                         float hw, float hh, float radius, float param, int[] colors) {
        this.pipeline = pipeline;
        this.pose = pose;
        this.bounds = bounds;
        this.cx = cx;
        this.cy = cy;
        this.qw = qw;
        this.qh = qh;
        this.cos = cos;
        this.sin = sin;
        this.hw = hw;
        this.hh = hh;
        this.radius = radius;
        this.param = param;
        this.colors = colors;
    }

    private static Field findStateField() {
        for (Field f : DrawContext.class.getDeclaredFields()) {
            if (GuiRenderState.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                return f;
            }
        }
        throw new IllegalStateException("DrawContext has no GuiRenderState field");
    }

    private static GuiRenderState state(DrawContext ctx) {
        try {
            return (GuiRenderState) STATE_FIELD.get(ctx);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Ставит квад в очередь.
     *
     * @param center    центр фигуры (cx, cy) в текущих единицах матрицы
     * @param quadHalf  половина размера квада (фигура + поля для сглаживания/свечения)
     * @param shapeHalf половина размера самой фигуры
     * @param rot       (cos, sin) поворота вокруг центра
     */
    static void submit(DrawContext ctx, RenderPipeline pipeline, float cx, float cy, float quadHalfW, float quadHalfH,
                       float rotCos, float rotSin, float shapeHalfW, float shapeHalfH, float radius, float param, int[] colors) {
        Matrix3x2f pose = new Matrix3x2f(ctx.getMatrices());

        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        org.joml.Vector2f tmp = new org.joml.Vector2f();
        for (int i = 0; i < 4; i++) {
            float lx = (i == 0 || i == 3) ? -quadHalfW : quadHalfW;
            float ly = (i < 2) ? -quadHalfH : quadHalfH;
            pose.transformPosition(cx + lx * rotCos - ly * rotSin, cy + lx * rotSin + ly * rotCos, tmp);
            minX = Math.min(minX, tmp.x);
            maxX = Math.max(maxX, tmp.x);
            minY = Math.min(minY, tmp.y);
            maxY = Math.max(maxY, tmp.y);
        }
        int bx = (int) Math.floor(minX) - 1, by = (int) Math.floor(minY) - 1;
        int bw = (int) Math.ceil(maxX) + 1 - bx, bh = (int) Math.ceil(maxY) + 1 - by;
        ScreenRect bounds = new ScreenRect(bx, by, Math.max(1, bw), Math.max(1, bh));

        ShapeElement h = new ShapeElement(pipeline, pose, bounds, cx, cy, quadHalfW, quadHalfH, rotCos, rotSin,
                shapeHalfW, shapeHalfH, radius, param, colors);
        SimpleGuiElementRenderState element = (SimpleGuiElementRenderState) Proxy.newProxyInstance(
                SimpleGuiElementRenderState.class.getClassLoader(), new Class<?>[]{SimpleGuiElementRenderState.class}, h);
        state(ctx).addSimpleElement(element);
    }

    // ------------------------------------------------------------------ InvocationHandler

    @Override
    public Object invoke(Object proxy, Method m, Object[] args) throws Throwable {
        Class<?> rt = m.getReturnType();
        if (rt == RenderPipeline.class) return pipeline;
        if (rt == TextureSetup.class) return TextureSetup.empty();
        if (rt == ScreenRect.class) return bounds;
        Class<?>[] pt = m.getParameterTypes();
        if (pt.length == 1 && pt[0] == VertexConsumer.class) {
            write((VertexConsumer) args[0]);
            return null;
        }
        if (m.getDeclaringClass() == Object.class) {
            switch (m.getName()) {
                case "hashCode":
                    return System.identityHashCode(proxy);
                case "equals":
                    return proxy == args[0];
                default:
                    return "EnkaShape";
            }
        }
        if (m.isDefault()) return InvocationHandler.invokeDefault(proxy, m, args);
        if (rt == boolean.class) return false;
        if (rt == int.class) return 0;
        if (rt == float.class) return 0f;
        if (rt == long.class) return 0L;
        if (rt == double.class) return 0.0;
        return null;
    }

    private static int pack(float v) {
        return Math.max(0, Math.min(32767, Math.round(v * 8f)));
    }

    private void write(VertexConsumer v) {
        int ihw = pack(hw), ihh = pack(hh), ir = pack(radius), ip = pack(param);
        // порядок вершин как у ванильных квадов: TL, BL, BR, TR
        for (int i = 0; i < 4; i++) {
            float sx = (i == 0 || i == 1) ? -1f : 1f;
            float sy = (i == 0 || i == 3) ? -1f : 1f;
            float lx = sx * qw, ly = sy * qh;
            float px = cx + lx * cos - ly * sin;
            float py = cy + lx * sin + ly * cos;
            int color = colors[i == 0 ? 0 : i == 1 ? 3 : i == 2 ? 2 : 1];
            v.vertex(pose, px, py).color(color).texture(lx, ly).overlay(ihw, ihh).light(ir, ip).normal(0f, 0f, 1f);
        }
    }
}
