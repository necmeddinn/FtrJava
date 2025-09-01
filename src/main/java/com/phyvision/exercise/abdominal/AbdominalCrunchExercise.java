package com.phyvision.exercise.abdominal;

import com.phyvision.exercise.Exercise;
import com.phyvision.model.Pose;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Abdominal crunch exercise for strengthening core muscles.
 * This exercise tracks the angle of the torso during crunch movements.
 */
public class AbdominalCrunchExercise extends Exercise {
    private static final String NAME = "Abdominal Crunch";
    private static final String DESCRIPTION = "Sırtüstü yatın, dizlerinizi bükün ve ayaklarınızı yere düz basın. Ellerinizi başınızın arkasında birleştirin. Üst vücudunuzu yukarı kaldırın ve sonra yavaşça başlangıç pozisyonuna dönün.";
    private static final String BODY_PART = "Karın";
    
    // Angle thresholds for detecting phases of the exercise
    private static final double UP_TORSO_ANGLE_MIN = 30.0; // Minimum angle for raised position
    private static final double UP_TORSO_ANGLE_MAX = 60.0; // Maximum angle for raised position
    private static final double DOWN_TORSO_ANGLE_MAX = 10.0; // Maximum angle for lowered position
    private static final double ACTIVATION_ANGLE_THRESHOLD = 15.0; // Angle threshold to activate the exercise
    
    // Movement thresholds
    private static final double MIN_ANGLE_CHANGE = 2.0; // Minimum change to detect movement (degrees)
    private static final double MIN_RANGE_OF_MOTION = 20.0; // Minimum required range of motion (degrees)
    
    // Frame counting thresholds
    private static final int READY_POSITION_FRAME_THRESHOLD = 30; // Frames needed for ready position
    private static final int UP_POSITION_FRAME_THRESHOLD = 8; // Frames needed for up position
    private static final int DOWN_POSITION_FRAME_THRESHOLD = 8; // Frames needed for down position
    private static final int REPETITION_COOLDOWN_FRAMES = 15; // Frames to wait before allowing another rep
    private static final int ANGLE_HISTORY_SIZE = 7; // Number of frames to average for angle smoothing
    private static final int DIRECTION_CONFIRMATION_FRAMES = 4; // Frames needed to confirm direction changes
    
    // Frame counters
    private int consecutiveReadyFrames = 0; // Consecutive frames in ready position
    private int consecutiveUpFrames = 0; // Consecutive frames in up position
    private int consecutiveDownFrames = 0; // Consecutive frames in down position
    private int cooldownFrames = 0; // Counter for cooldown period
    private int directionConfirmationFrames = 0; // Counter for confirming direction changes
    
    // Queue for storing recent angle values to smooth noise
    private Queue<Double> recentAngles = new LinkedList<>();
    private double angleSum = 0;
    
    // Range of motion tracking
    private double maxAngleInCurrentRep = 0;
    private double minAngleInCurrentRep = Double.MAX_VALUE;
    
    // Movement direction tracking
    private boolean isMovingUp = false;
    private boolean isMovingDown = false;
    
    // Exercise state enum for clearer state management
    private enum CrunchState {
        WAITING,     // Waiting for exercise activation
        DOWN,        // In down position (lying flat)
        CRUNCHING,   // Moving from down to up
        UP,          // In up position (torso raised)
        LOWERING,    // Moving from up to down
        COOLDOWN     // Cooldown period between repetitions
    }
    
    // State tracking
    private CrunchState crunchState = CrunchState.WAITING;
    private boolean exerciseActivated = false; // Whether the exercise has been activated
    private boolean isReady = false; // Whether the ready position has been maintained long enough
    private boolean firstRepetitionCompleted = false; // Whether the first complete movement has been detected
    private boolean repetitionInProgress = false; // Whether a repetition is currently in progress
    
    // Track correct and incorrect repetitions
    private int correctRepetitions = 0;
    private int incorrectRepetitions = 0;
    
    /**
     * Creates a new abdominal crunch exercise.
     *
     * @param targetRepetitions The target number of repetitions
     */
    public AbdominalCrunchExercise(int targetRepetitions) {
        super(NAME, DESCRIPTION, BODY_PART, targetRepetitions);
        this.latestFeedback = "Egzersizi başlatmak için üst vücudunuzu 15 derece üzerine kaldırın";
    }
    
    /**
     * Creates a new abdominal crunch exercise with default parameters.
     */
    public AbdominalCrunchExercise() {
        this(10); // Default: 10 reps
    }

    @Override
    public boolean processPose(Pose pose) {
        // Check if required joints are visible
        if (!areRequiredJointsVisible(pose)) {
            addFeedback("Gerekli eklemler görünmüyor. Lütfen üst vücudunuzun ve kalçalarınızın görünür olduğundan emin olun.");
            return false;
        }
        
        // Calculate torso angle (angle between shoulders and hips)
        double torsoAngle = calculateTorsoAngle(pose);
        
        // Smooth the angle using moving average
        double smoothedAngle = smoothAngle(torsoAngle);
        
        // Update state based on current angle and previous state
        updateExerciseState(smoothedAngle);
        
        // Check for repetition completion
        checkRepetitionCompletion(smoothedAngle);
        
        // Update feedback based on current state
        updateFeedback(smoothedAngle);
        
        return true;
    }
    
    /**
     * Calculates the torso angle based on shoulder and hip positions.
     *
     * @param pose The pose to analyze
     * @return The torso angle in degrees
     */
    private double calculateTorsoAngle(Pose pose) {
        // Get shoulder and hip joints
        double leftShoulderY = pose.getJoint(11).getPosition().getY(); // Left shoulder
        double rightShoulderY = pose.getJoint(12).getPosition().getY(); // Right shoulder
        double leftHipY = pose.getJoint(23).getPosition().getY(); // Left hip
        double rightHipY = pose.getJoint(24).getPosition().getY(); // Right hip
        
        // Calculate average positions
        double shoulderY = (leftShoulderY + rightShoulderY) / 2.0;
        double hipY = (leftHipY + rightHipY) / 2.0;
        
        // Calculate angle relative to horizontal
        double deltaY = shoulderY - hipY;
        double deltaX = 1.0; // Assume horizontal distance of 1 unit
        
        double angle = Math.toDegrees(Math.atan2(deltaY, deltaX));
        
        // Normalize angle to be positive when torso is raised
        return Math.abs(angle);
    }
    
    /**
     * Smooths the angle using a moving average to reduce noise.
     *
     * @param currentAngle The current angle
     * @return The smoothed angle
     */
    private double smoothAngle(double currentAngle) {
        if (recentAngles.size() >= ANGLE_HISTORY_SIZE) {
            angleSum -= recentAngles.poll();
        }
        
        recentAngles.offer(currentAngle);
        angleSum += currentAngle;
        
        return angleSum / recentAngles.size();
    }
    
    /**
     * Updates the exercise state based on the current angle.
     *
     * @param angle The current torso angle
     */
    private void updateExerciseState(double angle) {
        switch (crunchState) {
            case WAITING:
                if (angle > ACTIVATION_ANGLE_THRESHOLD) {
                    exerciseActivated = true;
                    crunchState = CrunchState.DOWN;
                    consecutiveReadyFrames = 0;
                    addFeedback("Egzersiz başlatıldı. Sırtüstü pozisyonda yatın.");
                }
                break;
                
            case DOWN:
                if (angle <= DOWN_TORSO_ANGLE_MAX) {
                    consecutiveReadyFrames++;
                    if (consecutiveReadyFrames >= READY_POSITION_FRAME_THRESHOLD) {
                        isReady = true;
                        crunchState = CrunchState.CRUNCHING;
                        addFeedback("Başlangıç pozisyonu alındı. Üst vücudunuzu yukarı kaldırın.");
                    }
                } else {
                    consecutiveReadyFrames = 0;
                }
                break;
                
            case CRUNCHING:
                if (angle > UP_TORSO_ANGLE_MIN && angle <= UP_TORSO_ANGLE_MAX) {
                    consecutiveUpFrames++;
                    if (consecutiveUpFrames >= UP_POSITION_FRAME_THRESHOLD) {
                        crunchState = CrunchState.UP;
                        addFeedback("Mükemmel! Şimdi yavaşça başlangıç pozisyonuna dönün.");
                    }
                } else {
                    consecutiveUpFrames = 0;
                }
                break;
                
            case UP:
                if (angle <= DOWN_TORSO_ANGLE_MAX) {
                    consecutiveDownFrames++;
                    if (consecutiveDownFrames >= DOWN_POSITION_FRAME_THRESHOLD) {
                        crunchState = CrunchState.COOLDOWN;
                        cooldownFrames = 0;
                        addFeedback("Tekrar tamamlandı! Kısa bir süre bekleyin.");
                    }
                } else {
                    consecutiveDownFrames = 0;
                }
                break;
                
            case COOLDOWN:
                cooldownFrames++;
                if (cooldownFrames >= REPETITION_COOLDOWN_FRAMES) {
                    crunchState = CrunchState.DOWN;
                    consecutiveReadyFrames = 0;
                    addFeedback("Bir sonraki tekrar için hazırlanın.");
                }
                break;
        }
    }
    
    /**
     * Checks if a repetition has been completed.
     *
     * @param angle The current torso angle
     */
    private void checkRepetitionCompletion(double angle) {
        // Track range of motion for current repetition
        if (crunchState == CrunchState.CRUNCHING || crunchState == CrunchState.UP) {
            maxAngleInCurrentRep = Math.max(maxAngleInCurrentRep, angle);
            minAngleInCurrentRep = Math.min(minAngleInCurrentRep, angle);
        }
        
        // Check if repetition is completed
        if (crunchState == CrunchState.COOLDOWN && cooldownFrames == 0) {
            double rangeOfMotion = maxAngleInCurrentRep - minAngleInCurrentRep;
            
            if (rangeOfMotion >= MIN_RANGE_OF_MOTION) {
                currentRepetitions++;
                correctRepetitions++;
                
                if (currentRepetitions >= targetRepetitions) {
                    state = ExerciseState.COMPLETED;
                    addFeedback("Tebrikler! Egzersiz tamamlandı.");
                }
            } else {
                incorrectRepetitions++;
                addFeedback("Hareket aralığı yetersiz. Daha fazla yukarı kaldırın.");
            }
            
            // Reset tracking variables
            maxAngleInCurrentRep = 0;
            minAngleInCurrentRep = Double.MAX_VALUE;
        }
    }
    
    /**
     * Updates the feedback based on the current state and angle.
     *
     * @param angle The current torso angle
     */
    private void updateFeedback(double angle) {
        if (state == ExerciseState.COMPLETED) {
            return;
        }
        
        switch (crunchState) {
            case WAITING:
                if (angle < ACTIVATION_ANGLE_THRESHOLD) {
                    setLatestFeedback("Egzersizi başlatmak için üst vücudunuzu " + ACTIVATION_ANGLE_THRESHOLD + " derece üzerine kaldırın");
                }
                break;
                
            case DOWN:
                if (angle > DOWN_TORSO_ANGLE_MAX) {
                    setLatestFeedback("Sırtüstü pozisyonda yatın ve üst vücudunuzu düz tutun");
                } else {
                    setLatestFeedback("Başlangıç pozisyonu alınıyor...");
                }
                break;
                
            case CRUNCHING:
                if (angle < UP_TORSO_ANGLE_MIN) {
                    setLatestFeedback("Üst vücudunuzu daha fazla yukarı kaldırın");
                } else if (angle > UP_TORSO_ANGLE_MAX) {
                    setLatestFeedback("Çok fazla kaldırdınız. Biraz indirin");
                } else {
                    setLatestFeedback("Mükemmel pozisyon! Bu pozisyonu koruyun");
                }
                break;
                
            case UP:
                setLatestFeedback("Şimdi yavaşça başlangıç pozisyonuna dönün");
                break;
                
            case COOLDOWN:
                setLatestFeedback("Tekrar tamamlandı! Kısa bir süre bekleyin");
                break;
        }
    }
    
    @Override
    protected boolean areRequiredJointsVisible(Pose pose) {
        // Check if shoulders and hips are visible
        return pose.getJoint(11).getVisibility() > minVisibilityThreshold && // Left shoulder
               pose.getJoint(12).getVisibility() > minVisibilityThreshold && // Right shoulder
               pose.getJoint(23).getVisibility() > minVisibilityThreshold && // Left hip
               pose.getJoint(24).getVisibility() > minVisibilityThreshold;   // Right hip
    }
    
    /**
     * Gets the number of correct repetitions.
     *
     * @return The number of correct repetitions
     */
    public int getCorrectRepetitions() {
        return correctRepetitions;
    }
    
    /**
     * Gets the number of incorrect repetitions.
     *
     * @return The number of incorrect repetitions
     */
    public int getIncorrectRepetitions() {
        return incorrectRepetitions;
    }
    
    @Override
    public void reset() {
        super.reset();
        crunchState = CrunchState.WAITING;
        exerciseActivated = false;
        isReady = false;
        firstRepetitionCompleted = false;
        repetitionInProgress = false;
        consecutiveReadyFrames = 0;
        consecutiveUpFrames = 0;
        consecutiveDownFrames = 0;
        cooldownFrames = 0;
        directionConfirmationFrames = 0;
        recentAngles.clear();
        angleSum = 0;
        maxAngleInCurrentRep = 0;
        minAngleInCurrentRep = Double.MAX_VALUE;
        isMovingUp = false;
        isMovingDown = false;
        correctRepetitions = 0;
        incorrectRepetitions = 0;
        this.latestFeedback = "Egzersizi başlatmak için üst vücudunuzu 15 derece üzerine kaldırın";
    }
}
