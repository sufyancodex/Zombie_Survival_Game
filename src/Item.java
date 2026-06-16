import java.awt.Rectangle;

enum ItemType { HEALTH, AMMO, WEAPON }

public class Item {
    private int x, y; private ItemType type; private int value;
    public Item(int x, int y, ItemType type, int value) { this.x = x; this.y = y; this.type = type; this.value = value; }
    public int getX() { return x; } public int getY() { return y; }
    public int getScreenX() { return x * 32; } public int getScreenY() { return y * 32; }
    public ItemType getType() { return type; } public int getValue() { return value; }
    public Rectangle getBounds() { return new Rectangle(x*32, y*32, 32, 32); }
}