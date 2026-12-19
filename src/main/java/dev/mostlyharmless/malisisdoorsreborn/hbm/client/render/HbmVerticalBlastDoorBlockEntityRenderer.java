package dev.mostlyharmless.malisisdoorsreborn.hbm.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.mostlyharmless.malisisdoorsreborn.client.render.door.CustomDoorBreakingOverlay;
import dev.mostlyharmless.malisisdoorsreborn.core.MdrDefaults;
import dev.mostlyharmless.malisisdoorsreborn.hbm.block.HbmVerticalBlastDoorBlock;
import dev.mostlyharmless.malisisdoorsreborn.hbm.blockentity.HbmVerticalBlastDoorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class HbmVerticalBlastDoorBlockEntityRenderer implements BlockEntityRenderer<HbmVerticalBlastDoorBlockEntity, HbmVerticalBlastDoorBlockEntityRenderer.VerticalBlastDoorRenderState> {

    private static final String MODEL_ROOT = "assets/malisisdoorsreborn/models/pheodoors/";
    private static final String TEXTURE_ROOT = MdrDefaults.MOD_ID + ":block/hbm_vertical_blast_door_";
    private static final Identifier BLOCK_ATLAS_ID = Identifier.withDefaultNamespace("blocks");
    private static final ObjModel BASE = ObjModel.load(MODEL_ROOT + "blast_door_base.obj");
    private static final ObjModel TOP = ObjModel.load(MODEL_ROOT + "blast_door_block.obj");
    private static final ObjModel[] BASE_VARIANTS = frameVariants(BASE);
    private static final ObjModel[] TOP_VARIANTS = frameVariants(TOP);
    private static final ObjModel SLIDER = ObjModel.load(MODEL_ROOT + "blast_door_slider.obj");
    private static final ObjModel TOOTH = ObjModel.load(MODEL_ROOT + "blast_door_tooth.obj");
    private static final Identifier BASE_TEXTURE = Identifier.parse(TEXTURE_ROOT + "base");
    private static final Identifier TOP_TEXTURE = Identifier.parse(TEXTURE_ROOT + "top");
    private static final Identifier SLIDER_TEXTURE = Identifier.parse(TEXTURE_ROOT + "slider");
    private static final Identifier[] TOOTH_TEXTURES = {
            Identifier.parse(TEXTURE_ROOT + "skin_default"),
            Identifier.parse(TEXTURE_ROOT + "skin_plain"),
            Identifier.parse(TEXTURE_ROOT + "skin_red_hazard")
    };

    @SuppressWarnings("unused")
    public HbmVerticalBlastDoorBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
    }

    @Override
    public int getViewDistance() {
        return MdrDefaults.LARGE_SPECIAL_DOOR_VIEW_DISTANCE;
    }

    @Override
    public @NotNull AABB getRenderBoundingBox(@NotNull final HbmVerticalBlastDoorBlockEntity be) {
        final BlockPos pos = be.getBlockPos();
        return new AABB(
                pos.getX() - 1.0D, pos.getY(), pos.getZ() - 1.0D,
                pos.getX() + 2.0D, pos.getY() + 7.0D, pos.getZ() + 2.0D
        );
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public @NotNull VerticalBlastDoorRenderState createRenderState() {
        return new VerticalBlastDoorRenderState();
    }

    @Override
    public void extractRenderState(@NotNull final HbmVerticalBlastDoorBlockEntity be,
                                   @NotNull final VerticalBlastDoorRenderState renderState,
                                   final float partialTick,
                                   @NotNull final Vec3 cameraPos,
                                   @Nullable final ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(be, renderState, partialTick, cameraPos,
                CustomDoorBreakingOverlay.shouldRenderNormalDuringVanillaBreakingPass(crumblingOverlay, be.getBlockPos())
                        ? null : crumblingOverlay);
        renderState.facing = null;
        final BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof HbmVerticalBlastDoorBlock)
                || state.getValue(HbmVerticalBlastDoorBlock.PART) != HbmVerticalBlastDoorBlock.HbmVerticalBlastDoorPart.ROOT) return;
        renderState.facing = state.getValue(HbmVerticalBlastDoorBlock.FACING);
        renderState.progress = be.getProgress(partialTick);
        renderState.skinIndex = state.getValue(HbmVerticalBlastDoorBlock.SKIN);
        renderState.frameVariant = frameVariant(be);
        renderState.packedLight = renderState.lightCoords;
    }

    @Override
    public void submit(@NotNull final VerticalBlastDoorRenderState renderState,
                       @NotNull final PoseStack poseStack,
                       @NotNull final SubmitNodeCollector collector,
                       @NotNull final CameraRenderState cameraState) {
        if (renderState.facing == null) return;
        submitModel(poseStack, collector, renderState.packedLight, 0, renderState.facing,
                renderState.progress, renderState.skinIndex, renderState.frameVariant);
    }

    public static void submitItem(@NotNull final PoseStack poseStack, @NotNull final SubmitNodeCollector collector,
                                  final int packedLight, final int packedOverlay, final int skinIndex) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.scale(0.135F, 0.135F, 0.135F);
        poseStack.translate(-0.5F, -3.5F, -0.5F);
        submitModel(poseStack, collector, packedLight, packedOverlay, Direction.SOUTH, 0.0F, skinIndex, 0);
        poseStack.popPose();
    }

    private static TextureAtlasSprite spriteFor(final Identifier texture) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(BLOCK_ATLAS_ID).getSprite(texture);
    }

    @SuppressWarnings("resource")
    private static void submitModel(final PoseStack pose, final SubmitNodeCollector collector, final int light,
                                    final int overlay, final Direction facing, final float progress, final int skin, final int frameVariant) {
        final TextureAtlasSprite baseSprite = spriteFor(BASE_TEXTURE);
        final TextureAtlasSprite topSprite = spriteFor(TOP_TEXTURE);
        final TextureAtlasSprite sliderSprite = spriteFor(SLIDER_TEXTURE);
        final TextureAtlasSprite toothSprite = spriteFor(TOOTH_TEXTURES[Math.floorMod(skin, TOOTH_TEXTURES.length)]);
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(switch (facing) {
            case NORTH -> 90.0F;
            case SOUTH -> 270.0F;
            case EAST -> 0.0F;
            default -> 180.0F;
        }));
        collector.submitCustomGeometry(pose, RenderTypes.cutoutMovingBlock(), (p, vertices) ->
                BASE_VARIANTS[frameVariant].render(p, vertices, baseSprite, light, overlay));
        pose.pushPose();
        pose.translate(0.0F, 3.0F, 0.0F);
        collector.submitCustomGeometry(pose, RenderTypes.cutoutMovingBlock(), (p, vertices) ->
                TOP_VARIANTS[frameVariant].render(p, vertices, topSprite, light, overlay));
        pose.popPose();
        final float extension = 5.0F * (1.0F - progress);
        pose.translate(0.0F, 5.0F - extension, 0.0F);
        collector.submitCustomGeometry(pose, RenderTypes.cutoutMovingBlock(), (p, vertices) ->
                TOOTH.render(p, vertices, toothSprite, light, overlay));
        if (extension > 1.0F) {
            for (int i = 1; i < 5 && extension > i; i++) {
                collector.submitCustomGeometry(pose, RenderTypes.cutoutMovingBlock(), (p, vertices) ->
                        SLIDER.render(p, vertices, sliderSprite, light, overlay));
                pose.translate(0.0F, 1.0F, 0.0F);
            }
        }
        pose.popPose();
    }

    private static int frameVariant(final HbmVerticalBlastDoorBlockEntity be) {
        final Level level = be.getLevel();
        if (level == null) return 0;
        final Direction facing = be.getBlockState().getValue(HbmVerticalBlastDoorBlock.FACING);
        final Direction across = facing.getClockWise();
        final BlockPos root = be.getBlockPos();
        int variant = 0;
        if (hasAdjacentColumn(level, root.relative(across.getOpposite()), facing)) variant |= 1;
        if (hasAdjacentColumn(level, root.relative(across), facing)) variant |= 2;
        return variant;
    }

    private static boolean hasAdjacentColumn(final Level level, final BlockPos pos, final Direction facing) {
        if (!level.isLoaded(pos)) return false;
        final BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof HbmVerticalBlastDoorBlock
                && state.getValue(HbmVerticalBlastDoorBlock.PART) == HbmVerticalBlastDoorBlock.HbmVerticalBlastDoorPart.ROOT
                && state.getValue(HbmVerticalBlastDoorBlock.FACING) == facing;
    }

    private static ObjModel[] frameVariants(final ObjModel model) {
        return new ObjModel[] {model, model.clipZ(-0.5F, true), model.clipZ(0.5F, false),
                model.clipZ(-0.5F, true).clipZ(0.5F, false)};
    }

    private record ObjModel(List<ObjFace> faces) {
        private ObjModel clipZ(final float boundary, final boolean keepGreater) {
            final List<ObjFace> clipped = new ArrayList<>();
            for (ObjFace face : faces) {
                final List<ObjVertex> polygon = new ArrayList<>();
                ObjVertex previous = face.vertices[face.vertices.length - 1];
                boolean previousInside = keepGreater ? previous.z >= boundary : previous.z <= boundary;
                for (ObjVertex current : face.vertices) {
                    final boolean inside = keepGreater ? current.z >= boundary : current.z <= boundary;
                    if (inside != previousInside) {
                        polygon.add(previous.lerp(current, (boundary - previous.z) / (current.z - previous.z)));
                    }
                    if (inside) polygon.add(current);
                    previous = current;
                    previousInside = inside;
                }
                if (polygon.size() >= 3) clipped.add(new ObjFace(polygon.toArray(ObjVertex[]::new)));
            }
            return new ObjModel(List.copyOf(clipped));
        }

        private static ObjModel load(final String path) {
            final List<float[]> positions = new ArrayList<>();
            final List<float[]> uvs = new ArrayList<>();
            final List<float[]> normals = new ArrayList<>();
            final List<ObjFace> faces = new ArrayList<>();
            try (InputStream input = HbmVerticalBlastDoorBlockEntityRenderer.class.getClassLoader().getResourceAsStream(path)) {
                if (input == null) return new ObjModel(List.of());
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        final String[] parts = line.trim().split("\\s+");
                        switch (parts[0]) {
                            case "v" -> positions.add(new float[] {Float.parseFloat(parts[1]), Float.parseFloat(parts[2]), Float.parseFloat(parts[3])});
                            case "vt" -> uvs.add(new float[] {Float.parseFloat(parts[1]), 1.0F - Float.parseFloat(parts[2])});
                            case "vn" -> normals.add(new float[] {Float.parseFloat(parts[1]), Float.parseFloat(parts[2]), Float.parseFloat(parts[3])});
                            case "f" -> addFace(parts, positions, uvs, normals, faces);
                            default -> {}
                        }
                    }
                }
            } catch (IOException | RuntimeException ignored) {
                return new ObjModel(List.of());
            }
            return new ObjModel(List.copyOf(faces));
        }

        private void render(final PoseStack.Pose pose, final VertexConsumer vertices, final TextureAtlasSprite sprite, final int light, final int overlay) {
            for (ObjFace face : faces) face.render(pose, vertices, sprite, light, overlay);
        }

        private static void addFace(final String[] parts,
                                    final List<float[]> positions,
                                    final List<float[]> uvs,
                                    final List<float[]> normals,
                                    final List<ObjFace> current) {
            if (current == null || parts.length < 4) return;
            final ObjVertex[] vertices = new ObjVertex[parts.length - 1];
            for (int i = 1; i < parts.length; i++) {
                vertices[i - 1] = vertex(parts[i], positions, uvs, normals);
            }

            if (vertices.length <= 4) {
                current.add(new ObjFace(vertices));
                return;
            }

            for (int i = 1; i < vertices.length - 1; i++) {
                current.add(new ObjFace(new ObjVertex[] {vertices[0], vertices[i], vertices[i + 1]}));
            }
        }

        private static ObjVertex vertex(final String token,
                                        final List<float[]> positions,
                                        final List<float[]> uvs,
                                        final List<float[]> normals) {
            final String[] indices = token.split("/");
            final float[] position = positions.get(parseObjIndex(indices[0], positions.size()));
            float u = 0.0F;
            float v = 0.0F;
            if (indices.length > 1 && !indices[1].isEmpty()) {
                final float[] uv = uvs.get(parseObjIndex(indices[1], uvs.size()));
                u = uv[0];
                v = uv[1];
            }

            float nx = 0.0F;
            float ny = 1.0F;
            float nz = 0.0F;
            if (indices.length > 2 && !indices[2].isEmpty()) {
                final float[] normal = normals.get(parseObjIndex(indices[2], normals.size()));
                nx = normal[0];
                ny = normal[1];
                nz = normal[2];
            }

            return new ObjVertex(position[0], position[1], position[2], u, v, nx, ny, nz);
        }

        private static int parseObjIndex(final String value, final int size) {
            final int parsed = Integer.parseInt(value);
            return parsed < 0 ? size + parsed : parsed - 1;
        }
    }

    private record ObjFace(ObjVertex[] vertices) {
        private void render(final PoseStack.Pose pose, final VertexConsumer consumer, final TextureAtlasSprite sprite, final int light, final int overlay) {
            emitPolygon(List.of(vertices), pose, consumer, sprite, light, overlay);
        }

        private static void emitPolygon(final List<ObjVertex> vertices,
                                        final PoseStack.Pose pose,
                                        final VertexConsumer vertexConsumer,
                                 final TextureAtlasSprite sprite,
                                        final int packedLight,
                                        final int packedOverlay) {
            if (vertices.size() < 3) return;

            if (vertices.size() == 4) {
                for (ObjVertex vertex : vertices) {
                    emit(vertex, pose, vertexConsumer, sprite, packedLight, packedOverlay);
                }
                return;
            }

            final ObjVertex first = vertices.getFirst();
            for (int i = 1; i < vertices.size() - 1; i++) {
                final ObjVertex second = vertices.get(i);
                final ObjVertex third = vertices.get(i + 1);
                emit(first, pose, vertexConsumer, sprite, packedLight, packedOverlay);
                emit(second, pose, vertexConsumer, sprite, packedLight, packedOverlay);
                emit(third, pose, vertexConsumer, sprite, packedLight, packedOverlay);
                emit(third, pose, vertexConsumer, sprite, packedLight, packedOverlay);
            }
        }

        private static void emit(final ObjVertex vertex,
                                 final PoseStack.Pose pose,
                                 final VertexConsumer vertexConsumer,
                                 final TextureAtlasSprite sprite,
                                 final int packedLight,
                                 final int packedOverlay) {
            final Matrix4f poseMatrix = pose.pose();
            vertexConsumer.addVertex(poseMatrix, vertex.x, vertex.y, vertex.z)
                    .setColor(255, 255, 255, 255)
                    .setUv(sprite.getU0() + (sprite.getU1() - sprite.getU0()) * vertex.u,
                            sprite.getV0() + (sprite.getV1() - sprite.getV0()) * vertex.v)
                    .setOverlay(packedOverlay)
                    .setUv2(packedLight & 0xFFFF, packedLight >> 16)
                    .setNormal(pose, vertex.nx, vertex.ny, vertex.nz);
        }
    }

    private record ObjVertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        private ObjVertex lerp(final ObjVertex other, final float amount) {
            return new ObjVertex(x + (other.x - x) * amount, y + (other.y - y) * amount,
                    z + (other.z - z) * amount, u + (other.u - u) * amount, v + (other.v - v) * amount,
                    nx + (other.nx - nx) * amount, ny + (other.ny - ny) * amount, nz + (other.nz - nz) * amount);
        }
    }

    public static final class VerticalBlastDoorRenderState extends BlockEntityRenderState {
        private Direction facing;
        private float progress;
        private int skinIndex;
        private int frameVariant;
        private int packedLight;
    }
}
