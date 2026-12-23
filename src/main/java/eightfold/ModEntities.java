package eightfold;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEntities {
    public static final EntityType<SpiderPartnerEntity> SPIDER_PARTNER = Registry.register(Registries.ENTITY_TYPE,
            Eightfold.id("spider_partner"), EntityType.Builder.create(SpiderPartnerEntity::new, SpawnGroup.MISC)
                    .dimensions(0.7f, 0.45f).build("spider_partner"));

    public static final EntityType<ForestFangEntity> FOREST_FANG = Registry.register(Registries.ENTITY_TYPE,
            Eightfold.id("forest_fang"), EntityType.Builder.create(ForestFangEntity::new, SpawnGroup.MONSTER)
                    .dimensions(2.8f, 1.8f).build("forest_fang"));

    public static final EntityType<SkyWeaverEntity> SKY_WEAVER = Registry.register(Registries.ENTITY_TYPE,
            Eightfold.id("sky_weaver"), EntityType.Builder.create(SkyWeaverEntity::new, SpawnGroup.MONSTER)
                    .dimensions(2.8f, 1.8f).build("sky_weaver"));

    public static final EntityType<VolcanoCrusherEntity> VOLCANO_CRUSHER = Registry.register(Registries.ENTITY_TYPE,
            Eightfold.id("volcano_crusher"), EntityType.Builder.<VolcanoCrusherEntity>create(VolcanoCrusherEntity::new, SpawnGroup.MONSTER)
                    .dimensions(3.2f, 2.1f).makeFireImmune().build("volcano_crusher"));

    public static final EntityType<StormRunnerEntity> STORM_RUNNER = Registry.register(Registries.ENTITY_TYPE,
            Eightfold.id("storm_runner"), EntityType.Builder.<StormRunnerEntity>create(StormRunnerEntity::new, SpawnGroup.MONSTER)
                    .dimensions(2.6f, 1.6f).build("storm_runner"));

    public static final EntityType<FrostQueenEntity> FROST_QUEEN = Registry.register(Registries.ENTITY_TYPE,
            Eightfold.id("frost_queen"), EntityType.Builder.<FrostQueenEntity>create(FrostQueenEntity::new, SpawnGroup.MONSTER)
                    .dimensions(3.2f, 2.4f).build("frost_queen"));

    public static final EntityType<RiftHunterEntity> RIFT_HUNTER = Registry.register(Registries.ENTITY_TYPE,
            Eightfold.id("rift_hunter"), EntityType.Builder.<RiftHunterEntity>create(RiftHunterEntity::new, SpawnGroup.MONSTER)
                    .dimensions(2.8f, 2.0f).build("rift_hunter"));

    public static final EntityType<SandPharaohEntity> SAND_PHARAOH = Registry.register(Registries.ENTITY_TYPE,
            Eightfold.id("sand_pharaoh"), EntityType.Builder.<SandPharaohEntity>create(SandPharaohEntity::new, SpawnGroup.MONSTER)
                    .dimensions(3.4f, 2.2f).build("sand_pharaoh"));

    public static final EntityType<EclipseEmpressEntity> ECLIPSE_EMPRESS = Registry.register(Registries.ENTITY_TYPE,
            Eightfold.id("eclipse_empress"), EntityType.Builder.<EclipseEmpressEntity>create(EclipseEmpressEntity::new, SpawnGroup.MONSTER)
                    .dimensions(4.0f, 2.8f).build("eclipse_empress"));

    public static final EntityType<HollowScorpionEntity> HOLLOW_SCORPION = Registry.register(Registries.ENTITY_TYPE,
            Eightfold.id("hollow_scorpion"), EntityType.Builder.<HollowScorpionEntity>create(HollowScorpionEntity::new, SpawnGroup.MONSTER)
                    .dimensions(3.0f, 1.8f).build("hollow_scorpion"));

    public static final EntityType<HavenNpcEntity> HAVEN_NPC = Registry.register(Registries.ENTITY_TYPE,
            Eightfold.id("haven_npc"), EntityType.Builder.create(HavenNpcEntity::new, SpawnGroup.MISC)
                    .dimensions(0.6f, 1.95f).build("haven_npc"));

    private ModEntities() {}

    public static void init() {
        FabricDefaultAttributeRegistry.register(SPIDER_PARTNER, SpiderPartnerEntity.attributes());
        FabricDefaultAttributeRegistry.register(HAVEN_NPC, HavenNpcEntity.attributes());
        FabricDefaultAttributeRegistry.register(FOREST_FANG, LordEntity.attributes(220, 7, 0.3));
        FabricDefaultAttributeRegistry.register(SKY_WEAVER, LordEntity.attributes(300, 8, 0.33));
        FabricDefaultAttributeRegistry.register(VOLCANO_CRUSHER, LordEntity.attributes(400, 10, 0.26));
        FabricDefaultAttributeRegistry.register(STORM_RUNNER, LordEntity.attributes(480, 10, 0.36));
        FabricDefaultAttributeRegistry.register(FROST_QUEEN, LordEntity.attributes(580, 11, 0.28));
        FabricDefaultAttributeRegistry.register(RIFT_HUNTER, LordEntity.attributes(700, 12, 0.33));
        FabricDefaultAttributeRegistry.register(SAND_PHARAOH, LordEntity.attributes(820, 12, 0.27));
        FabricDefaultAttributeRegistry.register(ECLIPSE_EMPRESS, LordEntity.attributes(1000, 14, 0.28));
        FabricDefaultAttributeRegistry.register(HOLLOW_SCORPION, LordEntity.attributes(650, 11, 0.3));
    }
}
