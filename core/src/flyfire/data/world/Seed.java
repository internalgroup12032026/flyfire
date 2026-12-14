package flyfire.data.world;

public class Seed {
    public static final long DEFAULT_SEED = 3773L;
    public final long id;

    public Seed() {
        this(DEFAULT_SEED);
    }

    public Seed(long id) {
        this.id = id;
    }
}
