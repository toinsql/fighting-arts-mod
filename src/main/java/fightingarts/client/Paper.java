package fightingarts.client;

/** Pecas de papelao de paper.png. Escrito por tools/art/flowery_paper.py. */
enum Paper {
    HAMMER(98, 0, 62, 104),
    BLADE(56, 0, 40, 128),
    WALL(0, 132, 100, 66),
    HOLED(102, 132, 100, 66),
    CLOUD(388, 200, 102, 56),
    SIGN_0(406, 132, 95, 62),
    SIGN_1(0, 200, 95, 62),
    SIGN_2(97, 200, 95, 62),
    SIGN_3(194, 200, 95, 62),
    SIGN_4(291, 200, 95, 62),
    SUN(364, 0, 80, 80),
    CURTAIN(0, 0, 54, 130),
    FAR(162, 0, 200, 84),
    NEAR(204, 132, 200, 64),
    TAG(204, 264, 96, 28),
    FLOWER_0(0, 264, 32, 32),
    FLOWER_1(34, 264, 32, 32),
    FLOWER_2(68, 264, 32, 32),
    FLOWER_3(102, 264, 32, 32),
    FLOWER_4(136, 264, 32, 32),
    FLOWER_5(170, 264, 32, 32),
    SCRAP_0(302, 264, 16, 16),
    SCRAP_1(320, 264, 16, 16),
    SCRAP_2(338, 264, 16, 16),
    SCRAP_3(356, 264, 16, 16),
    WHITE(374, 264, 8, 8);

    static final float WIDTH = 1024, HEIGHT = 512;
    final int x, y, w, h;

    Paper(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    /** Largura para cada bloco de altura. */
    float ratio() { return (float) w / h; }

    static Paper sign(int cracks) { return values()[SIGN_0.ordinal() + Math.clamp(cracks, 0, 4)]; }

    static Paper flower(int petals) { return values()[FLOWER_0.ordinal() + Math.clamp(petals, 0, 5)]; }

    static Paper scrap(int n) { return values()[SCRAP_0.ordinal() + Math.floorMod(n, 4)]; }
}
