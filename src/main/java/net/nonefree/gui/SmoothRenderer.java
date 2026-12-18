package net.nonefree.gui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;

/** Batched analytic shapes, antialiased in framebuffer pixels by shader derivatives. */
public final class SmoothRenderer {
    // UV1 = radius/stroke, UV2 = dimensions, all in 1/16 GUI units.
    // LineWidth carries continuous animation time. No mutable shader uniforms are shared.
    private static final VertexFormat FORMAT = VertexFormat.builder()
            .add("Position", VertexFormatElement.POSITION)
            .add("UV0", VertexFormatElement.UV0)
            .add("Color", VertexFormatElement.COLOR)
            .add("UV1", VertexFormatElement.UV1)
            .add("UV2", VertexFormatElement.UV2)
            .add("LineWidth", VertexFormatElement.LINE_WIDTH).build();
    public static final RenderPipeline LOGO = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.POSITION_TEX_COLOR_SNIPPET)
            .withLocation(Identifier.of("nonefree", "pipeline/logo"))
            .withFragmentShader(Identifier.of("nonefree", "core/logo")).build());

    public static final RenderPipeline GLOW=pipeline("glow"),CONTOUR=pipeline("contour"),GLASS=pipeline("glass");
    public static final RenderPipeline SKY=pipeline("sky_preview");
    public static final RenderPipeline SHAPE = pipeline("shape");
    private SmoothRenderer() {}
    /** Load before the initial resource reload so pipelines compile at startup. */
    public static void initialize() { UiFont.initialize(); }

    private static RenderPipeline pipeline(String name) {
        var builder=RenderPipeline.builder(RenderPipelines.GUI_SNIPPET);
        return RenderPipelines.register(builder
                .withLocation(Identifier.of("nonefree", "pipeline/" + name))
                .withVertexShader(Identifier.of("nonefree", "core/smooth"))
                .withFragmentShader(Identifier.of("nonefree", "core/" + name))
                .withVertexFormat(FORMAT, VertexFormat.DrawMode.QUADS)
                .withCull(false).build());
    }

    public static void draw(DrawContext context, RenderPipeline pipeline,
                            float x, float y, float width, float height,
                            float radius, float stroke, float time, int color) {
        if (width <= 0 || height <= 0 || (color >>> 24) == 0) return;
        radius = Math.max(0, Math.min(radius, Math.min(width, height) * 0.5f));
        if(pipeline==GLASS)radius=(60*256+Math.round(radius*4))/16f;
        Matrix3x2f pose = new Matrix3x2f(context.getMatrices());
        ScreenRect scissor = context.scissorStack.peekLast();
        ScreenRect bounds = new ScreenRect((int) Math.floor(x - 1), (int) Math.floor(y - 1),
                (int) Math.ceil(width + 3), (int) Math.ceil(height + 3)).transformEachVertex(pose);
        if (scissor != null) bounds = bounds.intersection(scissor);
        if (bounds == null) return;
        TextureSetup setup=TextureSetup.empty();
        context.state.addSimpleElement(new Shape(pipeline, setup, pose, x, y, width, height,
                radius, stroke, time, color, scissor, bounds));
    }

    private record Shape(RenderPipeline pipeline, TextureSetup textureSetup, Matrix3x2f pose,
                         float x, float y, float width, float height, float radius,
                         float stroke, float time, int color,
                         ScreenRect scissorArea, ScreenRect bounds) implements SimpleGuiElementRenderState {

        @Override public void setupVertices(VertexConsumer vertices) {
            vertex(vertices, -1, -1);
            vertex(vertices, -1, height + 1);
            vertex(vertices, width + 1, height + 1);
            vertex(vertices, width + 1, -1);
        }
        private void vertex(VertexConsumer vertices, float u, float v) {
            vertices.vertex(pose, x + u, y + v).texture(u, v).color(color)
                    .overlay(Math.round(radius * 16), Math.round(stroke * 16))
                    .light(Math.round(width * 16), Math.round(height * 16)).lineWidth(time);
        }
    }
}
