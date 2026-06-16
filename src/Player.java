import java.awt.Point;
import java.awt.Rectangle;
import java.util.LinkedList;
import java.util.Stack;

public class Player {
    private float x, y;
    private int health = 100;
    private boolean up, down, left, right;
    private GameMap map;
    private LinkedList<Weapon> inventory = new LinkedList<>();
    private int weaponIndex = 0;
    private Stack<Point> moveHistory = new Stack<>();
    public Player(int x, int y, GameMap map) { this.x = x; this.y = y; this.map = map; }
    public void update() {
        float speed = 0.12f;
        float nx = x, ny = y;
        if (up) ny -= speed;
        if (down) ny += speed;
        if (left) nx -= speed;
        if (right) nx += speed;
        if (map.isWalkable((int)nx, (int)y)) x = nx;
        if (map.isWalkable((int)x, (int)ny)) y = ny;
    }
    public void recordMovement() { moveHistory.push(new Point((int)x, (int)y)); if (moveHistory.size() > 20) moveHistory.remove(0); }
    public void undoMove() { if (!moveHistory.isEmpty()) { Point last = moveHistory.pop(); if (map.isWalkable(last.x, last.y)) { x = last.x; y = last.y; } } }
    public void collectItem(Item item) {
        if (item.getType() == ItemType.HEALTH) health = Math.min(100, health + item.getValue());
        else if (item.getType() == ItemType.AMMO) getCurrentWeapon().addAmmo(item.getValue());
        else inventory.add(new Weapon("Shotgun", 50, Integer.MAX_VALUE, 800, 0, Integer.MAX_VALUE));
    }
    public void takeDamage(int dmg) { health -= dmg; }
    public int getHealth() { return health; }
    public float getX() { return x; }
    public float getY() { return y; }
    public int getScreenX() { return (int)x * 32; }
    public int getScreenY() { return (int)y * 32; }
    public Rectangle getBounds() { return new Rectangle((int)x*32, (int)y*32, 32, 32); }
    public void setMovingUp(boolean b) { up = b; }
    public void setMovingDown(boolean b) { down = b; }
    public void setMovingLeft(boolean b) { left = b; }
    public void setMovingRight(boolean b) { right = b; }
    public LinkedList<Weapon> getInventory() { return inventory; }
    public Weapon getCurrentWeapon() { return inventory.get(weaponIndex); }
    public void setCurrentWeapon(int idx) { if (idx >= 0 && idx < inventory.size()) weaponIndex = idx; }
    public int getMovementHistorySize() { return moveHistory.size(); }
}