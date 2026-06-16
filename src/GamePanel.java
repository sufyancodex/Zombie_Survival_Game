import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.util.Queue;

public class GamePanel extends JPanel implements ActionListener, KeyListener, MouseListener, MouseMotionListener {
    private javax.swing.Timer timer;
    private boolean running = true;
    private boolean gameOver = false;
    private long gameStartTime;

    private static final int TILE_SIZE = 32;
    private static final int GRID_WIDTH = 20;
    private static final int GRID_HEIGHT = 20;
    private static final int SCREEN_WIDTH = GRID_WIDTH * TILE_SIZE;
    private static final int SCREEN_HEIGHT = GRID_HEIGHT * TILE_SIZE;

    private Player player;
    private ArrayList<Zombie> zombies;
    private ArrayList<Bullet> bullets;
    private ArrayList<Item> items;
    private GameMap gameMap;
    private WaveSpawner waveSpawner;
    private Leaderboard leaderboard;
    private HashMap<String, Item> itemMap;

    private int totalKills = 0;
    private Point mousePos;
    private float pulse = 0f;

    private boolean shootKeyHeld = false;
    private boolean shootMouseHeld = false;

    private static boolean playerHitFlash = false;
    private static long playerHitFlashTime = 0;
    private static final long FLASH_DURATION = 200;

    private ArrayList<Impact> impacts = new ArrayList<>();

    private final Font HUD_FONT = new Font("Segoe UI", Font.BOLD, 13);
    private final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 28);

    public GamePanel() {
        setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        setBackground(new Color(20, 20, 25));
        setFocusable(true);
        addKeyListener(this);
        addMouseListener(this);
        addMouseMotionListener(this);
        initializeGame();
    }

    public static void setPlayerHitFlash() {
        playerHitFlash = true;
        playerHitFlashTime = System.currentTimeMillis();
    }

    private void initializeGame() {
        char[][] presetMap = {
                "####################".toCharArray(),
                "#..................#".toCharArray(),
                "#.###......###.....#".toCharArray(),
                "#.#........#.......#".toCharArray(),
                "#.#..####..#.......#".toCharArray(),
                "#..........#.......#".toCharArray(),
                "#......####........#".toCharArray(),
                "#..................#".toCharArray(),
                "#.....####.........#".toCharArray(),
                "#..................#".toCharArray(),
                "#.......####.......#".toCharArray(),
                "#..................#".toCharArray(),
                "#......####........#".toCharArray(),
                "#..................#".toCharArray(),
                "#....#####.........#".toCharArray(),
                "#..................#".toCharArray(),
                "#........####......#".toCharArray(),
                "#..................#".toCharArray(),
                "#..................#".toCharArray(),
                "####################".toCharArray()
        };
        gameMap = new GameMap(presetMap);
        player = new Player(10, 10, gameMap);
        zombies = new ArrayList<>();
        bullets = new ArrayList<>();
        items = new ArrayList<>();
        itemMap = new HashMap<>();
        leaderboard = new Leaderboard();
        waveSpawner = new WaveSpawner();
        mousePos = new Point(SCREEN_WIDTH/2, SCREEN_HEIGHT/2);

        player.getInventory().add(new Weapon("Pistol", 20, Integer.MAX_VALUE, 400, 0, Integer.MAX_VALUE));
        player.getInventory().add(new Weapon("Rifle", 35, Integer.MAX_VALUE, 150, 0, Integer.MAX_VALUE));
        player.setCurrentWeapon(0);

        spawnInitialItems();
        gameStartTime = System.currentTimeMillis();
        impacts.clear();
        playerHitFlash = false;
    }

    private void spawnInitialItems() {
        Random rand = new Random();
        for (int i = 0; i < 12; i++) {
            int x, y;
            do {
                x = rand.nextInt(GRID_WIDTH);
                y = rand.nextInt(GRID_HEIGHT);
            } while (!gameMap.isWalkable(x, y) || (x == 10 && y == 10));
            ItemType type = ItemType.values()[rand.nextInt(3)];
            int value = (type == ItemType.HEALTH) ? 20 : (type == ItemType.AMMO ? 10 : 0);
            Item item = new Item(x, y, type, value);
            items.add(item);
            itemMap.put(x+","+y, item);
        }
    }

    public void startGame() {
        timer = new javax.swing.Timer(16, this);
        timer.start();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        pulse += 0.05f;
        if (running && !gameOver) update();
        repaint();
    }

    private void update() {
        player.update();
        player.recordMovement();

        if (shootKeyHeld || shootMouseHeld) {
            shoot();
        }

        if (waveSpawner.shouldSpawnWave()) {
            List<Point> spawnPoints = waveSpawner.getNextWaveSpawnPoints(gameMap, player);
            for (Point p : spawnPoints) {
                zombies.add(new Zombie(p.x, p.y, gameMap, player));
            }
        }

        for (int i = 0; i < zombies.size(); i++) {
            Zombie z = zombies.get(i);
            z.update();
            if (z.isDead()) {
                zombies.remove(i);
                totalKills++;
                i--;
                if (Math.random() < 0.3) dropRandomItem(z);
            }
        }

        if (zombies.isEmpty() && waveSpawner.isWaveActive()) {
            waveSpawner.waveCleared();
        }

        for (int i = 0; i < bullets.size(); i++) {
            Bullet b = bullets.get(i);
            b.update();
            if (b.isExpired() || !gameMap.isWalkable((int)b.getX() / TILE_SIZE, (int)b.getY() / TILE_SIZE)) {
                bullets.remove(i);
                i--;
                continue;
            }
            boolean hit = false;
            for (Zombie z : zombies) {
                if (b.getBounds().intersects(z.getBounds())) {
                    z.takeDamage(b.getDamage());
                    impacts.add(new Impact((int)b.getX(), (int)b.getY(), 15));
                    hit = true;
                    break;
                }
            }
            if (hit) {
                bullets.remove(i);
                i--;
            }
        }

        for (int i = 0; i < impacts.size(); i++) {
            impacts.get(i).update();
            if (impacts.get(i).isDead()) {
                impacts.remove(i);
                i--;
            }
        }

        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            if (player.getBounds().intersects(item.getBounds())) {
                player.collectItem(item);
                items.remove(i);
                itemMap.remove(item.getX()+","+item.getY());
                i--;
            }
        }

        if (player.getHealth() <= 0) {
            gameOver = true;
            running = false;
            int score = calculateScore();
            String name = JOptionPane.showInputDialog(this,
                    "Game Over! Score: "+score+"\nEnter your name:");
            if (name != null && !name.trim().isEmpty())
                leaderboard.addScore(name.trim(), score);
        }

        if (playerHitFlash && System.currentTimeMillis() - playerHitFlashTime > FLASH_DURATION) {
            playerHitFlash = false;
        }
    }

    private void dropRandomItem(Zombie z) {
        Random rand = new Random();
        ItemType type = ItemType.values()[rand.nextInt(3)];
        Item item = new Item(z.getTileX(), z.getTileY(), type, 10);
        items.add(item);
        itemMap.put(item.getX()+","+item.getY(), item);
    }

    private int calculateScore() {
        long time = (System.currentTimeMillis() - gameStartTime) / 1000;
        return totalKills * 100 + (int)time * 5;
    }

    public void shoot() {
        if (gameOver || !running) return;
        Weapon w = player.getCurrentWeapon();
        if (w.canShoot()) {
            double angle = Math.atan2(mousePos.y - (player.getScreenY() + TILE_SIZE/2),
                    mousePos.x - (player.getScreenX() + TILE_SIZE/2));
            float dx = (float)Math.cos(angle);
            float dy = (float)Math.sin(angle);
            Bullet b = new Bullet(player.getX()*TILE_SIZE + TILE_SIZE/2,
                    player.getY()*TILE_SIZE + TILE_SIZE/2,
                    dx, dy, w.getDamage());
            bullets.add(b);
            w.shoot();
        }
    }

    private void drawTree(Graphics2D g2d, int x, int y) {
        g2d.setColor(new Color(101, 67, 33));
        g2d.fillRect(x + 12, y + 18, 8, 14);
        g2d.setColor(new Color(34, 139, 34));
        g2d.fillOval(x + 4, y + 2, 24, 24);
        g2d.setColor(new Color(50, 180, 50));
        g2d.fillOval(x + 2, y + 6, 12, 12);
        g2d.fillOval(x + 16, y + 4, 12, 12);
    }

    private void drawCrop(Graphics2D g2d, int x, int y, int type) {
        if (type == 0) {
            g2d.setColor(new Color(184, 134, 11));
            for (int i = 0; i < 5; i++) {
                int sx = x + 4 + i * 6;
                g2d.drawLine(sx, y + 24, sx - 4, y + 8);
                g2d.drawLine(sx, y + 24, sx + 4, y + 8);
            }
        } else if (type == 1) {
            g2d.setColor(new Color(255, 105, 180));
            g2d.fillOval(x + 8, y + 12, 6, 6);
            g2d.fillOval(x + 14, y + 12, 6, 6);
            g2d.fillOval(x + 11, y + 8, 6, 6);
            g2d.fillOval(x + 11, y + 16, 6, 6);
            g2d.setColor(Color.YELLOW);
            g2d.fillOval(x + 11, y + 12, 4, 4);
        } else {
            g2d.setColor(new Color(34, 120, 34));
            g2d.fillOval(x + 4, y + 16, 10, 10);
            g2d.fillOval(x + 12, y + 14, 12, 12);
            g2d.fillOval(x + 18, y + 18, 8, 8);
        }
    }

    private void drawZombie(Graphics2D g2d, int x, int y, float healthPercent) {
        g2d.setColor(new Color(0, 200, 0, 60));
        g2d.fillOval(x - 4, y - 4, TILE_SIZE + 8, TILE_SIZE + 8);

        g2d.setColor(new Color(60, 100, 60));
        g2d.fillRoundRect(x + 6, y + 10, 20, 14, 6, 6);

        g2d.setColor(new Color(70, 110, 70));
        g2d.fillOval(x + 8, y + 2, 16, 14);

        g2d.setColor(new Color(120, 40, 40));
        g2d.fillRect(x + 8, y + 14, 6, 4);
        g2d.fillRect(x + 18, y + 16, 6, 4);

        float intensity = 0.5f + 0.5f * (float)Math.sin(pulse * 2);
        g2d.setColor(new Color(255, 0, 0, (int)(100 * intensity)));
        g2d.fillOval(x + 10, y + 4, 6, 6);
        g2d.fillOval(x + 18, y + 4, 6, 6);

        g2d.setColor(Color.WHITE);
        g2d.fillOval(x + 10, y + 4, 5, 5);
        g2d.fillOval(x + 18, y + 4, 5, 5);
        g2d.setColor(Color.BLACK);
        g2d.fillOval(x + 12, y + 6, 2, 2);
        g2d.fillOval(x + 20, y + 6, 2, 2);

        g2d.setColor(new Color(60, 100, 60));
        g2d.setStroke(new BasicStroke(3));
        g2d.drawLine(x + 8, y + 12, x + 2, y + 20);
        g2d.drawLine(x + 24, y + 12, x + 30, y + 20);
        g2d.setStroke(new BasicStroke(1));

        g2d.setColor(new Color(40, 60, 40));
        g2d.fillRect(x + 8, y + 24, 6, 8);
        g2d.fillRect(x + 18, y + 24, 6, 8);

        int barWidth = TILE_SIZE;
        int barHeight = 4;
        int barX = x;
        int barY = y - 8;
        g2d.setColor(Color.RED);
        g2d.fillRect(barX, barY, barWidth, barHeight);
        g2d.setColor(Color.GREEN);
        int fill = (int)(barWidth * healthPercent);
        g2d.fillRect(barX, barY, fill, barHeight);
        g2d.setColor(Color.WHITE);
        g2d.drawRect(barX, barY, barWidth, barHeight);
    }

    private void drawHeart(Graphics2D g2d, int cx, int cy, int size, double percent) {
        int w = size;
        int h = size;
        Path2D heart = new Path2D.Double();
        heart.moveTo(cx, cy + h * 0.35);
        heart.curveTo(cx, cy, cx - w/2, cy, cx - w/2, cy + h * 0.35);
        heart.curveTo(cx - w/2, cy + h * 0.7, cx, cy + h * 0.9, cx, cy + h);
        heart.curveTo(cx, cy + h * 0.9, cx + w/2, cy + h * 0.7, cx + w/2, cy + h * 0.35);
        heart.curveTo(cx + w/2, cy, cx, cy, cx, cy + h * 0.35);
        heart.closePath();

        if (playerHitFlash) {
            g2d.setColor(new Color(255, 255, 255, 150));
            g2d.fill(heart);
        }

        g2d.setColor(new Color(60, 0, 0));
        g2d.fill(heart);

        Shape clip = g2d.getClip();
        g2d.setClip(heart);
        int fillHeight = (int)(h * percent);
        int fillY = cy + h - fillHeight;
        GradientPaint gp = new GradientPaint(cx, fillY, Color.RED, cx, cy + h, new Color(200, 0, 0));
        g2d.setPaint(gp);
        g2d.fillRect(cx - w/2, fillY, w, fillHeight);

        g2d.setClip(clip);
        g2d.setColor(Color.WHITE);
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.draw(heart);
        g2d.setStroke(new BasicStroke(1));
    }

    private void drawPlayer(Graphics2D g2d, int px, int py, double angle) {
        AffineTransform old = g2d.getTransform();
        g2d.translate(px + TILE_SIZE/2, py + TILE_SIZE/2);
        g2d.rotate(angle);

        g2d.setColor(new Color(30, 30, 80));
        g2d.setStroke(new BasicStroke(3));
        g2d.drawLine(-4, 6, -6, 14);
        g2d.drawLine(4, 6, 6, 14);
        g2d.setStroke(new BasicStroke(1));

        g2d.setColor(new Color(70, 130, 180));
        g2d.fillRoundRect(-8, -2, 16, 14, 4, 4);

        g2d.setColor(new Color(255, 200, 150));
        g2d.setStroke(new BasicStroke(3));
        g2d.drawLine(-8, 2, -12, -4);
        g2d.drawLine(8, 2, 14, -6);
        g2d.setStroke(new BasicStroke(1));

        g2d.setColor(Color.DARK_GRAY);
        g2d.fillRect(10, -10, 16, 4);
        g2d.fillRect(22, -12, 4, 8);
        g2d.setColor(Color.BLACK);
        g2d.fillRect(10, -10, 4, 4);

        g2d.setColor(new Color(255, 200, 150));
        g2d.fillOval(-7, -10, 14, 14);

        g2d.setColor(Color.WHITE);
        g2d.fillOval(-2, -6, 4, 4);
        g2d.fillOval(4, -6, 4, 4);
        g2d.setColor(Color.BLACK);
        g2d.fillOval(0, -4, 2, 2);
        g2d.fillOval(6, -4, 2, 2);

        g2d.setColor(new Color(139, 69, 19));
        g2d.fillArc(-7, -12, 14, 6, 0, 180);

        g2d.setTransform(old);
    }

    private class Impact {
        int x, y, radius;
        int life = 8;
        Impact(int x, int y, int r) { this.x = x; this.y = y; this.radius = r; }
        void update() { life--; }
        boolean isDead() { return life <= 0; }
        void draw(Graphics2D g) {
            float alpha = life / 8.0f;
            g.setColor(new Color(255, 255, 200, (int)(alpha * 200)));
            g.fillOval(x - radius, y - radius, radius*2, radius*2);
            g.setColor(new Color(255, 200, 50, (int)(alpha * 150)));
            g.fillOval(x - radius/2, y - radius/2, radius, radius);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        for (int row = 0; row < GRID_HEIGHT; row++) {
            for (int col = 0; col < GRID_WIDTH; col++) {
                int x = col * TILE_SIZE;
                int y = row * TILE_SIZE;
                if (!gameMap.isWalkable(col, row)) {
                    g2d.setColor(new Color(70, 50, 35));
                    g2d.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                    g2d.setColor(new Color(90, 70, 50));
                    g2d.drawLine(x, y, x + TILE_SIZE, y);
                    g2d.drawLine(x, y + TILE_SIZE/2, x + TILE_SIZE, y + TILE_SIZE/2);
                    g2d.drawLine(x + TILE_SIZE/2, y, x + TILE_SIZE/2, y + TILE_SIZE);
                    g2d.setColor(new Color(50, 35, 20));
                    g2d.drawRect(x, y, TILE_SIZE, TILE_SIZE);
                } else {
                    int shade = ((col + row) % 2 == 0) ? 55 : 65;
                    g2d.setColor(new Color(shade, 85 + (row%3)*5, shade));
                    g2d.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                    int hash = (col * 31 + row * 17) % 100;
                    if (hash < 15) {
                        drawCrop(g2d, x, y, (hash / 5) % 3);
                    } else if (hash < 20 && (col > 2 && row > 2 && col < GRID_WIDTH-3 && row < GRID_HEIGHT-3)) {
                        drawTree(g2d, x, y);
                    }
                }
            }
        }

        for (Item it : items) {
            int x = it.getScreenX();
            int y = it.getScreenY();
            int cx = x + TILE_SIZE/2;
            int cy = y + TILE_SIZE/2;
            if (it.getType() == ItemType.HEALTH) {
                g2d.setColor(new Color(255, 50, 50, 100));
                g2d.fillOval(cx - 16, cy - 16, 32, 32);
                g2d.setColor(Color.RED);
                g2d.fillOval(x + 4, y + 4, TILE_SIZE - 8, TILE_SIZE - 8);
                g2d.setColor(Color.WHITE);
                g2d.setFont(new Font("Arial", Font.BOLD, 16));
                g2d.drawString("+", x + 10, y + 22);
            } else if (it.getType() == ItemType.AMMO) {
                g2d.setColor(new Color(255, 255, 0, 80));
                g2d.fillRect(cx - 14, cy - 14, 28, 28);
                g2d.setColor(Color.YELLOW);
                g2d.fillRect(x + 4, y + 4, TILE_SIZE - 8, TILE_SIZE - 8);
            } else {
                g2d.setColor(new Color(0, 255, 255, 80));
                g2d.fillRect(cx - 14, cy - 14, 28, 28);
                g2d.setColor(Color.CYAN);
                g2d.fillRect(x + 4, y + 4, TILE_SIZE - 8, TILE_SIZE - 8);
            }
        }

        for (Zombie z : zombies) {
            int x = z.getScreenX();
            int y = z.getScreenY();
            float hp = z.getHealth() / 100.0f;
            drawZombie(g2d, x, y, hp);
        }

        for (Impact im : impacts) {
            im.draw(g2d);
        }

        for (Bullet b : bullets) {
            int x = (int)b.getX();
            int y = (int)b.getY();
            g2d.setColor(new Color(255, 200, 50, 180));
            g2d.fillOval(x - 4, y - 4, 8, 8);
            g2d.setColor(Color.WHITE);
            g2d.fillOval(x - 2, y - 2, 4, 4);
        }

        int px = player.getScreenX();
        int py = player.getScreenY();
        double angle = Math.atan2(mousePos.y - (py + TILE_SIZE/2),
                mousePos.x - (px + TILE_SIZE/2));
        drawPlayer(g2d, px, py, angle);

        drawHeart(g2d, px + TILE_SIZE/2, py - 10, 20, player.getHealth() / 100.0);

        // ----- HUD moved to bottom-right corner -----
        int hudX = SCREEN_WIDTH - 220;
        int hudY = SCREEN_HEIGHT - 130;
        int hudW = 200;
        int hudH = 110;

        g2d.setColor(new Color(0, 0, 0, 180));
        g2d.fillRoundRect(hudX, hudY, hudW, hudH, 10, 10);
        g2d.setColor(new Color(255, 255, 255, 60));
        g2d.drawRoundRect(hudX, hudY, hudW, hudH, 10, 10);

        g2d.setColor(Color.WHITE);
        g2d.setFont(HUD_FONT);
        g2d.drawString("❤ Health: " + player.getHealth(), hudX + 10, hudY + 20);
        Weapon w = player.getCurrentWeapon();
        g2d.drawString("🔫 " + w.getName() + " (∞)", hudX + 10, hudY + 40);
        g2d.drawString("💀 Kills: " + totalKills, hudX + 10, hudY + 60);
        g2d.drawString("🌊 Wave: " + waveSpawner.getCurrentWave(), hudX + 10, hudY + 80);
        g2d.drawString("📦 Items: " + player.getInventory().size(), hudX + 10, hudY + 100);

        if (gameOver) {
            g2d.setColor(new Color(0, 0, 0, 200));
            g2d.fillRect(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

            g2d.setColor(new Color(255, 50, 50, 150));
            g2d.setFont(TITLE_FONT);
            String title = "GAME OVER";
            FontMetrics fm = g2d.getFontMetrics();
            int tw = fm.stringWidth(title);
            g2d.drawString(title, SCREEN_WIDTH/2 - tw/2 + 2, SCREEN_HEIGHT/2 - 60 + 2);
            g2d.setColor(Color.RED);
            g2d.drawString(title, SCREEN_WIDTH/2 - tw/2, SCREEN_HEIGHT/2 - 60);

            g2d.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            g2d.setColor(Color.WHITE);
            g2d.drawString("Press R to restart", SCREEN_WIDTH/2 - 60, SCREEN_HEIGHT/2 - 20);

            g2d.drawString("Leaderboard", SCREEN_WIDTH/2 - 45, SCREEN_HEIGHT/2 + 20);
            List<ScoreNode> top = leaderboard.getTopScores(5);
            int y = SCREEN_HEIGHT/2 + 45;
            for (ScoreNode node : top) {
                g2d.drawString(node.name + " : " + node.score, SCREEN_WIDTH/2 - 40, y);
                y += 18;
            }
        }

        g2d.setColor(new Color(255, 255, 255, 120));
        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        String instr = "WASD: Move | Mouse/Space: Hold to shoot | 1/2: Switch | U: Undo";
        int iw = g2d.getFontMetrics().stringWidth(instr);
        g2d.drawString(instr, (SCREEN_WIDTH - iw) / 2, SCREEN_HEIGHT - 10);
    }

    private void restartGame() {
        initializeGame();
        running = true;
        gameOver = false;
        totalKills = 0;
        gameStartTime = System.currentTimeMillis();
        playerHitFlash = false;
    }

    @Override public void keyPressed(KeyEvent e) {
        if (gameOver && e.getKeyCode() == KeyEvent.VK_R) { restartGame(); return; }
        if (gameOver) return;
        int key = e.getKeyCode();
        if (key == KeyEvent.VK_W || key == KeyEvent.VK_UP) player.setMovingUp(true);
        if (key == KeyEvent.VK_S || key == KeyEvent.VK_DOWN) player.setMovingDown(true);
        if (key == KeyEvent.VK_A || key == KeyEvent.VK_LEFT) player.setMovingLeft(true);
        if (key == KeyEvent.VK_D || key == KeyEvent.VK_RIGHT) player.setMovingRight(true);
        if (key == KeyEvent.VK_1) player.setCurrentWeapon(0);
        if (key == KeyEvent.VK_2) player.setCurrentWeapon(1);
        if (key == KeyEvent.VK_U) player.undoMove();
        if (key == KeyEvent.VK_SPACE) shootKeyHeld = true;
    }

    @Override public void keyReleased(KeyEvent e) {
        int key = e.getKeyCode();
        if (key == KeyEvent.VK_W || key == KeyEvent.VK_UP) player.setMovingUp(false);
        if (key == KeyEvent.VK_S || key == KeyEvent.VK_DOWN) player.setMovingDown(false);
        if (key == KeyEvent.VK_A || key == KeyEvent.VK_LEFT) player.setMovingLeft(false);
        if (key == KeyEvent.VK_D || key == KeyEvent.VK_RIGHT) player.setMovingRight(false);
        if (key == KeyEvent.VK_SPACE) shootKeyHeld = false;
    }

    @Override public void mouseClicked(MouseEvent e) {
        mousePos = e.getPoint();
        shoot();
    }

    @Override public void mousePressed(MouseEvent e) {
        mousePos = e.getPoint();
        shootMouseHeld = true;
    }

    @Override public void mouseReleased(MouseEvent e) {
        shootMouseHeld = false;
    }

    @Override public void mouseMoved(MouseEvent e) {
        mousePos = e.getPoint();
    }

    @Override public void keyTyped(KeyEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}
    @Override public void mouseDragged(MouseEvent e) {
        mousePos = e.getPoint();
    }
}