package fightingarts.client.fx;

/** Drawings of shapes.png. Written by tools/art/fx_art.py. */
public enum Cell {
    PUFF_0(0, 0, 48, 8),
    PUFF_1(384, 0, 48, 8),
    PUFF_2(0, 48, 48, 8),
    PUFF_3(384, 48, 48, 8),
    DUST_0(0, 96, 48, 8),
    DUST_1(384, 96, 48, 8),
    FLAME_0(0, 144, 48, 8),
    FLAME_1(384, 144, 48, 8),
    SPLASH_0(0, 192, 48, 8),
    SPLASH_1(384, 192, 48, 8),
    BURST_0(0, 240, 64, 8),
    BURST_1(512, 240, 64, 8),
    BURST_BIG(0, 304, 96, 8),
    LEAF(768, 304, 16, 8),
    PETAL(896, 304, 16, 8),
    FEATHER(0, 400, 32, 8),
    SHARD(256, 400, 16, 4),
    ROCK(320, 400, 16, 4),
    THORN(384, 400, 16, 4),
    DROP(448, 400, 16, 4),
    TWINKLE(512, 400, 32, 6),
    SNOW(704, 400, 16, 2),
    GLOW(736, 400, 32, 1),
    CUT(768, 400, 64, 2),
    SPLAT(0, 464, 64, 3),
    CRACK_0(192, 464, 128, 1),
    CRACK_1(320, 464, 128, 1),
    MOON(448, 464, 128, 1),
    SEAL_BLADES(576, 464, 128, 1),
    SEAL_ROOTS(704, 464, 128, 1),
    SEAL_EYE(832, 464, 128, 1),
    SEAL_TIDE(0, 592, 128, 1),
    SEAL_COMPASS(128, 592, 128, 1),
    SEAL_STAVE(256, 592, 128, 1),
    NOTE(384, 592, 32, 4),
    SEAL_DRAW(512, 592, 256, 1);

    static final float WIDTH = 1024, HEIGHT = 1024;
    final int x, y, size;
    public final int frames;

    Cell(int x, int y, int size, int frames) {
        this.x = x;
        this.y = y;
        this.size = size;
        this.frames = frames;
    }
}
