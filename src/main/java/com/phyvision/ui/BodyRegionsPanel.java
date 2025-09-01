package com.phyvision.ui;

import com.phyvision.exercise.Exercise;
import com.phyvision.model.BodyRegion;
import com.phyvision.service.ExerciseService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;

/**
 * Panel for displaying body regions and their exercises.
 */
public class BodyRegionsPanel extends JPanel {
    private final ExerciseService exerciseService;
    private final JTree regionsTree;
    private final JPanel detailPanel;
    private ExerciseSelectionListener exerciseSelectionListener;
    
    // Colors
    private static final Color PRIMARY_COLOR = new Color(138, 116, 185);
    private static final Color BACKGROUND_COLOR = new Color(245, 245, 250);
    private static final Color CARD_BACKGROUND = Color.WHITE;
    
    /**
     * Interface for listening to exercise selection events.
     */
    public interface ExerciseSelectionListener {
        /**
         * Called when an exercise is selected.
         *
         * @param exercise The selected exercise
         */
        void onExerciseSelected(Exercise exercise);
    }
    
    /**
     * Creates a new body regions panel.
     *
     * @param exerciseService The exercise service
     */
    public BodyRegionsPanel(ExerciseService exerciseService) {
        this.exerciseService = exerciseService;
        
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(20, 20, 20, 20));
        setBackground(BACKGROUND_COLOR);
        
        // Create the tree
        DefaultMutableTreeNode root = new DefaultMutableTreeNode("Vücut Bölgeleri");
        DefaultTreeModel treeModel = new DefaultTreeModel(root);
        regionsTree = new JTree(treeModel);
        regionsTree.setRootVisible(false);
        regionsTree.setShowsRootHandles(true);
        regionsTree.setBackground(BACKGROUND_COLOR);
        regionsTree.setRowHeight(30);
        regionsTree.setFont(new Font("Arial", Font.PLAIN, 14));
        
        // Customize tree cell renderer
        DefaultTreeCellRenderer renderer = new DefaultTreeCellRenderer();
        renderer.setLeafIcon(null);
        renderer.setClosedIcon(null);
        renderer.setOpenIcon(null);
        renderer.setBackgroundNonSelectionColor(BACKGROUND_COLOR);
        renderer.setBackgroundSelectionColor(PRIMARY_COLOR);
        renderer.setTextSelectionColor(Color.WHITE);
        renderer.setTextNonSelectionColor(Color.BLACK);
        regionsTree.setCellRenderer(renderer);
        
        // Add regions to the tree
        populateTree(root);
        treeModel.reload(); // Reload the model to show the nodes
        
        // Expand all nodes
        for (int i = 0; i < regionsTree.getRowCount(); i++) {
            regionsTree.expandRow(i);
        }
        
        // Create the scroll pane
        JScrollPane scrollPane = new JScrollPane(regionsTree);
        scrollPane.setPreferredSize(new Dimension(250, 0));
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setBackground(BACKGROUND_COLOR);
        
        // Create a panel for the tree with a title
        JPanel treePanel = new JPanel(new BorderLayout());
        treePanel.setBackground(BACKGROUND_COLOR);
        
        JLabel treeTitle = new JLabel("Vücut Bölgeleri");
        treeTitle.setFont(new Font("Arial", Font.BOLD, 16));
        treeTitle.setBorder(BorderFactory.createEmptyBorder(0, 5, 10, 0));
        treePanel.add(treeTitle, BorderLayout.NORTH);
        treePanel.add(scrollPane, BorderLayout.CENTER);
        
        // Create the detail panel with a card-like design
        detailPanel = new JPanel(new BorderLayout());
        detailPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(230, 230, 230), 1),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        ));
        detailPanel.setBackground(CARD_BACKGROUND);
        
        // Add a default message to the detail panel
        JPanel defaultPanel = new JPanel(new BorderLayout());
        defaultPanel.setBackground(CARD_BACKGROUND);
        
        JLabel defaultIcon = new JLabel(UIManager.getIcon("OptionPane.informationIcon"));
        defaultIcon.setHorizontalAlignment(SwingConstants.CENTER);
        defaultPanel.add(defaultIcon, BorderLayout.NORTH);
        
        JLabel defaultLabel = new JLabel("Lütfen sol taraftan bir bölge veya egzersiz seçin");
        defaultLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        defaultLabel.setHorizontalAlignment(SwingConstants.CENTER);
        defaultLabel.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        defaultPanel.add(defaultLabel, BorderLayout.CENTER);
        
        detailPanel.add(defaultPanel, BorderLayout.CENTER);
        
        // Create a container for the detail panel with some padding
        JPanel detailContainer = new JPanel(new BorderLayout());
        detailContainer.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));
        detailContainer.setBackground(BACKGROUND_COLOR);
        detailContainer.add(detailPanel, BorderLayout.CENTER);
        
        // Add the components
        add(treePanel, BorderLayout.WEST);
        add(detailContainer, BorderLayout.CENTER);
        
        // Add tree selection listener
        regionsTree.addTreeSelectionListener(new TreeSelectionListener() {
            @Override
            public void valueChanged(TreeSelectionEvent e) {
                DefaultMutableTreeNode node = (DefaultMutableTreeNode) regionsTree.getLastSelectedPathComponent();
                if (node == null) {
                    return;
                }
                
                Object nodeInfo = node.getUserObject();
                if (node.isLeaf() && nodeInfo instanceof Exercise) {
                    Exercise exercise = (Exercise) nodeInfo;
                    showExerciseDetails(exercise);
                    
                    // Don't notify listener automatically - let the user click the start button
                } else if (nodeInfo instanceof BodyRegion) {
                    BodyRegion region = (BodyRegion) nodeInfo;
                    showRegionDetails(region);
                }
            }
        });
    }
    
    /**
     * Populates the tree with body regions and exercises.
     *
     * @param root The root node
     */
    private void populateTree(DefaultMutableTreeNode root) {
        for (BodyRegion region : exerciseService.getBodyRegions()) {
            DefaultMutableTreeNode regionNode = new DefaultMutableTreeNode(region);
            root.add(regionNode);
            
            for (Exercise exercise : region.getExercises()) {
                DefaultMutableTreeNode exerciseNode = new DefaultMutableTreeNode(exercise);
                regionNode.add(exerciseNode);
            }
        }
    }
    
    /**
     * Shows details for a body region.
     *
     * @param region The body region
     */
    private void showRegionDetails(BodyRegion region) {
        detailPanel.removeAll();
        
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(CARD_BACKGROUND);
        
        // Region title
        JLabel nameLabel = new JLabel(region.getName());
        nameLabel.setFont(new Font("Arial", Font.BOLD, 24));
        nameLabel.setForeground(PRIMARY_COLOR);
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(nameLabel);
        panel.add(Box.createRigidArea(new Dimension(0, 15)));
        
        // Region description
        JLabel descLabel = new JLabel(region.getDescription());
        descLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        descLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(descLabel);
        panel.add(Box.createRigidArea(new Dimension(0, 30)));
        
        // Exercises section
        JLabel exercisesLabel = new JLabel("Bu bölgedeki egzersizler:");
        exercisesLabel.setFont(new Font("Arial", Font.BOLD, 16));
        exercisesLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(exercisesLabel);
        panel.add(Box.createRigidArea(new Dimension(0, 15)));
        
        // Exercises list
        JPanel exercisesPanel = new JPanel();
        exercisesPanel.setLayout(new BoxLayout(exercisesPanel, BoxLayout.Y_AXIS));
        exercisesPanel.setBackground(CARD_BACKGROUND);
        exercisesPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        for (Exercise exercise : region.getExercises()) {
            JPanel exerciseItem = createExerciseListItem(exercise);
            exerciseItem.setAlignmentX(Component.LEFT_ALIGNMENT);
            exercisesPanel.add(exerciseItem);
            exercisesPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        }
        
        panel.add(exercisesPanel);
        
        detailPanel.add(panel, BorderLayout.CENTER);
        detailPanel.revalidate();
        detailPanel.repaint();
    }
    
    /**
     * Creates an exercise list item panel.
     *
     * @param exercise The exercise
     * @return The panel
     */
    private JPanel createExerciseListItem(Exercise exercise) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(250, 250, 255));
        panel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(230, 230, 240), 1),
                BorderFactory.createEmptyBorder(10, 15, 10, 15)
        ));
        
        JLabel nameLabel = new JLabel(exercise.getName());
        nameLabel.setFont(new Font("Arial", Font.BOLD, 14));
        
        JButton startButton = new JButton("Başlat");
        startButton.setBackground(PRIMARY_COLOR);
        startButton.setForeground(Color.WHITE);
        startButton.setFocusPainted(false);
        startButton.addActionListener(e -> {
            if (exerciseSelectionListener != null) {
                exerciseSelectionListener.onExerciseSelected(exercise);
            }
        });
        
        panel.add(nameLabel, BorderLayout.WEST);
        panel.add(startButton, BorderLayout.EAST);
        
        return panel;
    }
    
    /**
     * Shows details for an exercise.
     *
     * @param exercise The exercise
     */
    private void showExerciseDetails(Exercise exercise) {
        detailPanel.removeAll();
        
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(CARD_BACKGROUND);
        
        // Exercise title
        JLabel nameLabel = new JLabel(exercise.getName());
        nameLabel.setFont(new Font("Arial", Font.BOLD, 24));
        nameLabel.setForeground(PRIMARY_COLOR);
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(nameLabel);
        panel.add(Box.createRigidArea(new Dimension(0, 15)));
        
        // Body part badge
        JPanel badgePanel = new JPanel();
        badgePanel.setLayout(new FlowLayout(FlowLayout.LEFT, 0, 0));
        badgePanel.setBackground(CARD_BACKGROUND);
        badgePanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JLabel bodyPartLabel = new JLabel(exercise.getBodyPart());
        bodyPartLabel.setFont(new Font("Arial", Font.BOLD, 12));
        bodyPartLabel.setForeground(Color.WHITE);
        bodyPartLabel.setBackground(PRIMARY_COLOR);
        bodyPartLabel.setOpaque(true);
        bodyPartLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        badgePanel.add(bodyPartLabel);
        
        panel.add(badgePanel);
        panel.add(Box.createRigidArea(new Dimension(0, 20)));
        
        // Exercise description
        JLabel descTitleLabel = new JLabel("Egzersiz Açıklaması:");
        descTitleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        descTitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(descTitleLabel);
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        
        JTextArea descArea = new JTextArea(exercise.getDescription());
        descArea.setFont(new Font("Arial", Font.PLAIN, 14));
        descArea.setWrapStyleWord(true);
        descArea.setLineWrap(true);
        descArea.setEditable(false);
        descArea.setBackground(CARD_BACKGROUND);
        descArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(descArea);
        panel.add(Box.createRigidArea(new Dimension(0, 20)));
        
        // Exercise details
        JPanel detailsPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        detailsPanel.setBackground(CARD_BACKGROUND);
        detailsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        
        // Repetitions info
        JPanel repsPanel = new JPanel();
        repsPanel.setLayout(new BoxLayout(repsPanel, BoxLayout.Y_AXIS));
        repsPanel.setBackground(new Color(245, 245, 250));
        repsPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        
        JLabel repsTitle = new JLabel("Hedef Tekrar");
        repsTitle.setFont(new Font("Arial", Font.BOLD, 14));
        repsTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel repsValue = new JLabel(String.valueOf(exercise.getTargetRepetitions()));
        repsValue.setFont(new Font("Arial", Font.BOLD, 24));
        repsValue.setForeground(PRIMARY_COLOR);
        repsValue.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        repsPanel.add(repsTitle);
        repsPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        repsPanel.add(repsValue);
        
        // Difficulty info (placeholder)
        JPanel difficultyPanel = new JPanel();
        difficultyPanel.setLayout(new BoxLayout(difficultyPanel, BoxLayout.Y_AXIS));
        difficultyPanel.setBackground(new Color(245, 245, 250));
        difficultyPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        
        JLabel diffTitle = new JLabel("Zorluk");
        diffTitle.setFont(new Font("Arial", Font.BOLD, 14));
        diffTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel diffValue = new JLabel("Orta");
        diffValue.setFont(new Font("Arial", Font.BOLD, 24));
        diffValue.setForeground(PRIMARY_COLOR);
        diffValue.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        difficultyPanel.add(diffTitle);
        difficultyPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        difficultyPanel.add(diffValue);
        
        detailsPanel.add(repsPanel);
        detailsPanel.add(difficultyPanel);
        
        panel.add(detailsPanel);
        panel.add(Box.createRigidArea(new Dimension(0, 30)));
        
        // Start button
        JButton startButton = new JButton("Egzersizi Başlat");
        startButton.setFont(new Font("Arial", Font.BOLD, 14));
        startButton.setBackground(new Color(240, 240, 245));
        startButton.setForeground(Color.BLACK);
        startButton.setFocusPainted(false);
        startButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        startButton.addActionListener(e -> {
            if (exerciseSelectionListener != null) {
                exerciseSelectionListener.onExerciseSelected(exercise);
            }
        });
        
        panel.add(startButton);
        
        detailPanel.add(new JScrollPane(panel), BorderLayout.CENTER);
        detailPanel.revalidate();
        detailPanel.repaint();
    }
    
    /**
     * Sets the exercise selection listener.
     *
     * @param listener The listener
     */
    public void setExerciseSelectionListener(ExerciseSelectionListener listener) {
        this.exerciseSelectionListener = listener;
    }
    
    /**
     * Refreshes the tree.
     */
    public void refresh() {
        DefaultMutableTreeNode root = (DefaultMutableTreeNode) regionsTree.getModel().getRoot();
        root.removeAllChildren();
        populateTree(root);
        ((DefaultTreeModel) regionsTree.getModel()).reload();
        
        // Expand all nodes
        for (int i = 0; i < regionsTree.getRowCount(); i++) {
            regionsTree.expandRow(i);
        }
    }
} 