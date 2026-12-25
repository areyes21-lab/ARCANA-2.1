package com.arcana;

public enum Grimoire {
    FUEGO, AGUA, VIENTO, TIERRA, RAYO, HIELO, OSCURIDAD, LUZ, ESPADAS, CREACION, CURACION, ACERO,
    PLANTAS, VENENO, GRAVEDAD, ESPACIO, TIEMPO, SANGRE, HILO, SUENO, BESTIAS, CRISTAL, ALMAS,
    DEMONIO; // exclusivo del creador: debe quedar al final

    public String displayName() {
        return switch (this) {
            case CREACION -> "Creación";
            case CURACION -> "Curación";
            case SUENO -> "Sueño";
            default -> name().charAt(0) + name().substring(1).toLowerCase(java.util.Locale.ROOT);
        };
    }
}
