#!/usr/bin/env python3
import json
from pathlib import Path
import sys

project = Path(sys.argv[1])
geo_dir = project / "src/main/resources/assets/moviepiglins/bedrock_source/resource_pack/models/entity"
out = project / "src/main/java/com/moviepiglins/client/model/MoviePiglinModel.java"
mobs = ("movie_piglin", "tusk_warlord", "hog_sovereign", "glutton_sovereign")

def jf(value):
    value = float(value)
    return f"{int(value)}.0F" if value.is_integer() else f"{value}F"

lines = [
    "package com.moviepiglins.client.model;", "",
    "import net.minecraft.util.Mth;",
    "import net.minecraft.client.model.EntityModel;",
    "import net.minecraft.client.model.geom.builders.LayerDefinition;",
    "import net.minecraft.client.model.geom.ModelLayerLocation;",
    "import net.minecraft.client.model.geom.ModelPart;",
    "import net.minecraft.client.model.geom.PartPose;",
    "import net.minecraft.client.model.geom.builders.CubeListBuilder;",
    "import net.minecraft.client.model.geom.builders.MeshDefinition;",
    "import net.minecraft.client.model.geom.builders.PartDefinition;",
    "import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;",
    "import net.minecraft.resources.Identifier;", "",
    "public final class MoviePiglinModel extends EntityModel<LivingEntityRenderState> {"
]
for mob in mobs:
    lines.append(f'    public static final ModelLayerLocation {mob.upper()}_LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath("moviepiglins", "{mob}"), "main");')
lines += ["", "    private final ModelPart head;", "    private final ModelPart arm_r;", "    private final ModelPart arm_l;", "    private final ModelPart leg_r;", "    private final ModelPart leg_l;", "",
          "    public MoviePiglinModel(ModelPart root) {", "        super(root);", '        this.head = root.getChild("head");', '        this.arm_r = root.getChild("arm_r");', '        this.arm_l = root.getChild("arm_l");', '        this.leg_r = root.getChild("leg_r");', '        this.leg_l = root.getChild("leg_l");', "    }", ""]
for mob in mobs:
    geometry = json.loads((geo_dir / f"{mob}.geo.json").read_text(encoding="utf-8"))["minecraft:geometry"][0]
    desc = geometry["description"]
    lines += [f"    public static LayerDefinition create_{mob}_layer() {{", "        MeshDefinition mesh = new MeshDefinition();", "        PartDefinition root = mesh.getRoot();"]
    for bone in geometry["bones"]:
        px, py, pz = bone["pivot"]
        lines.append(f'        addBone(root, "{bone["name"]}", {jf(px)}, {jf(24-py)}, {jf(pz)}, new float[][] {{')
        for cube in bone.get("cubes", []):
            ox, oy, oz = cube["origin"]
            sx, sy, sz = cube["size"]
            u, v = cube["uv"]
            values = [ox-px, py-oy-sy, oz-pz, sx, sy, sz, u, v]
            lines.append("                {" + ", ".join(jf(v) for v in values) + "},")
        lines.append("        });")
    lines += [f'        return LayerDefinition.create(mesh, {desc["texture_width"]}, {desc["texture_height"]});', "    }", ""]
lines += [
    "    private static void addBone(PartDefinition root, String name, float px, float py, float pz, float[][] cubes) {",
    "        CubeListBuilder builder = CubeListBuilder.create();",
    "        for (float[] cube : cubes) builder.texOffs((int) cube[6], (int) cube[7]).addBox(cube[0], cube[1], cube[2], cube[3], cube[4], cube[5]);",
    "        root.addOrReplaceChild(name, builder, PartPose.offset(px, py, pz));",
    "    }", "", "    @Override", "    public void setupAnim(LivingEntityRenderState state) {", "        super.setupAnim(state);",
    "        head.xRot = state.xRot * ((float) Math.PI / 180.0F);",
    "        head.yRot = state.yRot * ((float) Math.PI / 180.0F);",
    "        float walk = state.walkAnimationPos * 1.9F;",
    "        float amount = Mth.clamp(state.walkAnimationSpeed * 2.0F, 0.0F, 1.0F);",
    "        leg_r.xRot = Mth.cos(walk) * 0.70F * amount;",
    "        leg_l.xRot = -Mth.cos(walk) * 0.70F * amount;",
    "        arm_r.xRot = -Mth.cos(walk) * 0.61F * amount;",
    "        arm_l.xRot = Mth.cos(walk) * 0.61F * amount;",
    "    }", "}"
]
out.parent.mkdir(parents=True, exist_ok=True)
out.write_text("\n".join(lines) + "\n", encoding="utf-8")
print("Generated original Bedrock geometry models for all four MoviePiglins.")
