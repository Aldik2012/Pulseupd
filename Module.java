package dev.catalman.pulse;

public class Module {
    public final String name, category;
    public boolean enabled;
    public float anim; // 0..1 for slide animation
    public int width = -1; // cached text width (ArrayList)

    public Module(String name, String category, boolean enabled) {
        this.name = name;
        this.category = category;
        this.enabled = enabled;
        this.anim = enabled ? 1f : 0f;
    }

    public void toggle() { enabled = !enabled; }
}
