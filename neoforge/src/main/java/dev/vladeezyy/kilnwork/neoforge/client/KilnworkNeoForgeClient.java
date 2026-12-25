package dev.vladeezyy.kilnwork.neoforge.client;

import dev.vladeezyy.kilnwork.Kilnwork;
import dev.vladeezyy.kilnwork.client.KilnworkClient;
import dev.vladeezyy.kilnwork.client.model.RetexturedBlockModel;
import dev.vladeezyy.kilnwork.client.model.RetexturedItemModel;
import dev.vladeezyy.kilnwork.client.model.RetexturedModelLoader;
import dev.vladeezyy.kilnwork.client.model.RetexturedQuads;
import dev.vladeezyy.kilnwork.platform.ClientLoaderHooks;
import dev.vladeezyy.kilnwork.retexture.RetexturedBlock;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLConstructModEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderHudEvent;
import net.neoforged.neoforge.client.registries.NeoForgeClientRegistries;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/** Client side of Kilnwork on NeoForge: applies {@link ClientLoaderHooks} of every mod, the gauge tooltip and the retextured models */
@EventBusSubscriber(modid = Kilnwork.MOD_ID, value = Dist.CLIENT)
public final class KilnworkNeoForgeClient {
  private KilnworkNeoForgeClient() {}

  @SubscribeEvent
  static void construct(FMLConstructModEvent event) {
    KilnworkClient.init();
    NeoForge.EVENT_BUS.addListener(RenderHudEvent.Post.class, gui -> KilnworkClient.renderGaugeTooltip(gui.getGuiGraphics()));
  }

  @SubscribeEvent
  static void registerReloadListeners(AddClientReloadListenersEvent event) {
    ClientLoaderHooks.reloadListeners().forEach(listener -> event.addListener(listener.id(), listener.listener()));
  }

  /** Since 26.4 renderers, screens, model loaders and item model types are client registries, keyed by the id of their type */
  @SubscribeEvent
  static void registerClient(RegisterEvent event) {
    event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> {
      for (ClientLoaderHooks.Renderer<?, ?> renderer : ClientLoaderHooks.renderers()) {
        helper.register(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(renderer.type().get()), renderer.provider());
      }
    });
    event.register(ClientRegistries.MENU_SCREEN, helper -> {
      for (ClientLoaderHooks.ScreenFactory<?, ?> screen : ClientLoaderHooks.screens()) {
        helper.register(BuiltInRegistries.MENU.getKey(screen.type().get()), screen.constructor());
      }
    });
    event.register(NeoForgeClientRegistries.Keys.UNBAKED_MODEL_LOADER, helper -> helper.register(RetexturedModelLoader.ID, RetexturedModelLoader.INSTANCE));
    event.register(ClientRegistries.ITEM_MODEL_TYPE, helper -> helper.register(RetexturedItemModel.ID, RetexturedItemModel.Unbaked.MAP_CODEC));
  }

  @SubscribeEvent
  static void wrapModels(ModelEvent.ModifyBakingResult event) {
    List<Map.Entry<Predicate<Block>, Function<BlockStateModel, BlockStateModel>>> wrappers = new java.util.ArrayList<>(KilnworkClient.modelWrappers());
    wrappers.add(Map.entry(block -> block instanceof RetexturedBlock, RetexturedBlockModel::new));
    event.getBakingResult().blockStateModels().replaceAll((state, model) -> {
      for (Map.Entry<Predicate<Block>, Function<BlockStateModel, BlockStateModel>> wrapper : wrappers) {
        if (wrapper.getKey().test(state.getBlock())) {
          return wrapper.getValue().apply(model);
        }
      }
      return model;
    });
  }

  @SubscribeEvent
  static void bakingCompleted(ModelEvent.BakingCompleted event) {
    RetexturedQuads.bakingCompleted();
  }
}
