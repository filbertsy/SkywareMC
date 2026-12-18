package dev.skyware.modules;

/** A single configurable value attached to a module. */
public final class Setting {

    public enum Type { BOOL, FLOAT, INT }

    public final String key;       // unique within module
    public final String label;
    public final Type type;

    private boolean boolVal;
    private float floatVal;
    private int intVal;

    private float min, max, step;

    private Setting(String key, String label, Type type) {
        this.key = key;
        this.label = label;
        this.type = type;
    }

    public static Setting bool(String key, String label, boolean def) {
        Setting s = new Setting(key, label, Type.BOOL);
        s.boolVal = def;
        return s;
    }

    public static Setting floatSlider(String key, String label, float def, float min, float max, float step) {
        Setting s = new Setting(key, label, Type.FLOAT);
        s.floatVal = def;
        s.min = min; s.max = max; s.step = step;
        return s;
    }

    public static Setting intSlider(String key, String label, int def, int min, int max) {
        Setting s = new Setting(key, label, Type.INT);
        s.intVal = def;
        s.min = min; s.max = max; s.step = 1;
        return s;
    }

    public boolean getBool() { return boolVal; }
    public float getFloat() { return floatVal; }
    public int getInt() { return intVal; }

    public void setBool(boolean v) { boolVal = v; }

    public void setFloat(float v) {
        if (v < min) v = min;
        if (v > max) v = max;
        floatVal = v;
    }

    public void setInt(int v) {
        if (v < min) v = (int) min;
        if (v > max) v = (int) max;
        intVal = v;
    }

    public void adjust(float delta) {
        switch (type) {
            case BOOL -> boolVal = !boolVal;
            case FLOAT -> setFloat(floatVal + delta * step);
            case INT -> setInt(intVal + (int) Math.signum(delta));
        }
    }

    public void adjustDown() {
        switch (type) {
            case BOOL -> boolVal = !boolVal;
            case FLOAT -> setFloat(floatVal - step);
            case INT -> setInt(intVal - 1);
        }
    }

    public String displayValue() {
        return switch (type) {
            case BOOL -> boolVal ? "ON" : "OFF";
            case FLOAT -> String.format("%.1f", floatVal);
            case INT -> Integer.toString(intVal);
        };
    }
}
