package com.cobbleraids.veilclient;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.EXTBlendColor;

/** Short-lived HUD layer over a copy of this frame's world, including native inverse blends. */
public final class EntranceHudLayer {
 private static TextureTarget target;
 private static boolean capturing;
 private EntranceHudLayer() {}
 public static boolean capturing() {return capturing;}
 public static void clear() {if(target!=null) {target.destroyBuffers();target=null;}}
 public static void render(GuiGraphics gui,double opacity,Runnable nativeHud) {
  var mc=Minecraft.getInstance();var main=mc.getMainRenderTarget();
  if(opacity>=.999 || GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING)!=main.frameBufferId) {clear();nativeHud.run();return;}
  if(opacity<=.001) {clear();return;}
  gui.flush();
  int draw=GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING),read=GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
  int sourceRgb=GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB),destRgb=GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
  int sourceAlpha=GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA),destAlpha=GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
  boolean depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST),blend=GL11.glIsEnabled(GL11.GL_BLEND);
  var shader=RenderSystem.getShader();int texture=RenderSystem.getShaderTexture(0);float[] color=RenderSystem.getShaderColor().clone();
  float[] clearColor=new float[4];GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE,clearColor);
  float[] blendColor=new float[4];GL11.glGetFloatv(EXTBlendColor.GL_BLEND_COLOR_EXT,blendColor);
  double clearDepth=GL11.glGetDouble(GL11.GL_DEPTH_CLEAR_VALUE);
  try {
   if(target==null || target.width!=main.width || target.height!=main.height) {clear();target=new TextureTarget(main.width,main.height,true,false);}
   target.setClearColor(0,0,0,0);target.clear(false);
   GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,draw);
   GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,target.frameBufferId);
   // Vignette and crosshair use destination-dependent blends. A transparent background is wrong.
   GL30.glBlitFramebuffer(0,0,main.width,main.height,0,0,target.width,target.height,GL11.GL_COLOR_BUFFER_BIT,GL11.GL_NEAREST);
   target.bindWrite(false);
   capturing=true;
   try {nativeHud.run();gui.flush();}finally {capturing=false;}
   GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,draw);
   GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,read);
   RenderSystem.disableDepthTest();RenderSystem.enableBlend();
   // Native overlays do not preserve framebuffer alpha. Crossfade RGB with a constant factor.
   GL14.glBlendColor(0,0,0,(float)opacity);
   RenderSystem.blendFuncSeparate(GL14.GL_CONSTANT_ALPHA,GL14.GL_ONE_MINUS_CONSTANT_ALPHA,GL11.GL_ZERO,GL11.GL_ONE);
   RenderSystem.setShader(GameRenderer::getPositionTexColorShader);RenderSystem.setShaderTexture(0,target.getColorTextureId());
   RenderSystem.setShaderColor(1,1,1,1);
   int width=mc.getWindow().getGuiScaledWidth(),height=mc.getWindow().getGuiScaledHeight();
   var matrix=gui.pose().last().pose();var vertices=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX_COLOR);
   vertices.addVertex(matrix,0,0,0).setUv(0,1).setColor(255,255,255,255);
   vertices.addVertex(matrix,0,height,0).setUv(0,0).setColor(255,255,255,255);
   vertices.addVertex(matrix,width,height,0).setUv(1,0).setColor(255,255,255,255);
   vertices.addVertex(matrix,width,0,0).setUv(1,1).setColor(255,255,255,255);
   BufferUploader.drawWithShader(vertices.buildOrThrow());
  } finally {
   capturing=false;
   GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,draw);GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,read);
   RenderSystem.setShader(()->shader);RenderSystem.setShaderTexture(0,texture);RenderSystem.setShaderColor(color[0],color[1],color[2],color[3]);
   RenderSystem.blendFuncSeparate(sourceRgb,destRgb,sourceAlpha,destAlpha);
   GL14.glBlendColor(blendColor[0],blendColor[1],blendColor[2],blendColor[3]);
   if(depth)RenderSystem.enableDepthTest();else RenderSystem.disableDepthTest();
   if(blend)RenderSystem.enableBlend();else RenderSystem.disableBlend();
   RenderSystem.clearColor(clearColor[0],clearColor[1],clearColor[2],clearColor[3]);RenderSystem.clearDepth(clearDepth);
  }
 }
}
