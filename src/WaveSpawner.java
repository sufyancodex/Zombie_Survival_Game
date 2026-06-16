import java.awt.Point;
import java.util.*;

public class WaveSpawner {
    private Queue<Wave> waveQueue = new LinkedList<>();
    private int currentWave = 0;
    private boolean waveActive = false;
    private int zombiesPerWave = 10; // total zombies per wave (spread across edges)

    public WaveSpawner() {
        waveQueue.add(new Wave(10));
        waveQueue.add(new Wave(12));
        waveQueue.add(new Wave(15));
        waveQueue.add(new Wave(18));
        waveQueue.add(new Wave(20));
        waveQueue.add(new Wave(25));
    }

    public boolean shouldSpawnWave() {
        return !waveActive && !waveQueue.isEmpty();
    }

    public List<Point> getNextWaveSpawnPoints(GameMap map, Player player) {
        List<Point> points = new ArrayList<>();
        if (!shouldSpawnWave()) return points;

        Wave w = waveQueue.poll();
        currentWave++;
        waveActive = true;
        zombiesPerWave = w.count;

        int total = zombiesPerWave;
        int perEdge = total / 4;
        int remainder = total % 4;

        Random rand = new Random();

        // Generate spawn points along each edge
        for (int edge = 0; edge < 4; edge++) {
            int count = perEdge + (edge < remainder ? 1 : 0);
            for (int i = 0; i < count; i++) {
                Point spawn = getRandomEdgePoint(map, edge, rand);
                if (spawn != null) {
                    points.add(spawn);
                }
            }
        }

        return points;
    }

    private Point getRandomEdgePoint(GameMap map, int edge, Random rand) {
        int x, y;
        int attempts = 0;
        do {
            if (edge == 0) { // top edge
                x = rand.nextInt(map.getWidth());
                y = 0;
            } else if (edge == 1) { // bottom edge
                x = rand.nextInt(map.getWidth());
                y = map.getHeight() - 1;
            } else if (edge == 2) { // left edge
                x = 0;
                y = rand.nextInt(map.getHeight());
            } else { // right edge
                x = map.getWidth() - 1;
                y = rand.nextInt(map.getHeight());
            }
            attempts++;
        } while (!map.isWalkable(x, y) && attempts < 50);

        if (map.isWalkable(x, y)) {
            return new Point(x, y);
        } else {
            // Fallback – find nearest walkable tile from this edge position
            return findNearestWalkable(map, x, y);
        }
    }

    private Point findNearestWalkable(GameMap map, int startX, int startY) {
        if (map.isWalkable(startX, startY)) {
            return new Point(startX, startY);
        }

        Queue<Point> queue = new LinkedList<>();
        boolean[][] visited = new boolean[map.getWidth()][map.getHeight()];
        queue.add(new Point(startX, startY));
        visited[startX][startY] = true;

        while (!queue.isEmpty()) {
            Point cur = queue.poll();
            for (Point nb : map.getNeighbors(cur.x, cur.y)) {
                if (!visited[nb.x][nb.y]) {
                    visited[nb.x][nb.y] = true;
                    if (map.isWalkable(nb.x, nb.y)) {
                        return nb;
                    }
                    queue.add(nb);
                }
            }
        }
        return new Point(startX, startY); // fallback
    }

    public void waveCleared() {
        waveActive = false;
    }

    public int getCurrentWave() {
        return currentWave;
    }

    public boolean isWaveActive() {
        return waveActive;
    }

    private static class Wave {
        int count;
        Wave(int c) {
            count = c;
        }
    }
}