package flyfire.data.player;

import com.badlogic.gdx.math.Vector3;

/**
 * Trang thai vi tri, van toc va tiep dat cua camera/nguoi choi trong the gioi 3D Z-up.
 */
public class PlayerState {
    public final Vector3 pos = new Vector3(0f, 0f, 100f);
    public final Vector3 vel = new Vector3(0f, 0f, 0f);
    public boolean onGround = false;
    public boolean inWater = false;
}