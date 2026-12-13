package io.github.player;

import com.badlogic.gdx.math.Vector3;

public class createPlayer {
    public data data;
    public createPlayer () {
        data = new data();
        data.pos = new Vector3(0, 0, 100);
        data.vel = new Vector3(0, 0, 0);
    }
}
