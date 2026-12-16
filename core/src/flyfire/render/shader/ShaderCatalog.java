package flyfire.render.shader;

/**
 * Danh mục tập trung toàn bộ đường dẫn GLSL shader trong {@code assets/shaders/},
 * tránh hardcode rải rác trong các lớp world/renderer.
 */
public final class ShaderCatalog {

    public static final String TERRAIN_AMONG_TREES_VERT = "shaders/among_trees.vert";
    public static final String TERRAIN_AMONG_TREES_FRAG = "shaders/among_trees.frag";

    public static final String PINE_TREE_VERT = "shaders/pine_tree.vert";
    public static final String PINE_TREE_FRAG = "shaders/pine_tree.frag";

    public static final String SKY_DOME_VERT = "shaders/sky_dome.vert";
    public static final String SKY_DOME_FRAG = "shaders/sky_dome.frag";

    public static final String SHOOTING_STAR_VERT = "shaders/shooting_star.vert";
    public static final String SHOOTING_STAR_FRAG = "shaders/shooting_star.frag";

    public static final String GOD_RAYS_VERT = "shaders/god_rays.vert";
    public static final String GOD_RAYS_FRAG = "shaders/god_rays.frag";
    public static final String GODRAY_SUN_FRAG = "shaders/godray_sun.frag";
    public static final String GODRAY_OCCLUDER_VERT = "shaders/godray_occluder.vert";
    public static final String GODRAY_OCCLUDER_FRAG = "shaders/godray_occluder.frag";

    public static final String SHADOW_DEPTH_VERT = "shaders/shadow_depth.vert";
    public static final String SHADOW_DEPTH_FRAG = "shaders/shadow_depth.frag";

    private ShaderCatalog() {
    }
}
