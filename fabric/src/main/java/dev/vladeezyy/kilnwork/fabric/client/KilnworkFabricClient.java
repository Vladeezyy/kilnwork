package dev.vladeezyy.kilnwork.fabric.client;

import dev.vladeezyy.kilnwork.client.KilnworkClient;
import dev.vladeezyy.kilnwork.fabric.KilnworkFabric;
import dev.vladeezyy.kilnwork.platform.ClientLoaderHooks;
import dev.vladeezyy.kilnwork.platform.LoaderHooks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.packs.PackType;

import java.util.List;

/**
 * Client entry of Kilnwork on Fabric. Mods built on Kilnwork call {@link #register()} at the end of their client
 * initializer: it applies the {@link ClientLoaderHooks} and client packet handlers added so far.
 */
public class KilnworkFabricClient implements ClientModInitializer {
  private static int appliedListeners, appliedRenderers, appliedScreens, appliedPackets;

  @Override
  public void onInitializeClient() {
    KilnworkClient.init();
    HudElementRegistry.addLast(dev.vladeezyy.kilnwork.Kilnwork.id("gauge_tooltip"), graphics -> KilnworkClient.renderGaugeTooltip(graphics));
    register();
  }

  public static synchronized void register() {
    List<LoaderHooks.ReloadListener> listeners = ClientLoaderHooks.reloadListeners();
    for (; appliedListeners < listeners.size(); appliedListeners++) {
      LoaderHooks.ReloadListener listener = listeners.get(appliedListeners);
      ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(listener.id(), listener.listener());
    }
    List<ClientLoaderHooks.Renderer<?, ?>> renderers = ClientLoaderHooks.renderers();
    for (; appliedRenderers < renderers.size(); appliedRenderers++) {
      registerRenderer(renderers.get(appliedRenderers));
    }
    List<ClientLoaderHooks.ScreenFactory<?, ?>> screens = ClientLoaderHooks.screens();
    for (; appliedScreens < screens.size(); appliedScreens++) {
      registerScreen(screens.get(appliedScreens));
    }
    List<LoaderHooks.ClientboundPacket<?>> packets = LoaderHooks.clientboundPackets();
    for (; appliedPackets < packets.size(); appliedPackets++) {
      registerReceiver(packets.get(appliedPackets));
    }
  }

  /** Since 26.4 renderers and screens are client registries, keyed by the id of their type */
  private static void registerRenderer(ClientLoaderHooks.Renderer<?, ?> renderer) {
    Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(renderer.type().get()), renderer.provider());
  }

  private static void registerScreen(ClientLoaderHooks.ScreenFactory<?, ?> screen) {
    Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(screen.type().get()), screen.constructor());
  }

  private static <P extends CustomPacketPayload> void registerReceiver(LoaderHooks.ClientboundPacket<P> packet) {
    ClientPlayNetworking.registerGlobalReceiver(packet.type(), (payload, context) -> context.client().execute(() -> packet.handler().accept(payload, context.player())));
  }
}
