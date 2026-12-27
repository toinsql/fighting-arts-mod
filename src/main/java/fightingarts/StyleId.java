package fightingarts;

public enum StyleId {
    SANTORYU("santoryu"),
    ENXADA("enxada"),
    MATERIA("materia"),
    KUNGFU("kungfu"),
    HIGHWOOD("highwood"),
    ESGRIMA("esgrima"),
    LANCA("lanca"),
    SABRE("sabre");

    private final String id;

    StyleId(String id) { this.id = id; }

    public String id() { return id; }

    static StyleId saved(String id) {
        for (StyleId style : values()) if (style.id.equals(id)) return style;
        return SANTORYU;
    }
}
