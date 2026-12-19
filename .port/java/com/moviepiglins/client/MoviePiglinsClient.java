package com.moviepiglins.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.moviepiglins.MoviePiglins;
import com.moviepiglins.client.model.MoviePiglinModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = MoviePiglins.MOD_ID, value = Dist.CLIENT)
public final class MoviePiglinsClient {
    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(MoviePiglins.MOD_ID, "textures/entity/" + name + ".png");
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(MoviePiglinModel.MOVIE_PIGLIN_LAYER, MoviePiglinModel::create_movie_piglin_layer);
        event.registerLayerDefinition(MoviePiglinModel.TUSK_WARLORD_LAYER, MoviePiglinModel::create_tusk_warlord_layer);
        event.registerLayerDefinition(MoviePiglinModel.HOG_SOVEREIGN_LAYER, MoviePiglinModel::create_hog_sovereign_layer);
        event.registerLayerDefinition(MoviePiglinModel.GLUTTON_SOVEREIGN_LAYER, MoviePiglinModel::create_glutton_sovereign_layer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MoviePiglins.MOVIE_PIGLIN.get(), c -> new Renderer<>(c,
                MoviePiglinModel.MOVIE_PIGLIN_LAYER, texture("movie_piglin"), texture("movie_piglin_dead"), 0.35F));
        event.registerEntityRenderer(MoviePiglins.TUSK_WARLORD.get(), c -> new Renderer<>(c,
                MoviePiglinModel.TUSK_WARLORD_LAYER, texture("tusk_warlord"), texture("tusk_warlord_dead"), 0.75F));
        event.registerEntityRenderer(MoviePiglins.HOG_SOVEREIGN.get(), c -> new Renderer<>(c,
                MoviePiglinModel.HOG_SOVEREIGN_LAYER, texture("hog_sovereign"), texture("hog_sovereign_dead"), 1.0F));
        event.registerEntityRenderer(MoviePiglins.GLUTTON_SOVEREIGN.get(), c -> new Renderer<>(c,
                MoviePiglinModel.GLUTTON_SOVEREIGN_LAYER, texture("glutton_sovereign"), texture("glutton_sovereign_dead"), 1.0F));
    }

    public static final class RenderState extends LivingEntityRenderState {
        public boolean corpse;
    }

    public static final class Renderer<T extends MoviePiglins.AbstractMoviePiglinEntity>
            extends MobRenderer<T, RenderState, MoviePiglinModel> {
        private final Identifier aliveTexture;
        private final Identifier deadTexture;

        public Renderer(EntityRendererProvider.Context context, ModelLayerLocation layer,
                        Identifier aliveTexture, Identifier deadTexture, float shadow) {
            super(context, new MoviePiglinModel(context.bakeLayer(layer)), shadow);
            this.aliveTexture = aliveTexture;
            this.deadTexture = deadTexture;
        }

        @Override
        public RenderState createRenderState() {
            return new RenderState();
        }

        @Override
        public void extractRenderState(T entity, RenderState state, float partialTick) {
            super.extractRenderState(entity, state, partialTick);
            state.corpse = entity.isMoviePiglinCorpse();
        }

        @Override
        public Identifier getTextureLocation(RenderState state) {
            return state.corpse ? deadTexture : aliveTexture;
        }

        @Override
        protected void setupRotations(RenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
            super.setupRotations(state, poseStack, bodyRot, entityScale);
            if (state.corpse) {
                poseStack.translate(0.0D, 0.45D, 0.0D);
                poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
            }
        }
    }

    private MoviePiglinsClient() {}
}
