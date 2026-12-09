package dev.enka.visuals.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;

/**
 * Собственные GPU-пайплайны мода. Шейдеры лежат в assets/enkavisuals/shaders/core/.
 * Пайплайны создаются при первом обращении и компилируются движком при первом рисовании.
 */
public final class Pipelines {
    private static final String NS = "enkavisuals";

    /** Заливка скруглённой фигуры (SDF). */
    public static final RenderPipeline SHAPE_FILL = shape("fill", null);
    /** Контур скруглённой фигуры. */
    public static final RenderPipeline SHAPE_OUTLINE = shape("outline", "MODE_OUTLINE");
    /** Мягкое свечение вокруг фигуры. */
    public static final RenderPipeline SHAPE_GLOW = shape("glow", "MODE_GLOW");
    /** Размытая (feather) фигура. */
    public static final RenderPipeline SHAPE_SOFT = shape("soft", "MODE_SOFT");

    /** Текст из SDF-атласа, чёткий при любом масштабе. */
    public static final RenderPipeline TEXT = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
            .withLocation(Identifier.of(NS, "pipeline/sdf_text"))
            .withVertexShader(Identifier.of(NS, "core/sdftext"))
            .withFragmentShader(Identifier.of(NS, "core/sdftext"))
            .withSampler("Sampler0")
            .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS)
            .build();

    /** Обычный спрайт (белая маска с альфой), мягкие края сохраняются. */
    public static final RenderPipeline SPRITE = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
            .withLocation(Identifier.of(NS, "pipeline/sprite"))
            .withVertexShader(Identifier.of(NS, "core/sprite"))
            .withFragmentShader(Identifier.of(NS, "core/sprite"))
            .withSampler("Sampler0")
            .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS)
            .build();

    /** Аддитивный спрайт для bloom: цвет * альфа прибавляется к кадру (SRC_ALPHA, ONE). */
    public static final RenderPipeline SPRITE_ADD = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
            .withLocation(Identifier.of(NS, "pipeline/sprite_add"))
            .withVertexShader(Identifier.of(NS, "core/sprite"))
            .withFragmentShader(Identifier.of(NS, "core/sprite"))
            .withSampler("Sampler0")
            .withBlend(new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE))
            .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS)
            .build();

    private Pipelines() {
    }

    private static RenderPipeline shape(String name, String define) {
        RenderPipeline.Builder b = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
                .withLocation(Identifier.of(NS, "pipeline/shape_" + name))
                .withVertexShader(Identifier.of(NS, "core/shape"))
                .withFragmentShader(Identifier.of(NS, "core/shape"))
                .withVertexFormat(VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL, VertexFormat.DrawMode.QUADS);
        if (define != null) b = b.withShaderDefine(define);
        return b.build();
    }
}
