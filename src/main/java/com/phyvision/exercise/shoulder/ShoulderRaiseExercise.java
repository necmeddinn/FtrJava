package com.phyvision.exercise.shoulder;

import com.phyvision.exercise.Exercise;
import com.phyvision.model.Pose;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Optimized implementation of the shoulder raise exercise.
 * This exercise tracks the angle of the shoulders during lateral arm raises.
 */
public class ShoulderRaiseExercise extends Exercise {
    private static final String NAME = "Shoulder Raise";
    private static final String DESCRIPTION = "Kullanıcı ayakta durur. Kollarını yana doğru 90° olacak şekilde kaldırır (omuz hizasında tutar), sonra geri indirir.";
    private static final String BODY_PART = "Omuzlar";
    
    // Angle thresholds for detecting phases of the exercise
    private static final double UP_SHOULDER_ANGLE_MIN = 82.0; // Minimum angle for raised position
    private static final double UP_SHOULDER_ANGLE_MAX = 98.0; // Maximum angle for raised position
    private static final double DOWN_SHOULDER_ANGLE_MAX = 25.0; // Maximum angle for lowered position
    private static final double ACTIVATION_ANGLE_THRESHOLD = 50.0; // Angle threshold to activate the exercise
    
    // Movement thresholds
    private static final double MIN_ANGLE_CHANGE = 2.5; // Minimum change to detect movement (degrees)
    private static final double MIN_RANGE_OF_MOTION = 65.0; // Minimum required range of motion (degrees)
    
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
    private enum RaiseState {
        WAITING,     // Waiting for exercise activation
        DOWN,        // In down position (arms by sides)
        RAISING,     // Moving from down to up
        UP,          // In up position (arms extended)
        LOWERING,    // Moving from up to down
        COOLDOWN     // Cooldown period between repetitions
    }
    
    // State tracking
    private RaiseState raiseState = RaiseState.WAITING;
    private boolean exerciseActivated = false; // Whether the exercise has been activated by raising arms
    private boolean isReady = false; // Whether the ready position has been maintained long enough
    private boolean firstRepetitionCompleted = false; // Whether the first complete movement has been detected
    private boolean repetitionInProgress = false; // Whether a repetition is currently in progress
    
    // Track correct and incorrect repetitions
    private int correctRepetitions = 0;
    private int incorrectRepetitions = 0;
    
    /**
     * Creates a new shoulder raise exercise.
     *
     * @param targetRepetitions The target number of repetitions
     */
    public ShoulderRaiseExercise(int targetRepetitions) {
        super(NAME, DESCRIPTION, BODY_PART, targetRepetitions);
        this.latestFeedback = "Egzersizi başlatmak için kollarınızı 50 derece üzerine kaldırın";
    }
    
    /**
     * Creates a new shoulder raise exercise with default parameters.
     */
    public ShoulderRaiseExercise() {
        this(10); // Default: 10 reps
    }

    @Override
    public boolean processPose(Pose pose) {
        // Check if required joints are visible
        if (!areRequiredJointsVisible(pose)) {
            addFeedback("Gerekli eklemler görünmüyor. Lütfen kollarınızın ve omuzlarınızın görünür olduğundan emin olun.");
            return false;
        }
        
        // Calculate shoulder angles
        double leftShoulderAngle = calculateShoulderAngle(pose, true);
        double rightShoulderAngle = calculateShoulderAngle(pose, false);
        
        if (Double.isNaN(leftShoulderAngle) || Double.isNaN(rightShoulderAngle)) {
            return false;
        }
        
        // Use the average of both shoulder angles for better accuracy
        double avgShoulderAngle = (leftShoulderAngle + rightShoulderAngle) / 2.0;
        
        // Apply angle smoothing to reduce noise
        updateAngleHistory(avgShoulderAngle);
        double smoothedAngle = getSmoothedAngle();
        
        // Calculate angle change from previous frame
        double angleChange = smoothedAngle - previousAvgShoulderAngle;
        
        // Determine movement direction with confirmation logic
        boolean currentlyMovingUp = angleChange > MIN_ANGLE_CHANGE;
        boolean currentlyMovingDown = angleChange < -MIN_ANGLE_CHANGE;
        
        // Direction change detection with confirmation frames
        if (currentlyMovingUp && !isMovingUp && !isMovingDown) {
            directionConfirmationFrames++;
            if (directionConfirmationFrames >= DIRECTION_CONFIRMATION_FRAMES) {
                isMovingUp = true;
                isMovingDown = false;
                directionConfirmationFrames = 0;
            }
        } else if (currentlyMovingDown && !isMovingDown && !isMovingUp) {
            directionConfirmationFrames++;
            if (directionConfirmationFrames >= DIRECTION_CONFIRMATION_FRAMES) {
                isMovingDown = true;
                isMovingUp = false;
                directionConfirmationFrames = 0;
            }
        } else if (!currentlyMovingUp && !currentlyMovingDown) {
            directionConfirmationFrames = 0;
        }
        
        // Track range of motion
        if (repetitionInProgress) {
            maxAngleInCurrentRep = Math.max(maxAngleInCurrentRep, smoothedAngle);
            minAngleInCurrentRep = Math.min(minAngleInCurrentRep, smoothedAngle);
        }
        
        // Check if exercise should be activated
        if (!exerciseActivated) {
            if (smoothedAngle > ACTIVATION_ANGLE_THRESHOLD) {
                exerciseActivated = true;
                raiseState = RaiseState.WAITING;
                state = ExerciseState.NOT_STARTED;
                addFeedback("Egzersiz başlatıldı! Başlamak için kollarınızı yanınıza indirin.");
            } else {
                // Waiting for initial arm raise
                if (state == ExerciseState.NOT_STARTED) {
                    addFeedback("Egzersizi başlatmak için kollarınızı yana doğru kaldırın (50 derece üzeri).");
                }
                return true;
            }
        }
        
        // Decrement cooldown if active
        if (cooldownFrames > 0) {
            cooldownFrames--;
        }
        
        // Process the exercise based on the current state
        switch (raiseState) {
            case WAITING:
                // Check if arms are in down position
                if (smoothedAngle < DOWN_SHOULDER_ANGLE_MAX) {
                    consecutiveReadyFrames++;
                    
                    // Check if we've maintained the ready position long enough
                    if (consecutiveReadyFrames >= READY_POSITION_FRAME_THRESHOLD && !isReady) {
                        isReady = true;
                        raiseState = RaiseState.DOWN;
                        state = ExerciseState.IN_PROGRESS;
                        addFeedback("Hazır pozisyonu tespit edildi. Şimdi kollarınızı yana doğru kaldırın.");
                    }
                } else {
                    // Reset counter if arms are raised
                    consecutiveReadyFrames = 0;
                    if (smoothedAngle > DOWN_SHOULDER_ANGLE_MAX + 10) {
                        addFeedback("Kollarınız yanınızda olmalı. Lütfen kollarınızı tamamen indirin.");
                    }
                }
                break;
                
            case DOWN:
                // Count consecutive frames in down position
                if (smoothedAngle < DOWN_SHOULDER_ANGLE_MAX) {
                    consecutiveDownFrames++;
                    
                    // Make sure they hold the position for a minimum time
                    if (consecutiveDownFrames >= DOWN_POSITION_FRAME_THRESHOLD) {
                        // Reset up frame counter
                        consecutiveUpFrames = 0;
                    }
                } else {
                    consecutiveDownFrames = 0;
                }
                
                // Check for transition to raising state
                if (isMovingUp && smoothedAngle > DOWN_SHOULDER_ANGLE_MAX + 10) {
                    raiseState = RaiseState.RAISING;
                    consecutiveReadyFrames = 0;
                    consecutiveDownFrames = 0;
                    repetitionInProgress = true;
                    
                    // Reset range of motion tracking
                    maxAngleInCurrentRep = smoothedAngle;
                    minAngleInCurrentRep = smoothedAngle;
                    addFeedback("Kaldırıyorsunuz... Kollarınızı omuz hizasına kadar kaldırın.");
                }
                break;
                
            case RAISING:
                // Check if arms reached the up position
                if (smoothedAngle >= UP_SHOULDER_ANGLE_MIN && smoothedAngle <= UP_SHOULDER_ANGLE_MAX) {
                    consecutiveUpFrames++;
                    
                    // Must maintain up position for the required frames
                    if (consecutiveUpFrames >= UP_POSITION_FRAME_THRESHOLD) {
                        raiseState = RaiseState.UP;
                        isMovingUp = false; // Reset direction as we've reached the peak
                        addFeedback("Kollar yukarıda! Şimdi yavaşça kollarınızı indirin.");
                    }
                } else if (isMovingDown && smoothedAngle < UP_SHOULDER_ANGLE_MIN - 15) {
                    // Arms being lowered without reaching proper height
                    consecutiveUpFrames = 0;
                    raiseState = RaiseState.LOWERING;
                    addFeedback("Kollarınızı yeterince kaldırmadan indiriyorsunuz!");
                } else if (smoothedAngle > UP_SHOULDER_ANGLE_MAX + 10) {
                    // Arms raised too high
                    addFeedback("Dikkat: Kollarınız çok yukarıda, omuz hizasında tutmaya çalışın.");
                }
                break;
                
            case UP:
                // Update the maximum angle while in up position
                maxAngleInCurrentRep = Math.max(maxAngleInCurrentRep, smoothedAngle);
                
                // Check for transition to lowering state
                if (isMovingDown && smoothedAngle < UP_SHOULDER_ANGLE_MIN - 10) {
                    raiseState = RaiseState.LOWERING;
                    consecutiveUpFrames = 0;
                    addFeedback("İndiriyorsunuz... Kollarınızı tamamen yanınıza indirin.");
                }
                break;
                
            case LOWERING:
                // Update the minimum angle while in lowering position
                minAngleInCurrentRep = Math.min(minAngleInCurrentRep, smoothedAngle);
                
                // Check if arms reached the down position
                if (smoothedAngle < DOWN_SHOULDER_ANGLE_MAX) {
                    // Calculate if the range of motion was valid for this repetition
                    double rangeOfMotion = maxAngleInCurrentRep - minAngleInCurrentRep;
                    boolean validRangeOfMotion = (maxAngleInCurrentRep >= UP_SHOULDER_ANGLE_MIN) && 
                                                (minAngleInCurrentRep <= DOWN_SHOULDER_ANGLE_MAX) &&
                                                (rangeOfMotion >= MIN_RANGE_OF_MOTION);
                    
                    // Enter cooldown to prevent double counting
                    raiseState = RaiseState.COOLDOWN;
                    cooldownFrames = REPETITION_COOLDOWN_FRAMES;
                    isMovingDown = false; // Reset direction tracking
                    
                    if (validRangeOfMotion) {
                        // This is a completed repetition
                        if (!firstRepetitionCompleted) {
                            firstRepetitionCompleted = true;
                            addFeedback("İlk hareket tamamlandı. Şimdi tekrarlar sayılmaya başlayacak.");
                        } else {
                            // Count subsequent repetitions
                            currentRepetitions++;
                            correctRepetitions++;
                            
                            String message = String.format("Doğru tekrar %d/%d tamamlandı! (%d doğru, %d yanlış)", 
                                    currentRepetitions, targetRepetitions, correctRepetitions, incorrectRepetitions);
                            addFeedback(message);
                            
                            if (currentRepetitions >= targetRepetitions) {
                                state = ExerciseState.COMPLETED;
                                addFeedback(String.format("Egzersiz tamamlandı! %d doğru, %d yanlış tekrar.", 
                                        correctRepetitions, incorrectRepetitions));
                            }
                        }
                    } else if (firstRepetitionCompleted) {
                        // Invalid repetition
                        incorrectRepetitions++;
                        String feedback = String.format("Hata: Yetersiz hareket aralığı. Ölçülen: %.1f° (Minimum: %.1f°). (%d doğru, %d yanlış)",
                            rangeOfMotion, MIN_RANGE_OF_MOTION, correctRepetitions, incorrectRepetitions);
                        addFeedback(feedback);
                    }
                    
                    // Reset range of motion tracking
                    repetitionInProgress = false;
                }
                break;
                
            case COOLDOWN:
                // Wait in cooldown state
                if (cooldownFrames <= 0) {
                    raiseState = RaiseState.DOWN;
                    consecutiveReadyFrames = 0;
                    
                    // Reset range tracking for next repetition
                    maxAngleInCurrentRep = 0;
                    minAngleInCurrentRep = Double.MAX_VALUE;
                    
                    addFeedback("Şimdi tekrar kollarınızı kaldırın.");
                }
                break;
        }
        
        // Remember the current angle for next frame
        previousAvgShoulderAngle = smoothedAngle;
        
        return true;
    }
    
    /**
     * Updates the angle history queue and sum for smoothing.
     * 
     * @param angle The new angle to add
     */
    private void updateAngleHistory(double angle) {
        // Add new angle to history
        recentAngles.add(angle);
        angleSum += angle;
        
        // Remove oldest angle if we've reached capacity
        if (recentAngles.size() > ANGLE_HISTORY_SIZE) {
            angleSum -= recentAngles.remove();
        }
    }
    
    /**
     * Gets the smoothed angle by averaging recent angles.
     * 
     * @return The smoothed angle
     */
    private double getSmoothedAngle() {
        if (recentAngles.isEmpty()) {
            return 0;
        }
        return angleSum / recentAngles.size();
    }
    
    // Keep track of the previous angle to detect direction changes
    private double previousAvgShoulderAngle = 0;
    
    /**
     * Calculates the shoulder angle.
     * 
     * @param pose The pose to analyze
     * @param isLeft Whether to calculate the left or right shoulder angle
     * @return The shoulder angle in degrees, or NaN if joints are not visible
     */
    private double calculateShoulderAngle(Pose pose, boolean isLeft) {
        int shoulderJointId = isLeft ? Pose.LEFT_SHOULDER : Pose.RIGHT_SHOULDER;
        int elbowJointId = isLeft ? Pose.LEFT_ELBOW : Pose.RIGHT_ELBOW;
        int hipJointId = isLeft ? Pose.LEFT_HIP : Pose.RIGHT_HIP;
        
        return pose.calculateAngle(hipJointId, shoulderJointId, elbowJointId);
    }

    @Override
    protected boolean areRequiredJointsVisible(Pose pose) {
        int[] requiredJoints = {
            Pose.LEFT_SHOULDER, Pose.LEFT_ELBOW, Pose.LEFT_WRIST, Pose.LEFT_HIP,
            Pose.RIGHT_SHOULDER, Pose.RIGHT_ELBOW, Pose.RIGHT_WRIST, Pose.RIGHT_HIP
        };
        
        return pose.areJointsVisible(requiredJoints, minVisibilityThreshold);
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
    
    /**
     * Gets the current state of the raise movement.
     *
     * @return The raise state as a string
     */
    public String getRaiseState() {
        return raiseState.toString();
    }
    
    /**
     * Gets the accuracy percentage.
     *
     * @return The accuracy percentage as a string
     */
    public String getAccuracyPercentage() {
        if (currentRepetitions == 0) {
            return "100%";
        }
        
        double accuracy = (double) correctRepetitions / currentRepetitions * 100.0;
        return String.format("%.1f%%", accuracy);
    }
    
    /**
     * Gets the accuracy as a decimal.
     *
     * @return The accuracy as a decimal between 0 and 1
     */
    public double getAccuracy() {
        if (currentRepetitions == 0) {
            return 1.0;
        }
        return (double) correctRepetitions / currentRepetitions;
    }
    
    @Override
    public void reset() {
        super.reset();
        this.raiseState = RaiseState.WAITING;
        this.exerciseActivated = false;
        this.isReady = false;
        this.firstRepetitionCompleted = false;
        this.correctRepetitions = 0;
        this.incorrectRepetitions = 0;
        this.consecutiveReadyFrames = 0;
        this.consecutiveUpFrames = 0;
        this.consecutiveDownFrames = 0;
        this.previousAvgShoulderAngle = 0;
        this.repetitionInProgress = false;
        this.cooldownFrames = 0;
        this.directionConfirmationFrames = 0;
        this.isMovingUp = false;
        this.isMovingDown = false;
        this.recentAngles.clear();
        this.angleSum = 0;
        this.maxAngleInCurrentRep = 0;
        this.minAngleInCurrentRep = Double.MAX_VALUE;
        this.latestFeedback = "Egzersizi başlatmak için kollarınızı 50 derece üzerine kaldırın";
    }
} 