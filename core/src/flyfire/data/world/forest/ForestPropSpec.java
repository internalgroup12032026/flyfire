package flyfire.data.world.forest;

/**
 * Mô tả danh sách tài nguyên model cây thông, gốc cây và thân cây gãy trong {@code assets/model/}.
 */
public enum ForestPropSpec {
    TREE_SMALL("model/pine_tree_01_small.glb", Kind.TREE, 0.70f, 1.3f, 8.4f, true),
    TREE_MEDIUM("model/pine_tree_02_medium.glb", Kind.TREE, 0.85f, 1.7f, 12.2f, true),
    TREE_TALL("model/pine_tree_03_tall.glb", Kind.TREE, 0.98f, 2.0f, 16.0f, true),
    TREE_GIANT("model/pine_tree_04_giant.glb", Kind.TREE, 1.10f, 2.1f, 19.6f, true),

    STUMP_CHOPPED("model/pine_stump_01_chopped.glb", Kind.STUMP, 0.55f, 0.8f, 0.9f, false),
    STUMP_AXE_CUT("model/pine_stump_02_axe_cut.glb", Kind.STUMP, 0.60f, 0.9f, 1.2f, false),
    STUMP_BROKEN("model/pine_stump_03_broken.glb", Kind.STUMP, 0.55f, 0.8f, 2.3f, false),

    LOG_MEDIUM("model/pine_log_01_broken.glb", Kind.LOG, 1.45f, 3.2f, 0.9f, false),
    LOG_LONG("model/pine_log_02_broken.glb", Kind.LOG, 1.85f, 4.6f, 1.1f, false);

    public enum Kind {
        TREE,
        STUMP,
        LOG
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

    public static final ForestPropSpec[] STUMPS = {
        STUMP_CHOPPED, STUMP_AXE_CUT, STUMP_BROKEN
    };

    public static final ForestPropSpec[] LOGS = {
        LOG_MEDIUM, LOG_LONG
    };
}
