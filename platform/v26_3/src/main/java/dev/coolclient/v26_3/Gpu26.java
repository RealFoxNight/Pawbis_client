package dev.coolclient.v26_3;

import dev.coolclient.core.api.Gpu;

/**
 * 26.3 intentionally does not expose the legacy OpenGL shader API.
 * Minecraft now owns the OpenGL/Vulkan abstraction through RenderPearl.
 * Returning a null-compatible implementation keeps the version-neutral core
 * from attempting raw GL calls; GUI work is handled by Renderer26.
 */
public final class Gpu26 implements Gpu {
    public static final Gpu26 INSTANCE = new Gpu26();
    private Gpu26() {}

    @Override public int glslVersion() { return 0; }
    @Override public int createProgram(String name, String vertex, String fragment) { return 0; }
    @Override public int uniformLocation(int program, String name) { return -1; }
    @Override public void begin(int program) {}
    @Override public void end() {}
    @Override public void uniform(int location, float x) {}
    @Override public void uniform(int location, float x, float y) {}
    @Override public void uniform(int location, float x, float y, float z, float w) {}
    @Override public void uniformInt(int location, int value) {}
    @Override public void uniformMatrix(int location, float[] matrix) {}
    @Override public float[] guiMatrix() { return new float[16]; }
    @Override public void draw(float[] xy, int vertexCount) {}
    @Override public void bindTexture(int unit, int glTexture) {}
    @Override public int glTexture(int handle) { return 0; }
    @Override public int copyFrame(int slot) { return 0; }
    @Override public int keptFrame(int slot) { return 0; }
    @Override public int captureBackdrop() { return 0; }
    @Override public int framebufferWidth() { return 0; }
    @Override public int framebufferHeight() { return 0; }
}
