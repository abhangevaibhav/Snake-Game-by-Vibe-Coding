import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;

public class SnakeGame extends JPanel implements ActionListener {
    private static final int TILE_SIZE = 25;
    private static final int GRID_SIZE = 20;
    private static final int BOARD_SIZE = TILE_SIZE * GRID_SIZE;
    private static final int INITIAL_SPEED_MS = 130;
    private static final int INITIAL_SNAKE_LENGTH = 3;
    private static final int SCORE_PER_APPLE = 10;
    private static final int MAX_APPLES = 6;
    private static final Color BACKGROUND_TOP = new Color(15, 30, 72);
    private static final Color BACKGROUND_BOTTOM = new Color(10, 48, 96);
    private static final Color GRID_COLOR = new Color(255, 255, 255, 15);
    private static final Color BORDER_LIGHT = new Color(255, 255, 255, 70);
    private static final Color OVERLAY_COLOR = new Color(5, 12, 30, 220);

    private final List<Point> foods = new ArrayList<>();
    private int speedDelay = INITIAL_SPEED_MS;
    private int appleCount = 1;

    private enum Direction {
        UP, DOWN, LEFT, RIGHT;

        public boolean isOpposite(Direction other) {
            return (this == UP && other == DOWN)
                    || (this == DOWN && other == UP)
                    || (this == LEFT && other == RIGHT)
                    || (this == RIGHT && other == LEFT);
        }
    }

    private final LinkedList<Point> snake = new LinkedList<>();
    private final Random random = new Random();
    private Point food;
    private Direction direction;
    private boolean isGameOver;
    private int score;
    private Timer gameTimer;

    public SnakeGame() {
        setPreferredSize(new Dimension(BOARD_SIZE, BOARD_SIZE));
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        setupInput();
        initializeGame();
        createTimer();
        requestFocusInWindow();
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                requestFocusInWindow();
            }
        });
    }

    private void setupInput() {
        InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "moveUp");
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "moveDown");
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "moveLeft");
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "moveRight");
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_R, 0), "restart");
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "restart");

        actionMap.put("moveUp", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!isGameOver)
                    changeDirection(Direction.UP);
            }
        });
        actionMap.put("moveDown", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!isGameOver)
                    changeDirection(Direction.DOWN);
            }
        });
        actionMap.put("moveLeft", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!isGameOver)
                    changeDirection(Direction.LEFT);
            }
        });
        actionMap.put("moveRight", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!isGameOver)
                    changeDirection(Direction.RIGHT);
            }
        });
        actionMap.put("restart", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isGameOver) {
                    initializeGame();
                }
            }
        });
    }

    private void createTimer() {
        gameTimer = new Timer(speedDelay, this);
        gameTimer.start();
    }

    private void initializeGame() {
        snake.clear();
        foods.clear();
        int startX = GRID_SIZE / 2;
        int startY = GRID_SIZE / 2;

        for (int i = 0; i < INITIAL_SNAKE_LENGTH; i++) {
            snake.add(new Point(startX - i, startY));
        }

        direction = Direction.RIGHT;
        isGameOver = false;
        score = 0;
        spawnFoods();

        if (gameTimer != null) {
            gameTimer.setDelay(speedDelay);
            if (!gameTimer.isRunning()) {
                gameTimer.start();
            }
        }

        repaint();
    }

    private void changeDirection(Direction newDirection) {
        if (!newDirection.isOpposite(direction)) {
            direction = newDirection;
        }
    }

    private void spawnFoods() {
        while (foods.size() < appleCount) {
            Point candidate;
            do {
                candidate = new Point(random.nextInt(GRID_SIZE), random.nextInt(GRID_SIZE));
            } while (snake.contains(candidate) || foods.contains(candidate));
            foods.add(candidate);
        }
    }

    private void updateAppleCount(int count) {
        appleCount = Math.max(1, Math.min(MAX_APPLES, count));
        while (foods.size() > appleCount) {
            foods.remove(foods.size() - 1);
        }
        spawnFoods();
    }

    private void updateSpeed(int delay) {
        speedDelay = Math.max(20, delay);
        if (gameTimer != null) {
            gameTimer.setDelay(speedDelay);
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (!isGameOver) {
            updateGame();
        }
        repaint();
    }

    private void updateGame() {
        moveSnake();
        checkCollision();
    }

    private void moveSnake() {
        Point head = snake.getFirst();
        Point nextHead = switch (direction) {
            case UP -> new Point(head.x, head.y - 1);
            case DOWN -> new Point(head.x, head.y + 1);
            case LEFT -> new Point(head.x - 1, head.y);
            case RIGHT -> new Point(head.x + 1, head.y);
        };

        snake.addFirst(nextHead);
        boolean ate = false;

        for (int i = 0; i < foods.size(); i++) {
            if (nextHead.equals(foods.get(i))) {
                foods.remove(i);
                score += SCORE_PER_APPLE;
                ate = true;
                break;
            }
        }

        if (ate) {
            spawnFoods();
        } else {
            snake.removeLast();
        }
    }

    private void checkCollision() {
        Point head = snake.getFirst();

        if (head.x < 0 || head.x >= GRID_SIZE || head.y < 0 || head.y >= GRID_SIZE) {
            stopGame();
            return;
        }

        for (int i = 1; i < snake.size(); i++) {
            if (head.equals(snake.get(i))) {
                stopGame();
                return;
            }
        }
    }

    private void stopGame() {
        isGameOver = true;
        if (gameTimer != null && gameTimer.isRunning()) {
            gameTimer.stop();
        }
    }

    public JPanel createControlPanel() {
        JPanel controlPanel = new JPanel();
        controlPanel.setPreferredSize(new Dimension(280, BOARD_SIZE));
        controlPanel.setBackground(new Color(16, 28, 56));
        controlPanel.setLayout(new BoxLayout(controlPanel, BoxLayout.Y_AXIS));
        controlPanel.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JLabel title = new JLabel("Snake Control Panel");
        title.setForeground(new Color(240, 240, 250));
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        controlPanel.add(title);

        controlPanel.add(Box.createRigidArea(new Dimension(0, 12)));
        controlPanel.add(createDivider());
        controlPanel.add(Box.createRigidArea(new Dimension(0, 16)));

        controlPanel.add(createLabelValueRow("Speed", speedDelay + " ms"));
        controlPanel.add(Box.createRigidArea(new Dimension(0, 8)));
        controlPanel.add(createSliderRow("Speed", 50, 250, speedDelay, value -> updateSpeed(value)));
        controlPanel.add(Box.createRigidArea(new Dimension(0, 16)));

        controlPanel.add(createLabelValueRow("Apples", String.valueOf(appleCount)));
        controlPanel.add(Box.createRigidArea(new Dimension(0, 8)));
        controlPanel.add(createSpinnerRow("Apples", 1, MAX_APPLES, appleCount, value -> updateAppleCount(value)));
        controlPanel.add(Box.createRigidArea(new Dimension(0, 20)));

        JButton restartButton = new JButton("Restart Game");
        restartButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        restartButton.setBackground(new Color(80, 170, 100));
        restartButton.setForeground(Color.WHITE);
        restartButton.setFocusPainted(false);
        restartButton.addActionListener(e -> initializeGame());
        controlPanel.add(restartButton);

        controlPanel.add(Box.createRigidArea(new Dimension(0, 18)));
        JLabel hintLabel = new JLabel("Tip: Click or press arrow keys to play.");
        hintLabel.setForeground(new Color(200, 200, 220));
        hintLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        hintLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        controlPanel.add(hintLabel);

        controlPanel.add(Box.createVerticalGlue());
        controlPanel.add(createDivider());
        controlPanel.add(Box.createRigidArea(new Dimension(0, 12)));
        controlPanel.add(createLabelValueRow("Status", isGameOver ? "Game Over" : "Ready"));

        return controlPanel;
    }

    private JComponent createDivider() {
        JSeparator separator = new JSeparator(SwingConstants.HORIZONTAL);
        separator.setForeground(new Color(80, 110, 160));
        separator.setPreferredSize(new Dimension(240, 1));
        separator.setMaximumSize(new Dimension(Short.MAX_VALUE, 1));
        return separator;
    }

    private JPanel createLabelValueRow(String label, String value) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        JLabel left = new JLabel(label);
        left.setForeground(new Color(220, 220, 235));
        left.setFont(new Font("Segoe UI", Font.BOLD, 14));
        JLabel right = new JLabel(value);
        right.setForeground(new Color(200, 230, 255));
        right.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        row.add(left, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        return row;
    }

    private JPanel createSliderRow(String label, int min, int max, int initial,
            java.util.function.IntConsumer callback) {
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JSlider slider = new JSlider(min, max, initial);
        slider.setPaintTicks(false);
        slider.setPaintLabels(false);
        slider.setMajorTickSpacing(50);
        slider.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        slider.addChangeListener(e -> callback.accept(slider.getValue()));
        slider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        row.add(slider);
        return row;
    }

    private JPanel createSpinnerRow(String label, int min, int max, int initial,
            java.util.function.IntConsumer callback) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JSpinner spinner = new JSpinner(new SpinnerNumberModel(initial, min, max, 1));
        spinner.addChangeListener(e -> callback.accept((int) spinner.getValue()));
        row.add(spinner, BorderLayout.WEST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        return row;
    }

    public JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        menuBar.setBackground(new Color(18, 32, 60));

        JMenu gameMenu = new JMenu("Game");
        JMenuItem restartItem = new JMenuItem("Restart");
        restartItem.addActionListener(e -> initializeGame());
        JMenuItem exitItem = new JMenuItem("Exit");
        exitItem.addActionListener(e -> System.exit(0));
        gameMenu.add(restartItem);
        gameMenu.addSeparator();
        gameMenu.add(exitItem);

        JMenu helpMenu = new JMenu("Help");
        JMenuItem aboutItem = new JMenuItem("About");
        aboutItem.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Modern Snake App\nUse arrow keys to move, R to restart.",
                "About", JOptionPane.INFORMATION_MESSAGE));
        helpMenu.add(aboutItem);

        menuBar.add(gameMenu);
        menuBar.add(helpMenu);
        return menuBar;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawBackground(g2);
        drawScore(g2);
        drawFood(g2);
        drawSnake(g2);

        if (isGameOver) {
            drawGameOverScreen(g2);
        }
    }

    private void drawBackground(Graphics2D g2) {
        GradientPaint gradient = new GradientPaint(0, 0, BACKGROUND_TOP, BOARD_SIZE, BOARD_SIZE, BACKGROUND_BOTTOM);
        g2.setPaint(gradient);
        g2.fillRect(0, 0, BOARD_SIZE, BOARD_SIZE);

        g2.setColor(new Color(255, 255, 255, 18));
        g2.setStroke(new BasicStroke(1f));
        for (int x = -BOARD_SIZE; x < BOARD_SIZE * 2; x += 16) {
            g2.drawLine(x, 0, x + BOARD_SIZE, BOARD_SIZE);
        }

        g2.setColor(BORDER_LIGHT);
        g2.setStroke(new BasicStroke(4f));
        g2.drawRoundRect(4, 4, BOARD_SIZE - 8, BOARD_SIZE - 8, 22, 22);
        g2.setColor(new Color(10, 20, 40, 120));
        g2.drawRoundRect(8, 8, BOARD_SIZE - 16, BOARD_SIZE - 16, 18, 18);

        g2.setColor(GRID_COLOR);
        for (int i = 0; i <= GRID_SIZE; i++) {
            int pos = i * TILE_SIZE;
            g2.drawLine(pos, 0, pos, BOARD_SIZE);
            g2.drawLine(0, pos, BOARD_SIZE, pos);
        }
    }

    private void drawScore(Graphics2D g2) {
        g2.setColor(new Color(235, 235, 245));
        g2.setFont(new Font("Monospaced", Font.BOLD, 18));
        g2.drawString("SCORE: " + score, 10, 25);
    }

    private void drawFood(Graphics2D g2) {
        for (Point apple : foods) {
            int fx = apple.x * TILE_SIZE;
            int fy = apple.y * TILE_SIZE;

            g2.setColor(new Color(190, 30, 25));
            g2.fillOval(fx + 4, fy + 6, TILE_SIZE - 8, TILE_SIZE - 10);
            g2.setColor(new Color(230, 80, 70));
            g2.fillOval(fx + 6, fy + 8, TILE_SIZE - 12, TILE_SIZE - 14);
            g2.setColor(new Color(255, 220, 220, 180));
            g2.fillOval(fx + 8, fy + 10, 6, 6);
            g2.setColor(new Color(50, 120, 35));
            g2.fillRoundRect(fx + 11, fy + 1, 4, 10, 4, 4);
            g2.setColor(new Color(55, 145, 45));
            g2.fillOval(fx + 8, fy, 8, 6);
        }
    }

    private void drawSnake(Graphics2D g2) {
        for (int i = 0; i < snake.size(); i++) {
            Point p = snake.get(i);
            int x = p.x * TILE_SIZE + 2;
            int y = p.y * TILE_SIZE + 2;
            int size = TILE_SIZE - 4;

            if (i == 0) {
                drawSnakeHead(g2, x, y, size);
            } else {
                drawSnakeBodySegment(g2, i, x, y, size);
            }
        }
    }

    private void drawSnakeHead(Graphics2D g2, int x, int y, int size) {
        g2.setColor(new Color(100, 190, 55));
        g2.fillRoundRect(x, y, size, size, 14, 14);
        g2.setColor(new Color(50, 110, 25));
        g2.drawRoundRect(x, y, size, size, 14, 14);

        int eyeOffset = 6;
        g2.setColor(Color.WHITE);
        g2.fillOval(x + eyeOffset, y + 6, 4, 4);
        g2.fillOval(x + size - 12, y + 6, 4, 4);
        g2.setColor(Color.BLACK);
        g2.fillOval(x + eyeOffset + 1, y + 7, 2, 2);
        g2.fillOval(x + size - 11, y + 7, 2, 2);
    }

    private void drawSnakeBodySegment(Graphics2D g2, int index, int x, int y, int size) {
        int greenShade = 80 + Math.min(70, index * 4);
        g2.setColor(new Color(greenShade, 170 - Math.min(70, index * 3), 60));
        g2.fillRoundRect(x, y, size, size, 12, 12);
        g2.setColor(new Color(40, 90, 20));
        g2.drawRoundRect(x, y, size, size, 12, 12);
    }

    private void drawGameOverScreen(Graphics2D g2) {
        // Transparent overlay
        g2.setColor(new Color(5, 12, 30, 220));
        g2.fillRect(0, 0, BOARD_SIZE, BOARD_SIZE);

        g2.setColor(new Color(240, 240, 250));
        g2.setFont(new Font("Monospaced", Font.BOLD, 40));
        String msg = "GAME OVER";
        int x = (BOARD_SIZE - g2.getFontMetrics().stringWidth(msg)) / 2;
        g2.drawString(msg, x, 200);

        g2.setFont(new Font("Monospaced", Font.BOLD, 20));
        String restartMsg = "PRESS 'R' TO RESTART";
        int x2 = (BOARD_SIZE - g2.getFontMetrics().stringWidth(restartMsg)) / 2;
        g2.drawString(restartMsg, x2, 280);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SnakeGame gamePanel = new SnakeGame();
            try {
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                        break;
                    }
                }
            } catch (Exception ignored) {
            }

            JFrame frame = new JFrame("Modern Snake App");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLayout(new BorderLayout(6, 6));
            frame.add(gamePanel, BorderLayout.CENTER);
            frame.add(gamePanel.createControlPanel(), BorderLayout.EAST);
            frame.setJMenuBar(gamePanel.createMenuBar());
            frame.pack();
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            gamePanel.requestFocusInWindow();
        });
    }
}