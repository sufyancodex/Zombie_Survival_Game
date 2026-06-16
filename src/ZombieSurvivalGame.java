import javax.swing.*;

public class ZombieSurvivalGame extends JFrame {
    private GamePanel gamePanel;

    public ZombieSurvivalGame() {
        setTitle("Zombie Survival Game");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        gamePanel = new GamePanel();
        add(gamePanel);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
        gamePanel.startGame();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ZombieSurvivalGame::new);
    }
}