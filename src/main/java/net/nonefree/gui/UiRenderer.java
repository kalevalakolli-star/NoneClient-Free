package net.nonefree.gui;
import net.minecraft.client.gui.DrawContext;
public final class UiRenderer {
    public static int apply(int color){return color;}
    public static void hline(DrawContext ctx, int x1, int x2, int y, int color) {
        roundedRect(ctx, x1, y, x2 - x1, 0.5f, 0, color);
    }
    public static void vline(DrawContext ctx, int x, int y1, int y2, int color) {
        roundedRect(ctx, x, y1, 0.5f, y2 - y1, 0, color);
    }
    public static void roundedRect(DrawContext ctx, float x, float y, float w, float h, float radius, int color) {
        SmoothRenderer.draw(ctx, SmoothRenderer.SHAPE, x, y, w, h, radius, 0, 0, apply(color));
    }
    public static void glow(DrawContext ctx, float x, float y, float w, float h, float radius, int color) {
        SmoothRenderer.draw(ctx, SmoothRenderer.GLOW, x - 12, y - 12, w + 24, h + 24,
                radius + 12, 0, 0, apply(color));
    }
    public static void roundedOutline(DrawContext ctx, float x, float y, float w, float h, float radius, int color) {
        SmoothRenderer.draw(ctx, SmoothRenderer.SHAPE, x, y, w, h, radius, 0.65f, 0, apply(color));
    }
    public static void line(DrawContext ctx, float x1, float y1, float x2, float y2, float thickness, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        float length = (float) Math.hypot(dx, dy);
        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        try {
            matrices.translate(x1, y1);
            matrices.rotate((float) Math.atan2(dy, dx));
            roundedRect(ctx, -thickness / 2, -thickness / 2, length + thickness, thickness, thickness / 2, color);
        } finally { matrices.popMatrix(); }
    }
    public static void disc(DrawContext ctx, float cx, float cy, float outer, float inner, int color) {
        SmoothRenderer.draw(ctx, SmoothRenderer.SHAPE, cx - outer, cy - outer, outer * 2, outer * 2,
                outer, inner > 0 ? outer - inner : 0, 0, apply(color));
    }
    public static void center(DrawContext c,String text,float x,float y,float pt,float width,int ink){
        pt=Math.min(pt,width/Math.max(1,UiFont.width(text,1)));
        UiFont.draw(c,text,x-UiFont.width(text,pt)*.5f,y,pt,ink);
    }
    public static boolean inside(float px, float py, float x, float y, float w, float h, float radius) {
        if (w <= 0 || h <= 0) return false;
        float r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        float dx = Math.abs(px - x - w / 2) - w / 2 + r;
        float dy = Math.abs(py - y - h / 2) - h / 2 + r;
        return Math.hypot(Math.max(dx, 0), Math.max(dy, 0)) + Math.min(Math.max(dx, dy), 0) <= r;
    }
}
