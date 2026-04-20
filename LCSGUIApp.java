import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class LCSGUIApp extends JFrame implements ChangeListener {

    // UI Components
    private JTextField textField1, textField2;
    private JTable dpTable, directionTable;
    private JLabel resultLabel;
    private DefaultTableModel dpModel, directionModel;
    private JButton computeButton, pauseButton;
    private JSlider speedSlider;
    private JLabel speedLabel;

    // Animation state
    private Timer animationTimer;
    private String s1, s2;
    private int m, n, currentI = 1, currentJ = 1;
    private int[][] dpTableData, directionTableData;
    private boolean isAnimating = false, isPaused = false;
    private int animDelay = 300;
    private StringBuilder lcsBuilder = new StringBuilder();

    public LCSGUIApp() {
        setTitle("LCS Animated Visualizer");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 750);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        initUI();
        resetTables();
    }

    private void initUI() {
        // Top panel
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        
        topPanel.add(new JLabel("String 1:"));
        textField1 = new JTextField(12);
        topPanel.add(textField1);
        
        topPanel.add(new JLabel("String 2:"));
        textField2 = new JTextField(12);
        topPanel.add(textField2);

        computeButton = new JButton("▶ Compute LCS (Animate)");
        computeButton.addActionListener(e -> startAnimation());
        topPanel.add(computeButton);

        pauseButton = new JButton("⏸ Pause");
        pauseButton.addActionListener(e -> togglePause());
        topPanel.add(pauseButton);

        speedLabel = new JLabel("Speed: 300ms");
        topPanel.add(speedLabel);
        
        speedSlider = new JSlider(JSlider.HORIZONTAL, 100, 1000, 300);
        speedSlider.setPreferredSize(new Dimension(120, 25));
        speedSlider.setMajorTickSpacing(200);
        speedSlider.setPaintTicks(true);
        speedSlider.addChangeListener(this);
        topPanel.add(speedSlider);

        add(topPanel, BorderLayout.NORTH);

        // Center tables
        JPanel centerPanel = new JPanel(new GridLayout(1, 2, 10, 0));

        // DP Table
        JLabel dpLabel = new JLabel("DP Length Matrix", JLabel.CENTER);
        dpLabel.setFont(new Font("Arial", Font.BOLD, 14));
        JPanel dpPanel = new JPanel(new BorderLayout());
        dpPanel.add(dpLabel, BorderLayout.NORTH);
        dpTable = new JTable();
        dpModel = new DefaultTableModel(1, 1);
        dpTable.setModel(dpModel);
        dpTable.setEnabled(false);
        dpTable.setDefaultRenderer(Object.class, new LCSCellRenderer());
        JScrollPane dpScroll = new JScrollPane(dpTable);
        dpPanel.add(dpScroll, BorderLayout.CENTER);
        centerPanel.add(dpPanel);

        // Direction Table
        JLabel dirLabel = new JLabel("Direction Matrix (↖=match ↑=up ←=left)", JLabel.CENTER);
        dirLabel.setFont(new Font("Arial", Font.BOLD, 14));
        JPanel dirPanel = new JPanel(new BorderLayout());
        dirPanel.add(dirLabel, BorderLayout.NORTH);
        directionTable = new JTable();
        directionModel = new DefaultTableModel(1, 1);
        directionTable.setModel(directionModel);
        directionTable.setEnabled(false);
        directionTable.setDefaultRenderer(Object.class, new LCSCellRenderer());
        JScrollPane dirScroll = new JScrollPane(directionTable);
        dirPanel.add(dirScroll, BorderLayout.CENTER);
        centerPanel.add(dirPanel);

        add(centerPanel, BorderLayout.CENTER);

        // Bottom results
        resultLabel = new JLabel("Enter two strings and click Compute LCS to start animation", JLabel.CENTER);
        resultLabel.setFont(new Font("Arial", Font.BOLD, 16));
        resultLabel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        add(resultLabel, BorderLayout.SOUTH);
    }

    private void startAnimation() {
        s1 = textField1.getText().trim().toUpperCase();
        s2 = textField2.getText().trim().toUpperCase();

        if (s1.isEmpty() || s2.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter both strings!", "Input Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        m = s1.length();
        n = s2.length();

        // Setup empty tables with proper dimensions
        setupTables();

        // Initialize DP and direction arrays
        dpTableData = new int[m + 1][n + 1];
        directionTableData = new int[m + 1][n + 1];

        // Reset animation state
        currentI = 1;
        currentJ = 1;
        lcsBuilder = new StringBuilder();
        isAnimating = true;
        isPaused = false;

        // Disable controls
        setControlsEnabled(false);

        // Start timer
        animationTimer = new Timer(animDelay, new AnimationListener());
        animationTimer.start();

        updateStatus("Starting animation... Processing cell (1,1)");
        pauseButton.setEnabled(true);
    }

    private void setupTables() {
        String[] headers = new String[n + 1];
        headers[0] = "";
        for (int k = 0; k < n; k++) {
            headers[k + 1] = String.valueOf(s2.charAt(k));
        }

        String[][] dpData = new String[m + 1][n + 1];
        String[][] dirData = new String[m + 1][n + 1];
        for (int i = 0; i <= m; i++) {
            dpData[i][0] = i > 0 ? String.valueOf(s1.charAt(i - 1)) : "";
            dirData[i][0] = dpData[i][0];
            for (int j = 0; j <= n; j++) {
                dpData[i][j] = "0";
                dirData[i][j] = "";
            }
        }

        dpModel.setDataVector(dpData, headers);
        directionModel.setDataVector(dirData, headers);

        // Column widths
        for (int k = 0; k <= n; k++) {
            dpTable.getColumnModel().getColumn(k).setPreferredWidth(55);
            directionTable.getColumnModel().getColumn(k).setPreferredWidth(55);
        }
        dpTable.getColumnModel().getColumn(0).setPreferredWidth(45);
        directionTable.getColumnModel().getColumn(0).setPreferredWidth(45);
    }

    private void animationStep() {
        if (currentI > m) {
            finishAnimation();
            return;
        }

        char c1 = s1.charAt(currentI - 1);
        char c2 = s2.charAt(currentJ - 1);

        // Compute current cell
        if (c1 == c2) {
            dpTableData[currentI][currentJ] = dpTableData[currentI - 1][currentJ - 1] + 1;
            directionTableData[currentI][currentJ] = 1; // ↖
        } else {
            dpTableData[currentI][currentJ] = Math.max(dpTableData[currentI - 1][currentJ], 
                                                      dpTableData[currentI][currentJ - 1]);
            if (dpTableData[currentI][currentJ] == dpTableData[currentI - 1][currentJ]) {
                directionTableData[currentI][currentJ] = 2; // ↑
            } else {
                directionTableData[currentI][currentJ] = 3; // ←
            }
        }

        // Update tables
        dpModel.setValueAt(String.valueOf(dpTableData[currentI][currentJ]), currentI, currentJ);
        
        String dirArrow = directionTableData[currentI][currentJ] == 1 ? "↖" :
                         directionTableData[currentI][currentJ] == 2 ? "↑" : "←";
        directionModel.setValueAt(dirArrow, currentI, currentJ);

        // Repaint for highlighting
        dpTable.repaint();
        directionTable.repaint();

        updateStatus(String.format("Cell (%d,%d): '%c' vs '%c' = %d (%s)", 
                    currentI, currentJ, c1, c2, dpTableData[currentI][currentJ], dirArrow));

        // Advance position
        currentJ++;
        if (currentJ > n) {
            currentJ = 1;
            currentI++;
            updateStatus(String.format("Row %d complete. Starting row %d...", currentI-1, currentI));
        }
    }

    private void finishAnimation() {
        if (animationTimer != null) {
            animationTimer.stop();
        }
        isAnimating = false;

        // Backtrack to get LCS
        StringBuilder lcs = new StringBuilder();
        int i = m, j = n;
        while (i > 0 && j > 0) {
            int dir = directionTableData[i][j];
            if (dir == 1) {
                lcs.append(s1.charAt(i - 1));
                i--;
                j--;
            } else if (dir == 2) {
                i--;
            } else {
                j--;
            }
        }

        String lcsString = lcs.reverse().toString();
        int lcsLength = dpTableData[m][n];

        resultLabel.setText(String.format("Animation Complete! LCS: \"%s\"    Length: %d", lcsString, lcsLength));
        
        setControlsEnabled(true);
        pauseButton.setEnabled(false);
        speedSlider.setEnabled(true);
    }

    private void togglePause() {
        isPaused = !isPaused;
        pauseButton.setText(isPaused ? "▶ Resume" : "⏸ Pause");
        if (!isPaused && isAnimating) {
            animationTimer.start();
        }
    }

    private void setControlsEnabled(boolean enabled) {
        computeButton.setEnabled(enabled);
        textField1.setEnabled(enabled);
        textField2.setEnabled(enabled);
        speedSlider.setEnabled(enabled);
    }

    private void updateStatus(String message) {
        resultLabel.setText(message);
    }

    private void resetTables() {
        String[] emptyHeaders = {"", ""};
        String[][] emptyData = {{"", ""}};
        dpModel.setDataVector(emptyData, emptyHeaders);
        directionModel.setDataVector(emptyData, emptyHeaders);
    }

    @Override
    public void stateChanged(ChangeEvent e) {
        animDelay = speedSlider.getValue();
        speedLabel.setText("Speed: " + animDelay + "ms");
        if (animationTimer != null) {
            animationTimer.setDelay(animDelay);
        }
    }

    private class AnimationListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (!isPaused) {
                animationStep();
            }
        }
    }

    private class LCSCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            
            if (row == currentI && column == currentJ) {
                c.setBackground(Color.YELLOW);
                c.setForeground(Color.BLACK);
            } else {
                c.setBackground(table.getSelectionBackground());
                c.setForeground(table.getSelectionForeground());
            }
            
            return c;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ex) {
                // Use default
            }
            new LCSGUIApp().setVisible(true);
        });
    }
}
