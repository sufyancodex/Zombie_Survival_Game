import java.awt.Point;
import java.util.*;

public class PathFinder {
    private static class Node implements Comparable<Node> {
        Point point;
        Node parent;
        double g, h, f;
        Node(Point p, Node parent, double g, double h) {
            this.point = p;
            this.parent = parent;
            this.g = g;
            this.h = h;
            this.f = g + h;
        }
        @Override public int compareTo(Node o) { return Double.compare(this.f, o.f); }
        @Override public boolean equals(Object obj) { return point.equals(((Node)obj).point); }
    }
    private static double heuristic(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
    }
    public static List<Point> findPath(GameMap map, Point start, Point goal) {
        PriorityQueue<Node> openSet = new PriorityQueue<>();
        HashMap<Point, Node> allNodes = new HashMap<>();
        Node startNode = new Node(start, null, 0, heuristic(start, goal));
        openSet.add(startNode);
        allNodes.put(start, startNode);
        HashSet<Point> closedSet = new HashSet<>();
        while (!openSet.isEmpty()) {
            Node current = openSet.poll();
            if (current.point.equals(goal)) {
                List<Point> path = new ArrayList<>();
                while (current != null) { path.add(0, current.point); current = current.parent; }
                return path;
            }
            closedSet.add(current.point);
            for (Point neighbor : map.getNeighbors(current.point.x, current.point.y)) {
                if (closedSet.contains(neighbor)) continue;
                double tentativeG = current.g + 1;
                Node neighborNode = allNodes.get(neighbor);
                if (neighborNode == null) {
                    neighborNode = new Node(neighbor, current, tentativeG, heuristic(neighbor, goal));
                    allNodes.put(neighbor, neighborNode);
                    openSet.add(neighborNode);
                } else if (tentativeG < neighborNode.g) {
                    neighborNode.g = tentativeG;
                    neighborNode.f = neighborNode.g + neighborNode.h;
                    neighborNode.parent = current;
                    openSet.remove(neighborNode);
                    openSet.add(neighborNode);
                }
            }
        }
        return null;
    }
}