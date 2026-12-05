package dev.coolclient.v26_3;

import dev.coolclient.core.api.ModelRenderer;

/**
 * Compatibility model sink for 26.3.
 *
 * Entity/model rendering is now submitted through SubmitNodeCollector and
 * render-state records. UI extraction never needs the old MultiBufferSource
 * object, so this adapter intentionally becomes a no-op until the world/model
 * feature renderer is ported to the new submit pipeline.
 */
final class ModelRenderer26 implements ModelRenderer {
    @Override public void push() {}
    @Override public void pop() {}
    @Override public void translate(float x, float y, float z) {}
    @Override public void scale(float x, float y, float z) {}
    @Override public void rotate(float degrees, float x, float y, float z) {}
    @Override public void cube(int texture, float x, float y, float z, float w, float h, float d, float u, float v, float tw, float th, boolean emissive) {}
}
