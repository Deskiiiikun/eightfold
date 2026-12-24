package eightfold.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import eightfold.Eightfold;
import eightfold.LordEntity;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.math.MathHelper;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A many-part model read from assets/eightfold/rigs/&lt;name&gt;.json, with walk and attack motion. */
public class RigModel<T extends MobEntity> extends SinglePartEntityModel<T> {
    private record Leg(ModelPart upper, ModelPart lower, int side, int phase) {}

    private final ModelPart root;
    private final List<Leg> legs;
    private final Map<String, ModelPart> named;

    private RigModel(ModelPart root, List<Leg> legs, Map<String, ModelPart> named) {
        this.root = root;
        this.legs = legs;
        this.named = named;
    }

    public static <T extends MobEntity> RigModel<T> load(ResourceManager resources, String name) {
        try (Reader reader = resources.openAsReader(Eightfold.id("rigs/" + name + ".json"))) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            ModelData data = new ModelData();
            Map<String, ModelPartData> built = new HashMap<>();
            Map<String, String> parents = new HashMap<>();
            for (JsonElement element : json.getAsJsonArray("parts")) {
                JsonObject part = element.getAsJsonObject();
                ModelPartBuilder builder = ModelPartBuilder.create();
                for (JsonElement cube : part.getAsJsonArray("c")) {
                    float[] c = floats(cube.getAsJsonArray());
                    builder.uv((int) c[0], (int) c[1]).cuboid(c[2], c[3], c[4], c[5], c[6], c[7]);
                }
                float[] o = floats(part.getAsJsonArray("o")), r = floats(part.getAsJsonArray("r"));
                String id = part.get("n").getAsString();
                String parent = part.get("p").isJsonNull() ? null : part.get("p").getAsString();
                ModelPartData owner = parent != null && built.containsKey(parent) ? built.get(parent) : data.getRoot();
                built.put(id, owner.addChild(id, builder, ModelTransform.of(o[0], o[1], o[2], r[0], r[1], r[2])));
                if (owner != data.getRoot()) parents.put(id, parent);
            }
            JsonArray tex = json.getAsJsonArray("tex");
            ModelPart root = TexturedModelData.of(data, tex.get(0).getAsInt(), tex.get(1).getAsInt()).createModel();
            Map<String, ModelPart> named = new HashMap<>();
            for (String id : built.keySet()) named.put(id, find(root, parents, id));
            List<Leg> legs = new ArrayList<>();
            for (JsonElement element : json.getAsJsonArray("legs")) {
                JsonArray leg = element.getAsJsonArray();
                legs.add(new Leg(named.get(leg.get(0).getAsString()), named.get(leg.get(1).getAsString()),
                        leg.get(2).getAsInt(), leg.get(3).getAsInt()));
            }
            return new RigModel<>(root, legs, named);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException("Missing Eightfold rig " + name, e);
        }
    }

    private static ModelPart find(ModelPart root, Map<String, String> parents, String id) {
        String parent = parents.get(id);
        return parent == null ? root.getChild(id) : find(root, parents, parent).getChild(id);
    }

    private static float[] floats(JsonArray array) {
        float[] out = new float[array.size()];
        for (int i = 0; i < out.length; i++) out[i] = array.get(i).getAsFloat();
        return out;
    }

    @Override
    public ModelPart getPart() {
        return root;
    }

    @Override
    public void setAngles(T entity, float limb, float distance, float age, float headYaw, float headPitch) {
        root.traverse().forEach(ModelPart::resetTransform);
        boolean casting = entity instanceof LordEntity lord && lord.shielded();
        float walk = Math.min(1f, distance * 2f);
        for (int i = 0; i < legs.size(); i++) {
            Leg leg = legs.get(i);
            float swing = MathHelper.sin(limb * 0.6662f + leg.phase * 1.2f + (leg.side > 0 ? 0 : MathHelper.PI)) * 0.5f * walk
                    + MathHelper.sin(age * 0.07f + i) * 0.04f;
            leg.upper.yaw += swing * leg.side;
            leg.lower.yaw += swing * leg.side * 0.5f;
            // the front pair rears up and strikes
            if (i < 2) {
                float strike = MathHelper.sin(handSwingProgress * MathHelper.PI);
                float lift = strike * 0.9f + (casting ? 0.6f + MathHelper.sin(age * 0.3f) * 0.15f : 0);
                leg.upper.roll -= lift * leg.side;
                leg.lower.roll -= lift * leg.side * 0.4f;
            }
        }
        float breathe = MathHelper.sin(age * 0.06f);
        root.pivotY += breathe * (casting ? 1.6f : 0.7f);
        for (int i = 0; i < 2; i++) wave("w" + i + "1", "w" + i + "-1", MathHelper.sin(age * 0.35f + i) * 0.25f);
        for (int i = 0; i < 6; i++) {
            ModelPart tail = named.get("t" + i);
            if (tail != null) tail.pivotX += MathHelper.sin(age * 0.08f + i * 0.6f) * i * 0.5f;
        }
    }

    private void wave(String right, String left, float angle) {
        ModelPart a = named.get(right), b = named.get(left);
        if (a != null) a.roll += angle;
        if (b != null) b.roll -= angle;
    }
}
