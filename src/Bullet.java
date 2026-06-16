import java.awt.Rectangle;

public class Bullet {
    private float x, y, dx, dy;
    private int damage;
    private int life = 60;
    public Bullet(float x, float y, float dx, float dy, int damage) { this.x = x; this.y = y; this.dx = dx; this.dy = dy; this.damage = damage; }
    public void update() { x += dx * 6; y += dy * 6; life--; }
    public boolean isExpired() { return life <= 0; }
    public float getX() { return x; }
    public float getY() { return y; }
    public int getDamage() { return damage; }
    public Rectangle getBounds() { return new Rectangle((int)x-3, (int)y-3, 6, 6); }
}