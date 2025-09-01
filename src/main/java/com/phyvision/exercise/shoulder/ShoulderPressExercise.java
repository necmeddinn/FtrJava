package com.phyvision.exercise.shoulder;

import com.phyvision.exercise.Exercise;
import com.phyvision.model.Pose;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Optimized implementation of the shoulder press exercise.
 * This exercise tracks the angle of the elbows and shoulders during a shoulder press.
 */
public class ShoulderPressExercise extends Exercise {
    private static final String NAME = "Shoulder Press";
    private static final String DESCRIPTION = "Omuz hizasında dirsekler bükülü başlayın, sonra kollarınızı başınızın üzerine kadar düz bir şekilde itin.";
    private static final String BODY_PART = "Omuzlar";
    
    // Angle thresholds for detecting the start and end of a repetition
    private static final double START_ELBOW_ANGLE_THRESHOLD = 85.0; // Elbows bent at around 85 degrees
    private static final double END_ELBOW_ANGLE_THRESHOLD = 165.0;  // Arms nearly straight
    
    // Movement thresholds
    private static final double MIN_ANGLE_CHANGE = 3.0; // Minimum change to detect movement
    private static final double MIN_RANGE_OF_MOTION = 60.0; // Minimum required range of motion
    
    // Frame counting thresholds
    private static final int READY_POSITION_FRAME_THRESHOLD = 30; // Frames needed for ready position
    private static final int UP_POSITION_FRAME_THRESHOLD = 8; // Frames needed in up position
    private static final int DOWN_POSITION_FRAME_THRESHOLD = 8; // Frames needed in down position
    private static final int ANGLE_HISTORY_SIZE = 7; // Number of frames to average for angle smoothing
    private static final int DIRECTION_CONFIRMATION_FRAMES = 4; // Frames needed to confirm direction changes
    private static final int COOLDOWN_FRAMES = 10; // Frames to wait before counting new repetition
    
    // Tolerance for angle checks
    private static final double ANGLE_TOLERANCE = 10.0;
    
    // Thresholds for determining correct form
    private static final double ELBOW_ANGLE_MIN_THRESHOLD = 80.0;  // Minimum acceptable elbow angle at starting position
    private static final double ELBOW_ANGLE_MAX_THRESHOLD = 170.0; // Maximum acceptable elbow angle at end position
    private static final double SHOULDER_ALIGNMENT_THRESHOLD = 0.05; // Maximum acceptable shoulder y-difference
    private static final double ARM_ALIGNMENT_THRESHOLD = 0.1;     // Maximum acceptable wrist-shoulder x-difference
    
    // Form quality thresholds (percentage for a rep to be considered correct)
    private static final double FORM_QUALITY_THRESHOLD = 0.7;      // 70% quality required for a correct rep
    
    // Exercise state enum for clearer state management
    private enum PressState {
        WAITING,     // Waiting for exercise activation
        DOWN,        // In down position (arms bent at shoulder level)
        PRESSING,    // Moving from down to up
        UP,          // In up position (arms extended)
        LOWERING,    // Moving from up to down
        COOLDOWN     // Cooldown period between repetitions
    }
    
    // State tracking
    private PressState pressState = PressState.WAITING;
    private boolean isReady = false; // Whether the ready position has been maintained long enough
    private boolean firstRepetitionCompleted = false; // Whether the first complete movement has been detected
    
    // Frame counters
    private int consecutiveReadyFrames = 0; // Consecutive frames in ready position
    private int consecutiveUpFrames = 0; // Consecutive frames in up position
    private int consecutiveDownFrames = 0; // Consecutive frames in down position
    private int cooldownFrames = 0; // Counter for cooldown period
    private int directionConfirmationFrames = 0; // Counter for confirming direction changes
    
    // Movement direction tracking
    private boolean isMovingUp = false;
    private boolean isMovingDown = false;
    
    // Angle tracking
    private double lastLeftElbowAngle = Double.NaN;
    private double lastRightElbowAngle = Double.NaN;
    private double previousAvgElbowAngle = 0;
    
    // Range of motion tracking
    private double maxElbowAngle = 0;
    private double minElbowAngle = 180;
    private boolean repetitionInProgress = false;
    
    // Queue for storing recent angle values to smooth noise
    private Queue<Double> recentAngles = new LinkedList<>();
    private double angleSum = 0;
    
    // Form quality tracking
    private int formErrors;
    private double formQualityScore;
    
    // Track correct and incorrect repetitions
    private int correctRepetitions;
    private int incorrectRepetitions;
    private boolean currentRepetitionCorrect;
    private String movementState;
    
    /**
     * Creates a new shoulder press exercise.
     *
     * @param targetRepetitions The target number of repetitions
     */
    public ShoulderPressExercise(int targetRepetitions) {
        super(NAME, DESCRIPTION, BODY_PART, targetRepetitions);
        this.correctRepetitions = 0;
        this.incorrectRepetitions = 0;
        this.currentRepetitionCorrect = true;
        this.movementState = "hazır";
        this.latestFeedback = "Başlangıç pozisyonu için hazırlanın";
        this.formErrors = 0;
        this.formQualityScore = 1.0;
    }
    
    /**
     * Creates a new shoulder press exercise with default parameters.
     */
    public ShoulderPressExercise() {
        this(10); // Default: 10 reps
    }

    @Override
    public boolean processPose(Pose pose) {
        // Check if required joints are visible
        if (!areRequiredJointsVisible(pose)) {
            addFeedback("Gerekli eklemler görünmüyor. Lütfen kollarınızın ve omuzlarınızın görünür olduğundan emin olun.");
            return false;
        }
        
        // Calculate elbow angles
        double leftElbowAngle = calculateElbowAngle(pose, true);
        double rightElbowAngle = calculateElbowAngle(pose, false);
        
        if (Double.isNaN(leftElbowAngle) || Double.isNaN(rightElbowAngle)) {
            return false;
        }
        
        // Use the average of both elbow angles for better accuracy
        double avgElbowAngle = (leftElbowAngle + rightElbowAngle) / 2.0;
        
        // Apply angle smoothing to reduce noise
        updateAngleHistory(avgElbowAngle);
        double smoothedAngle = getSmoothedAngle();
        
        // Calculate angle change from previous frame
        double angleChange = smoothedAngle - previousAvgElbowAngle;
        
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
        
        // Track range of motion if we're tracking a repetition
        if (repetitionInProgress) {
            maxElbowAngle = Math.max(maxElbowAngle, smoothedAngle);
            minElbowAngle = Math.min(minElbowAngle, smoothedAngle);
        }
        
        // Decrement cooldown if active
        if (cooldownFrames > 0) {
            cooldownFrames--;
        }
        
        // Process based on current state
        switch (pressState) {
            case WAITING:
                // Check if arms are in the starting position (elbows bent at shoulder level)
                if (Math.abs(smoothedAngle - START_ELBOW_ANGLE_THRESHOLD) <= ANGLE_TOLERANCE) {
                    consecutiveReadyFrames++;
                    
                    // Check if we've maintained the ready position long enough
                    if (consecutiveReadyFrames >= READY_POSITION_FRAME_THRESHOLD && !isReady) {
                        isReady = true;
                        pressState = PressState.DOWN;
                        state = ExerciseState.IN_PROGRESS;
                        movementState = "başlangıç";
                        addFeedback("Başlangıç pozisyonu doğru. Kollarınızı yukarı doğru itin.");
                    }
                } else {
                    // Reset counter if arms are not in position
                    consecutiveReadyFrames = 0;
                    addFeedback("Başlangıç pozisyonu için dirseklerinizi yaklaşık 85 derece bükün ve omuz hizasında tutun.");
                }
                break;
                
            case DOWN:
                // Count consecutive frames in down position
                if (Math.abs(smoothedAngle - START_ELBOW_ANGLE_THRESHOLD) <= ANGLE_TOLERANCE) {
                    consecutiveDownFrames++;
                    
                    // Make sure they hold the position for a minimum time
                    if (consecutiveDownFrames >= DOWN_POSITION_FRAME_THRESHOLD) {
                        // Reset up frame counter
                        consecutiveUpFrames = 0;
                    }
                } else {
                    consecutiveDownFrames = 0;
                }
                
                // Check for transition to pressing state
                if (isMovingUp && smoothedAngle > START_ELBOW_ANGLE_THRESHOLD + 10) {
                    pressState = PressState.PRESSING;
                    consecutiveReadyFrames = 0;
                    consecutiveDownFrames = 0;
                    repetitionInProgress = true;
                    formErrors = 0;
                    
                    // Reset range of motion tracking
                    maxElbowAngle = smoothedAngle;
                    minElbowAngle = smoothedAngle;
                    movementState = "kaldırıyor";
                    addFeedback("Kaldırıyorsunuz... Kollarınızı yukarı doğru itin.");
                    
                    // Check shoulder alignment
                    if (!checkShoulderAlignment(pose)) {
                        formErrors++;
                    }
                }
                break;
                
            case PRESSING:
                // Check if arms reached the up position (extended)
                if (smoothedAngle >= END_ELBOW_ANGLE_THRESHOLD - ANGLE_TOLERANCE) {
                    consecutiveUpFrames++;
                    
                    // Must maintain up position for the required frames
                    if (consecutiveUpFrames >= UP_POSITION_FRAME_THRESHOLD) {
                        pressState = PressState.UP;
                        isMovingUp = false; // Reset direction as we've reached the peak
                        movementState = "yukarıda";
                        addFeedback("Kollar yukarıda! Şimdi yavaşça başlangıç pozisyonuna geri dönün.");
                        
                        // Check arm alignment in the up position
                        if (!areArmsProperlyAligned(pose)) {
                            formErrors++;
                            addFeedback("Dikkat: Kollarınız tam olarak yukarıda değil, omuz hizasında olmalı.");
                        }
                        
                        // Check if elbow angle is too large
                        if (smoothedAngle > ELBOW_ANGLE_MAX_THRESHOLD) {
                            formErrors++;
                            addFeedback("Dikkat: Dirseklerinizi aşırı uzatmayın, sakatlanabilirsiniz.");
                        }
                    }
                } else if (isMovingDown && smoothedAngle < smoothedAngle - 15) {
                    // Arms being lowered without reaching proper height
                    consecutiveUpFrames = 0;
                    pressState = PressState.LOWERING;
                    movementState = "indiriyor";
                    addFeedback("Kollarınızı yeterince kaldırmadan indiriyorsunuz!");
                    formErrors++;
                }
                break;
                
            case UP:
                // Update the maximum angle while in up position
                maxElbowAngle = Math.max(maxElbowAngle, smoothedAngle);
                
                // Check for transition to lowering state
                if (isMovingDown && smoothedAngle < END_ELBOW_ANGLE_THRESHOLD - 15) {
                    pressState = PressState.LOWERING;
                    consecutiveUpFrames = 0;
                    movementState = "indiriyor";
                    addFeedback("İndiriyorsunuz... Kollarınızı yavaşça başlangıç pozisyonuna geri getirin.");
                }
                break;
                
            case LOWERING:
                // Update the minimum angle while in lowering position
                minElbowAngle = Math.min(minElbowAngle, smoothedAngle);
                
                // Check if arms reached the down position
                if (Math.abs(smoothedAngle - START_ELBOW_ANGLE_THRESHOLD) <= ANGLE_TOLERANCE) {
                    // Calculate if the range of motion was valid for this repetition
                    double rangeOfMotion = maxElbowAngle - minElbowAngle;
                    boolean validRangeOfMotion = rangeOfMotion >= MIN_RANGE_OF_MOTION;
                    
                    // Calculate form quality score based on detected errors and angle range
                    double angleRangeScore = calculateAngleRangeScore();
                    formQualityScore = Math.max(0, 1.0 - (formErrors * 0.15)) * angleRangeScore;
                    
                    // Determine if this repetition was correct based on quality score
                    currentRepetitionCorrect = formQualityScore >= FORM_QUALITY_THRESHOLD && validRangeOfMotion;
                    
                    // Enter cooldown to prevent double counting
                    pressState = PressState.COOLDOWN;
                    cooldownFrames = COOLDOWN_FRAMES;
                    isMovingDown = false; // Reset direction tracking
                    movementState = "tamamlandı";
                    
                    if (!firstRepetitionCompleted) {
                        firstRepetitionCompleted = true;
                        addFeedback("İlk hareket tamamlandı. Şimdi tekrarlar sayılmaya başlayacak.");
                    } else {
                        // Count this repetition
                        currentRepetitions++;
                        
                        // Record whether this repetition was correct
                        if (currentRepetitionCorrect) {
                            correctRepetitions++;
                            String message = String.format("Doğru tekrar %d/%d tamamlandı! (%.1f%% kalite, %d doğru, %d yanlış)", 
                                    currentRepetitions, targetRepetitions, formQualityScore * 100, correctRepetitions, incorrectRepetitions);
                            addFeedback(message);
                        } else {
                            incorrectRepetitions++;
                            if (!validRangeOfMotion) {
                                String feedback = String.format("Hata: Yetersiz hareket aralığı. Ölçülen: %.1f° (Minimum: %.1f° gerekli). (%d doğru, %d yanlış)",
                                    rangeOfMotion, MIN_RANGE_OF_MOTION, correctRepetitions, incorrectRepetitions);
                                addFeedback(feedback);
                            } else {
                                addFeedback(String.format("Tekrar %d/%d tamamlandı, ancak form hatalarınız var. (%.1f%% kalite, %d doğru, %d yanlış)", 
                                    currentRepetitions, targetRepetitions, formQualityScore * 100, correctRepetitions, incorrectRepetitions));
                            }
                        }
                        
                        if (currentRepetitions >= targetRepetitions) {
                            state = ExerciseState.COMPLETED;
                            addFeedback(String.format("Egzersiz tamamlandı! %d doğru, %d yanlış tekrar. (%.1f%% doğruluk)", 
                                    correctRepetitions, incorrectRepetitions, getAccuracy() * 100));
                        }
                    }
                    
                    // Reset range of motion tracking
                    repetitionInProgress = false;
                }
                break;
                
            case COOLDOWN:
                // Wait in cooldown state
                if (cooldownFrames <= 0) {
                    pressState = PressState.DOWN;
                    consecutiveReadyFrames = 0;
                    formErrors = 0;
                    
                    // Reset range tracking for next repetition
                    maxElbowAngle = 0;
                    minElbowAngle = 180;
                    
                    addFeedback("Şimdi tekrar kollarınızı yukarı kaldırın.");
                }
                break;
        }
        
        // Store current angles for next frame
        previousAvgElbowAngle = smoothedAngle;
        lastLeftElbowAngle = leftElbowAngle;
        lastRightElbowAngle = rightElbowAngle;
        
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
    
    /**
     * Calculates a score based on the range of motion.
     * 
     * @return Score between 0.0 and 1.0
     */
    private double calculateAngleRangeScore() {
        double angleRange = maxElbowAngle - minElbowAngle;
        if (angleRange < MIN_RANGE_OF_MOTION) {
            return angleRange / MIN_RANGE_OF_MOTION; // Reduce score if range is too small
        }
        return 1.0; // Full score for adequate range
    }

    @Override
    protected boolean areRequiredJointsVisible(Pose pose) {
        int[] requiredJoints = {
            Pose.LEFT_SHOULDER, Pose.LEFT_ELBOW, Pose.LEFT_WRIST,
            Pose.RIGHT_SHOULDER, Pose.RIGHT_ELBOW, Pose.RIGHT_WRIST
        };
        return pose.areJointsVisible(requiredJoints, minVisibilityThreshold);
    }
    
    /**
     * Calculates the elbow angle.
     *
     * @param pose The current pose
     * @param isLeftArm Whether to calculate for the left arm (true) or right arm (false)
     * @return The elbow angle in degrees
     */
    private double calculateElbowAngle(Pose pose, boolean isLeftArm) {
        int shoulderId = isLeftArm ? Pose.LEFT_SHOULDER : Pose.RIGHT_SHOULDER;
        int elbowId = isLeftArm ? Pose.LEFT_ELBOW : Pose.RIGHT_ELBOW;
        int wristId = isLeftArm ? Pose.LEFT_WRIST : Pose.RIGHT_WRIST;
        
        return pose.calculateAngle(shoulderId, elbowId, wristId);
    }
    
    /**
     * Checks if the shoulders are properly aligned (not hunched or uneven).
     *
     * @param pose The current pose
     * @return true if alignment is good, false otherwise
     */
    private boolean checkShoulderAlignment(Pose pose) {
        // Get shoulder and hip positions
        double leftShoulderY = pose.getJoint(Pose.LEFT_SHOULDER).getPosition().getY();
        double rightShoulderY = pose.getJoint(Pose.RIGHT_SHOULDER).getPosition().getY();
        
        // Check if shoulders are level
        if (Math.abs(leftShoulderY - rightShoulderY) > SHOULDER_ALIGNMENT_THRESHOLD) {
            addFeedback("Omuzlarınızı düz tutun. Bir omuzun diğerinden düşük olmamasına dikkat edin.");
            return false;
        }
        
        // Check if shoulders are hunched (compare to neck position)
        double neckY = pose.getJoint(Pose.NOSE).getPosition().getY();
        double avgShoulderY = (leftShoulderY + rightShoulderY) / 2.0;
        
        if (avgShoulderY < neckY - SHOULDER_ALIGNMENT_THRESHOLD) {
            addFeedback("Omuzlarınızı rahat bırakın. Kulaklarınıza doğru kaldırmayın.");
            return false;
        }
        
        return true;
    }
    
    /**
     * Checks if arms are properly aligned in the up position.
     *
     * @param pose The current pose
     * @return true if alignment is good, false otherwise
     */
    private boolean areArmsProperlyAligned(Pose pose) {
        // Get wrist and shoulder positions
        double leftWristX = pose.getJoint(Pose.LEFT_WRIST).getPosition().getX();
        double rightWristX = pose.getJoint(Pose.RIGHT_WRIST).getPosition().getX();
        double leftShoulderX = pose.getJoint(Pose.LEFT_SHOULDER).getPosition().getX();
        double rightShoulderX = pose.getJoint(Pose.RIGHT_SHOULDER).getPosition().getX();
        
        // In proper form, wrists should be roughly above shoulders
        boolean leftArmAligned = Math.abs(leftWristX - leftShoulderX) < ARM_ALIGNMENT_THRESHOLD;
        boolean rightArmAligned = Math.abs(rightWristX - rightShoulderX) < ARM_ALIGNMENT_THRESHOLD;
        
        if (!leftArmAligned || !rightArmAligned) {
            addFeedback("Kollarınızı tam olarak omuzlarınızın üzerine getirin.");
            return false;
        }
        
        return true;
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
     * Gets the current movement state as a string.
     *
     * @return The current movement state
     */
    public String getMovementState() {
        return movementState;
    }
    
    /**
     * Gets the current form quality score (0.0 - 1.0).
     *
     * @return The form quality score
     */
    public double getFormQualityScore() {
        return formQualityScore;
    }
    
    /**
     * Gets the accuracy percentage as a formatted string.
     *
     * @return The accuracy percentage
     */
    public String getAccuracyPercentage() {
        int totalReps = correctRepetitions + incorrectRepetitions;
        if (totalReps == 0) {
            return "0%";
        }
        double accuracy = (double) correctRepetitions / totalReps * 100;
        return String.format("%.1f%%", accuracy);
    }
    
    /**
     * Gets the accuracy as a decimal value.
     *
     * @return The accuracy as a decimal (0.0 to 1.0)
     */
    public double getAccuracy() {
        int totalReps = correctRepetitions + incorrectRepetitions;
        if (totalReps == 0) {
            return 0.0;
        }
        return (double) correctRepetitions / totalReps;
    }
    
    @Override
    public void reset() {
        super.reset();
        this.pressState = PressState.WAITING;
        this.isReady = false;
        this.firstRepetitionCompleted = false;
        this.consecutiveReadyFrames = 0;
        this.consecutiveUpFrames = 0;
        this.consecutiveDownFrames = 0;
        this.cooldownFrames = 0;
        this.directionConfirmationFrames = 0;
        this.isMovingUp = false;
        this.isMovingDown = false;
        this.lastLeftElbowAngle = Double.NaN;
        this.lastRightElbowAngle = Double.NaN;
        this.previousAvgElbowAngle = 0;
        this.repetitionInProgress = false;
        this.correctRepetitions = 0;
        this.incorrectRepetitions = 0;
        this.currentRepetitionCorrect = true;
        this.movementState = "hazır";
        this.latestFeedback = "Başlangıç pozisyonu için hazırlanın";
        this.formErrors = 0;
        this.maxElbowAngle = 0;
        this.minElbowAngle = 180;
        this.formQualityScore = 1.0;
        this.recentAngles.clear();
        this.angleSum = 0;
    }
} 