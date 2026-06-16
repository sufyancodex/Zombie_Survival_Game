import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class GameMap {
    private boolean[][] walkable;
    private int width, height;

    public GameMap(char[][] mapData) {
        this.height = mapData.length;
        this.width = mapData[0].length;
        walkable = new boolean[width][height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                walkable[x][y] = (mapData[y][x] != '#');
            }
        }
        // Remove border walls – make all edges walkable
        for (int x = 0; x < width; x++) {
            walkable[x][0] = true;
            walkable[x][height-1] = true;
        }
        for (int y = 0; y < height; y++) {
            walkable[0][y] = true;
            walkable[width-1][y] = true;
        }
    }

    public boolean isWalkable(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) return false;
        return walkable[x][y];
    }

    public List<Point> getNeighbors(int x, int y) {
        List<Point> neighbors = new ArrayList<>();
        int[][] dirs = {{1,0},{-1,0},{0,1},{0,-1}};
        for (int[] d : dirs) {
            int nx = x + d[0];
            int ny = y + d[1];
            if (isWalkable(nx, ny))
                neighbors.add(new Point(nx, ny));
        }
        return neighbors;
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }
}