import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;
import java.util.Random;

public class Zombie {
    private float x, y;
    private int health = 100;
    private GameMap map;
    private Player player;
    private List<Point> currentPath;
    private int pathIndex = 0;
    private long lastPathTime = 0;
    private static final int PATH_DELAY = 300;      // Re‑path every 300ms
    private static final int DETECTION_RANGE = 20;   // Much larger range

    // Attack properties – fast and hard
    private long lastAttackTime = 0;
    private static final long ATTACK_COOLDOWN = 400; // 0.4 seconds
    private static final int ATTACK_DAMAGE = 15;

    public Zombie(int x, int y, GameMap map, Player player) {
        this.x = x;
        this.y = y;
        this.map = map;
        this.player = player;
    }

    public void update() {
        if (health <= 0) return;

        float dist = (float) Math.hypot(x - player.getX(), y - player.getY());

        // Always chase if within detection range
        if (dist < DETECTION_RANGE) {
            // Re‑path periodically
            if (System.currentTimeMillis() - lastPathTime > PATH_DELAY) {
                currentPath = PathFinder.findPath(map,
                        new Point((int) x, (int) y),
                        new Point((int) player.getX(), (int) player.getY()));
                pathIndex = 0;
                lastPathTime = System.currentTimeMillis();
            }
            followPath();
        } else {
            wander();
        }

        // Attack if adjacent (Chebyshev distance ≤ 1)
        int dx = Math.abs((int) x - (int) player.getX());
        int dy = Math.abs((int) y - (int) player.getY());
        if (dx <= 1 && dy <= 1 && System.currentTimeMillis() - lastAttackTime >= ATTACK_COOLDOWN) {
            player.takeDamage(ATTACK_DAMAGE);
            lastAttackTime = System.currentTimeMillis();
            // Trigger hit flash (static method in GamePanel)
            GamePanel.setPlayerHitFlash();
        }
    }

    private void followPath() {
        if (currentPath != null && pathIndex < currentPath.size()) {
            Point target = currentPath.get(pathIndex);
            float dx = target.x - x;
            float dy = target.y - y;
            float speed = 0.08f; // faster
            if (Math.abs(dx) < 0.1f && Math.abs(dy) < 0.1f) {
                pathIndex++;
            } else {
                if (dx != 0) x += Math.signum(dx) * speed;
                if (dy != 0) y += Math.signum(dy) * speed;
            }
        } else {
            // No path found – move directly towards player (fallback)
            moveDirectlyTowardsPlayer();
        }
    }

    private void moveDirectlyTowardsPlayer() {
        float dx = player.getX() - x;
        float dy = player.getY() - y;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.1f) return;
        float speed = 0.06f;
        float nx = x + (dx / length) * speed;
        float ny = y + (dy / length) * speed;
        if (map.isWalkable((int) nx, (int) ny)) {
            x = nx;
            y = ny;
        } else {
            // Try only x or only y
            if (map.isWalkable((int) nx, (int) y)) x = nx;
            else if (map.isWalkable((int) x, (int) ny)) y = ny;
        }
    }

    private void wander() {
        Random rand = new Random();
        float nx = x + (rand.nextFloat() - 0.5f) * 0.1f;
        float ny = y + (rand.nextFloat() - 0.5f) * 0.1f;
        if (map.isWalkable((int) nx, (int) ny)) {
            x = nx;
            y = ny;
        }
    }

    public void takeDamage(int dmg) {
        health -= dmg;
    }

    public boolean isDead() {
        return health <= 0;
    }

    public int getHealth() {
        return health;
    }

    public int getTileX() {
        return (int) x;
    }

    public int getTileY() {
        return (int) y;
    }

    public int getScreenX() {
        return Math.round(x * 32);
    }

    public int getScreenY() {
        return Math.round(y * 32);
    }

    public Rectangle getBounds() {
        return new Rectangle((int) x * 32, (int) y * 32, 32, 32);
    }
}