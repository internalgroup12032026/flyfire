package flyfire.data.world.forest;

/**
 * Mô tả danh sách tài nguyên model trong {@code assets/models/} (phân nhóm {@code trees/}, {@code props/}, {@code grass/}, {@code rocks/}).
 */
public enum ForestPropSpec {
    TREE_SMALL("models/trees/pine_tree_01_small.glb", Kind.TREE, 0.70f, 1.3f, 8.4f, true),
    TREE_MEDIUM("models/trees/pine_tree_02_medium.glb", Kind.TREE, 0.85f, 1.7f, 12.2f, true),
    TREE_TALL("models/trees/pine_tree_03_tall.glb", Kind.TREE, 0.98f, 2.0f, 16.0f, true),
    TREE_GIANT("models/trees/pine_tree_04_giant.glb", Kind.TREE, 1.10f, 2.1f, 19.6f, true),

    PINE_ANCIENT_01("models/trees/pine_ancient_01.glb", Kind.TREE, 1.60f, 5.0f, 33.8f, true),
    PINE_ANCIENT_02("models/trees/pine_ancient_02.glb", Kind.TREE, 1.75f, 5.5f, 40.04f, true),
    PINE_ANCIENT_03("models/trees/pine_ancient_03.glb", Kind.TREE, 1.95f, 6.2f, 49.4f, true),
    PINE_ANCIENT_04_BARE("models/trees/pine_ancient_04_bare.glb", Kind.TREE, 1.60f, 4.4f, 35.5f, true),

    STUMP_CHOPPED("models/props/pine_stump_01_chopped.glb", Kind.STUMP, 0.55f, 0.8f, 0.9f, false),
    STUMP_AXE_CUT("models/props/pine_stump_02_axe_cut.glb", Kind.STUMP, 0.60f, 0.9f, 1.2f, false),
    STUMP_BROKEN("models/props/pine_stump_03_broken.glb", Kind.STUMP, 0.55f, 0.8f, 2.3f, false),
    STUMP_NATURAL("models/props/pine_stump_04_natural.glb", Kind.STUMP, 1.15f, 1.9f, 3.05f, false),
    STUMP_SPLIT("models/props/pine_stump_05_split.glb", Kind.STUMP, 1.15f, 1.9f, 3.66f, false),

    LOG_MEDIUM("models/props/pine_log_01_broken.glb", Kind.LOG, 1.45f, 3.2f, 0.9f, false),
    LOG_LONG("models/props/pine_log_02_broken.glb", Kind.LOG, 1.85f, 4.6f, 1.1f, false),
    LOG_HOLLOW("models/props/pine_log_03_hollow.glb", Kind.LOG, 1.90f, 3.2f, 1.37f, false),

    GRASS_GROUND("models/grass/grass_ground_01.glb", Kind.GRASS, 0.22f, 0.45f, 0.36f, true),
    GRASS_GROUND_02("models/grass/grass_ground_02.glb", Kind.GRASS, 0.22f, 0.48f, 0.29f, true),
    GRASS_GROUND_03("models/grass/grass_ground_03.glb", Kind.GRASS, 0.22f, 0.50f, 0.42f, true),
    GRASS_GROUND_04("models/grass/grass_ground_04.glb", Kind.GRASS, 0.22f, 0.48f, 0.35f, true),
    GRASS_FLOWER("models/grass/grass_flower_01.glb", Kind.GRASS, 0.22f, 0.45f, 0.60f, true),
    GRASS_TALL("models/grass/grass_tall_01.glb", Kind.GRASS, 0.25f, 0.55f, 1.26f, true),

    PEBBLE_01("models/rocks/rock_pebble_01.glb", Kind.PEBBLE, 0.14f, 0.25f, 0.08f, false),
    PEBBLE_02("models/rocks/rock_pebble_02.glb", Kind.PEBBLE, 0.16f, 0.28f, 0.06f, false),
    PEBBLE_03("models/rocks/rock_pebble_03.glb", Kind.PEBBLE, 0.18f, 0.30f, 0.14f, false),
    PEBBLE_04("models/rocks/rock_pebble_04.glb", Kind.PEBBLE, 0.20f, 0.34f, 0.19f, false),

    BOULDER_01("models/rocks/rock_boulder_01.glb", Kind.BOULDER, 0.95f, 1.30f, 1.09f, false),
    BOULDER_02("models/rocks/rock_boulder_02.glb", Kind.BOULDER, 1.25f, 1.70f, 1.41f, false),
    BOULDER_03("models/rocks/rock_boulder_03.glb", Kind.BOULDER, 1.10f, 1.50f, 1.91f, false);

    public enum Kind {
        TREE,
        STUMP,
        LOG,
        GRASS,
        PEBBLE,
        BOULDER
    }

    public final String assetPath;
    public final Kind kind;
    /** Bán kính chiếm chỗ vật lý dùng để giữ khoảng cách tối thiểu >= 0.5 đơn vị giữa các đối tượng. */
    public final float footprintRadius;
    /** Bán kính bao ngang gần đúng phục vụ frustum culling. */
    public final float cullRadiusXY;
    /** Chiều cao chuẩn của model (mét). */
    public final float modelHeight;
    /** Có animation xương gió lay hay không. */
    public final boolean animated;

    ForestPropSpec(
        String assetPath,
        Kind kind,
        float footprintRadius,
        float cullRadiusXY,
        float modelHeight,
        boolean animated
    ) {
        this.assetPath = assetPath;
        this.kind = kind;
        this.footprintRadius = footprintRadius;
        this.cullRadiusXY = cullRadiusXY;
        this.modelHeight = modelHeight;
        this.animated = animated;
    }

    public static final ForestPropSpec[] TREES = {
        TREE_SMALL, TREE_MEDIUM, TREE_TALL, TREE_GIANT
    };

    public static final ForestPropSpec[] ANCIENT_TREES = {
        PINE_ANCIENT_01, PINE_ANCIENT_02, PINE_ANCIENT_03, PINE_ANCIENT_04_BARE
    };

    public static final ForestPropSpec[] STUMPS = {
        STUMP_CHOPPED, STUMP_AXE_CUT, STUMP_BROKEN, STUMP_NATURAL, STUMP_SPLIT
    };

    public static final ForestPropSpec[] LOGS = {
        LOG_MEDIUM, LOG_LONG, LOG_HOLLOW
    };

    public static final ForestPropSpec[] GRASS_GROUNDS = {
        GRASS_GROUND, GRASS_GROUND_02, GRASS_GROUND_03, GRASS_GROUND_04
    };

    public static final ForestPropSpec[] GRASSES = {
        GRASS_GROUND, GRASS_GROUND_02, GRASS_GROUND_03, GRASS_GROUND_04, GRASS_FLOWER, GRASS_TALL
    };

    public static final ForestPropSpec[] PEBBLES = {
        PEBBLE_01, PEBBLE_02, PEBBLE_03, PEBBLE_04
    };

    public static final ForestPropSpec[] BOULDERS = {
        BOULDER_01, BOULDER_02, BOULDER_03
    };
}
