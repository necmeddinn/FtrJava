package com.phyvision.exercise.arm;

import com.phyvision.exercise.AngleTrackingExercise;
import com.phyvision.model.Joint;
import com.phyvision.model.Pose;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Optimized bicep curl exercise implementation tracking both arms simultaneously.
 */
public class BicepCurlExercise extends AngleTrackingExercise {
    // Angle thresholds for detecting phases of the exercise
    private static final double MIN_ELBOW_ANGLE = 55.0; // Maximum bent position (less than 55°)
    private static final double MAX_ELBOW_ANGLE = 165.0; // Straight arm position (greater than 165°)
    private static final double MAX_SYNC_DIFFERENCE = 15.0; // Maximum allowed angle difference between arms
    
    // Movement thresholds
    private static final double MIN_ANGLE_CHANGE = 3.0; // Minimum change to detect movement
    private static final double MIN_RANGE_OF_MOTION = 95.0; // Minimum required range of motion
    
    // Frame counting thresholds
    private static final int READY_POSITION_FRAME_THRESHOLD = 30; // Frames needed for ready position
    private static final int UP_POSITION_FRAME_THRESHOLD = 5; // Frames needed in up position
    private static final int DOWN_POSITION_FRAME_THRESHOLD = 5; // Frames needed in down position
    private static final int ANGLE_HISTORY_SIZE = 5; // Number of frames to average for angle smoothing
    private static final int COOLDOWN_FRAMES = 10; // Frames to wait before counting new repetition
    
    // State tracking
    private enum CurlState {
        WAITING,    // Waiting for ready position
        DOWN,       // Arms are straight
        CURLING,    // Moving from straight to bent
        UP,         // Arms are bent
        EXTENDING,  // Moving from bent to straight
        COOLDOWN    // Cooldown period between repetitions
    }
    
    // Current state
    private CurlState curlState = CurlState.WAITING;
    
    // Frame counters
    private int consecutiveReadyFrames = 0; // Consecutive frames in ready position
    private int consecutiveUpFrames = 0; // Consecutive frames in up position
    private int consecutiveDownFrames = 0; // Consecutive frames in down position
    private int cooldownFrames = 0; // Frames in cooldown
    private boolean isReady = false; // Whether the ready position has been maintained long enough
    private boolean firstRepetitionCompleted = false; // Whether the first complete movement has been detected
    
    // Angle tracking
    private double previousLeftElbowAngle = 0;
    private double previousRightElbowAngle = 0;
    
    // Range of motion tracking for each repetition
    private double minLeftElbowAngle = Double.MAX_VALUE;
    private double minRightElbowAngle = Double.MAX_VALUE;
    private double maxLeftElbowAngle = 0;
    private double maxRightElbowAngle = 0;
    
    // Movement direction tracking
    private boolean isMovingUp = false;
    private boolean isMovingDown = false;
    private int directionConfirmationFrames = 0;
    
    // Smoothing queues
    private Queue<Double> recentLeftAngles = new LinkedList<>();
    private Queue<Double> recentRightAngles = new LinkedList<>();
    private double leftAngleSum = 0;
    private double rightAngleSum = 0;
    
    // Repetition tracking
    private int correctRepetitions = 0;
    private int incorrectRepetitions = 0;
    
    /**
     * Creates a new bicep curl exercise.
     *
     * @param targetRepetitions The target number of repetitions
     */
    public BicepCurlExercise(int targetRepetitions) {
        super(
            "Biceps Curl",
            "Kollarınızı düz pozisyonda tutun ve eş zamanlı olarak dirseklerinizi bükerek ağırlığı omzunuza doğru kaldırın. Sonra yavaşça başlangıç pozisyonuna dönün.",
            "Kollar",
            targetRepetitions
        );
        
        // Set target angles
        setTargetAngleRange("LeftElbow", MIN_ELBOW_ANGLE, MAX_ELBOW_ANGLE);
        setTargetAngleRange("RightElbow", MIN_ELBOW_ANGLE, MAX_ELBOW_ANGLE);
    }

    @Override
    public boolean processPose(Pose pose) {
        if (pose == null || !areRequiredJointsVisible(pose)) {
            addFeedback("Vücut pozisyonu tespit edilemiyor. Lütfen kameraya dönük durun.");
            return false;
        }
        
        // Calculate elbow angles
        double leftElbowAngle = calculateElbowAngle(pose, false);
        double rightElbowAngle = calculateElbowAngle(pose, true);
        
        if (Double.isNaN(leftElbowAngle) || Double.isNaN(rightElbowAngle)) {
            addFeedback("Kollarınız tam olarak görünmüyor. Lütfen kameraya dönük durun.");
            return false;
        }
        
        // Apply angle smoothing
        updateAngleHistory(leftElbowAngle, rightElbowAngle);
        leftElbowAngle = getSmoothedLeftAngle();
        rightElbowAngle = getSmoothedRightAngle();
        
        // Update the angles in the parent class
        updateAngle("LeftElbow", leftElbowAngle);
        updateAngle("RightElbow", rightElbowAngle);
        
        // Check if arms are in sync
        boolean armsInSync = Math.abs(leftElbowAngle - rightElbowAngle) <= MAX_SYNC_DIFFERENCE;
        
        // Calculate angle changes
        double leftAngleChange = leftElbowAngle - previousLeftElbowAngle;
        double rightAngleChange = rightElbowAngle - previousRightElbowAngle;
        
        // Determine movement direction with confirmation logic
        boolean currentlyMovingUp = leftAngleChange < -MIN_ANGLE_CHANGE && rightAngleChange < -MIN_ANGLE_CHANGE;
        boolean currentlyMovingDown = leftAngleChange > MIN_ANGLE_CHANGE && rightAngleChange > MIN_ANGLE_CHANGE;
        
        if (currentlyMovingUp && !isMovingUp && !isMovingDown) {
            directionConfirmationFrames++;
            if (directionConfirmationFrames >= 3) {
                isMovingUp = true;
                isMovingDown = false;
                directionConfirmationFrames = 0;
            }
        } else if (currentlyMovingDown && !isMovingDown && !isMovingUp) {
            directionConfirmationFrames++;
            if (directionConfirmationFrames >= 3) {
                isMovingDown = true;
                isMovingUp = false;
                directionConfirmationFrames = 0;
            }
        } else if (!currentlyMovingUp && !currentlyMovingDown) {
            directionConfirmationFrames = 0;
        }
        
        // Track range of motion
        if (curlState == CurlState.CURLING || curlState == CurlState.UP || curlState == CurlState.EXTENDING) {
            minLeftElbowAngle = Math.min(minLeftElbowAngle, leftElbowAngle);
            minRightElbowAngle = Math.min(minRightElbowAngle, rightElbowAngle);
            maxLeftElbowAngle = Math.max(maxLeftElbowAngle, leftElbowAngle);
            maxRightElbowAngle = Math.max(maxRightElbowAngle, rightElbowAngle);
        }
        
        // Process based on current state
        switch (curlState) {
            case WAITING:
                // Both arms in start position (straight)
                if (leftElbowAngle > MAX_ELBOW_ANGLE && rightElbowAngle > MAX_ELBOW_ANGLE && armsInSync) {
                    consecutiveReadyFrames++;
                    
                    // Check if we've maintained the ready position long enough
                    if (consecutiveReadyFrames >= READY_POSITION_FRAME_THRESHOLD && !isReady) {
                        isReady = true;
                        curlState = CurlState.DOWN;
                        state = ExerciseState.IN_PROGRESS;
                        addFeedback("Hazır pozisyonu tespit edildi. Şimdi her iki kolunuzu da yukarı doğru bükün.");
                    }
                } else {
                    // Reset counter if arms are not in position
                    consecutiveReadyFrames = 0;
                    
                    if (!armsInSync) {
                        addFeedback("Lütfen her iki kolunuzu da aynı pozisyonda tutun.");
                    } else {
                        addFeedback("Başlamak için her iki kolunuzu da düz (açık) pozisyonda tutun.");
                    }
                }
                break;
                
            case DOWN:
                // Record the maximum angles in down position
                maxLeftElbowAngle = Math.max(maxLeftElbowAngle, leftElbowAngle);
                maxRightElbowAngle = Math.max(maxRightElbowAngle, rightElbowAngle);
                
                // Count consecutive frames in down position
                if (leftElbowAngle > MAX_ELBOW_ANGLE && rightElbowAngle > MAX_ELBOW_ANGLE && armsInSync) {
                    consecutiveDownFrames++;
                    
                    // Make sure they hold the position for a minimum time
                    if (consecutiveDownFrames >= DOWN_POSITION_FRAME_THRESHOLD) {
                        // Reset up frame counter
                        consecutiveUpFrames = 0;
                    }
                } else {
                    consecutiveDownFrames = 0;
                }
                
                // Both arms straight, check if starting to curl
                if (isMovingUp && armsInSync && 
                    leftElbowAngle < MAX_ELBOW_ANGLE - 10 && rightElbowAngle < MAX_ELBOW_ANGLE - 10) {
                    curlState = CurlState.CURLING;
                    // Reset range tracking
                    minLeftElbowAngle = leftElbowAngle;
                    minRightElbowAngle = rightElbowAngle;
                    maxLeftElbowAngle = leftElbowAngle;
                    maxRightElbowAngle = rightElbowAngle;
                    addFeedback("Kolları büküyorsunuz. Devam edin!");
                } else if (!armsInSync) {
                    addFeedback("Her iki kolu da aynı anda bükmeniz gerekiyor.");
                }
                break;
                
            case CURLING:
                // Check if arms reached the up position (bent)
                if (leftElbowAngle < MIN_ELBOW_ANGLE && rightElbowAngle < MIN_ELBOW_ANGLE && armsInSync) {
                    consecutiveUpFrames++;
                    
                    if (consecutiveUpFrames >= UP_POSITION_FRAME_THRESHOLD) {
                        curlState = CurlState.UP;
                        addFeedback("Kollar yukarıda! Şimdi yavaşça kollarınızı düzleştirin.");
                        isMovingUp = false;
                    }
                } else {
                    consecutiveUpFrames = 0;
                    
                    if (!armsInSync) {
                        addFeedback("Kollarınızı senkronize şekilde bükün.");
                    }
                }
                
                // Handle case when user doesn't bend enough
                if (isMovingDown && 
                    (leftElbowAngle > MIN_ELBOW_ANGLE + 15 || rightElbowAngle > MIN_ELBOW_ANGLE + 15)) {
                    curlState = CurlState.EXTENDING;
                    addFeedback("Kolları tam olarak bükmediniz! Lütfen dirseklerinizi tamamen bükün.");
                }
                break;
                
            case UP:
                // Record the minimum angles in up position
                minLeftElbowAngle = Math.min(minLeftElbowAngle, leftElbowAngle);
                minRightElbowAngle = Math.min(minRightElbowAngle, rightElbowAngle);
                
                // Both arms bent, check if starting to extend
                if (isMovingDown && armsInSync && 
                    leftElbowAngle > MIN_ELBOW_ANGLE + 15 && rightElbowAngle > MIN_ELBOW_ANGLE + 15) {
                    curlState = CurlState.EXTENDING;
                    addFeedback("Kolları düzleştiriyorsunuz. Devam edin!");
                    isMovingDown = false;
                } else if (!armsInSync) {
                    addFeedback("Her iki kolu da aynı anda indirmeniz gerekiyor.");
                }
                break;
                
            case EXTENDING:
                // Check if arms reached the down position (straight)
                if (leftElbowAngle > MAX_ELBOW_ANGLE && rightElbowAngle > MAX_ELBOW_ANGLE && armsInSync) {
                    // Calculate if range of motion was valid
                    double leftRangeOfMotion = maxLeftElbowAngle - minLeftElbowAngle;
                    double rightRangeOfMotion = maxRightElbowAngle - minRightElbowAngle;
                    boolean validLeftRange = leftRangeOfMotion >= MIN_RANGE_OF_MOTION;
                    boolean validRightRange = rightRangeOfMotion >= MIN_RANGE_OF_MOTION;
                    boolean validRangeOfMotion = validLeftRange && validRightRange;
                    
                    if (validRangeOfMotion) {
                        // This is a completed repetition
                        if (!firstRepetitionCompleted) {
                            firstRepetitionCompleted = true;
                            addFeedback("İlk hareket tamamlandı. Şimdi tekrarlar sayılmaya başlayacak.");
                        } else {
                            // Count this repetition
                            currentRepetitions++;
                            correctRepetitions++;
                            
                            String message = String.format("Doğru tekrar %d/%d tamamlandı! (%d doğru, %d yanlış)", 
                                    currentRepetitions, targetRepetitions, correctRepetitions, incorrectRepetitions);
                            addFeedback(message);
                            
                            if (currentRepetitions >= targetRepetitions) {
                                state = ExerciseState.COMPLETED;
                                addFeedback(String.format("Egzersiz tamamlandı! %d doğru, %d yanlış tekrar.", 
                                        correctRepetitions, incorrectRepetitions));
                            } else {
                                addFeedback("Şimdi tekrar kollarınızı bükün.");
                            }
                        }
                    } else {
                        // Count as incorrect repetition if the form was bad
                        if (firstRepetitionCompleted) {
                            incorrectRepetitions++;
                            
                            String feedback = String.format("Hata: Yeterli hareket açısı yok. Sol: %.1f°, Sağ: %.1f° (Minimum %.1f° gerekli). (%d doğru, %d yanlış)", 
                                leftRangeOfMotion, rightRangeOfMotion, MIN_RANGE_OF_MOTION, correctRepetitions, incorrectRepetitions);
                            addFeedback(feedback);
                        }
                    }
                    
                    // Enter cooldown state to prevent double counting
                    cooldownFrames = 0;
                    curlState = CurlState.COOLDOWN;
                }
                break;
                
            case COOLDOWN:
                // Wait for cooldown period before allowing new repetitions
                cooldownFrames++;
                
                if (cooldownFrames >= COOLDOWN_FRAMES) {
                    curlState = CurlState.DOWN;
                    
                    // Reset movement tracking
                    isMovingUp = false;
                    isMovingDown = false;
                    
                    // Reset range tracking for next repetition
                    minLeftElbowAngle = Double.MAX_VALUE;
                    minRightElbowAngle = Double.MAX_VALUE;
                    maxLeftElbowAngle = 0;
                    maxRightElbowAngle = 0;
                }
                break;
        }
        
        // Store current angles for next frame
        previousLeftElbowAngle = leftElbowAngle;
        previousRightElbowAngle = rightElbowAngle;
        
        return true;
    }
    
    /**
     * Updates the angle history queues for smoothing.
     * 
     * @param leftAngle The new left elbow angle
     * @param rightAngle The new right elbow angle
     */
    private void updateAngleHistory(double leftAngle, double rightAngle) {
        // Add new angles to history
        recentLeftAngles.add(leftAngle);
        recentRightAngles.add(rightAngle);
        leftAngleSum += leftAngle;
        rightAngleSum += rightAngle;
        
        // Remove oldest angles if we've reached capacity
        if (recentLeftAngles.size() > ANGLE_HISTORY_SIZE) {
            leftAngleSum -= recentLeftAngles.remove();
            rightAngleSum -= recentRightAngles.remove();
        }
    }
    
    /**
     * Gets the smoothed left elbow angle by averaging recent angles.
     * 
     * @return The smoothed angle
     */
    private double getSmoothedLeftAngle() {
        if (recentLeftAngles.isEmpty()) {
            return 0;
        }
        return leftAngleSum / recentLeftAngles.size();
    }
    
    /**
     * Gets the smoothed right elbow angle by averaging recent angles.
     * 
     * @return The smoothed angle
     */
    private double getSmoothedRightAngle() {
        if (recentRightAngles.isEmpty()) {
            return 0;
        }
        return rightAngleSum / recentRightAngles.size();
    }
    
    /**
     * Calculates the elbow angle for the specified arm.
     * 
     * @param pose The pose to analyze
     * @param isRight Whether to calculate for right arm
     * @return The elbow angle in degrees
     */
    private double calculateElbowAngle(Pose pose, boolean isRight) {
        int shoulderJointId = isRight ? Pose.RIGHT_SHOULDER : Pose.LEFT_SHOULDER;
        int elbowJointId = isRight ? Pose.RIGHT_ELBOW : Pose.LEFT_ELBOW;
        int wristJointId = isRight ? Pose.RIGHT_WRIST : Pose.LEFT_WRIST;
        
        Joint shoulder = pose.getJoint(shoulderJointId);
        Joint elbow = pose.getJoint(elbowJointId);
        Joint wrist = pose.getJoint(wristJointId);
        
        if (shoulder == null || elbow == null || wrist == null ||
            shoulder.getVisibility() < minVisibilityThreshold ||
            elbow.getVisibility() < minVisibilityThreshold ||
            wrist.getVisibility() < minVisibilityThreshold) {
            return Double.NaN;
        }
        
        return calculateAngle(shoulder, elbow, wrist);
    }

    @Override
    protected boolean areRequiredJointsVisible(Pose pose) {
        if (pose == null) {
            return false;
        }
        
        int[] requiredJoints = {
            Pose.LEFT_SHOULDER, Pose.LEFT_ELBOW, Pose.LEFT_WRIST,
            Pose.RIGHT_SHOULDER, Pose.RIGHT_ELBOW, Pose.RIGHT_WRIST
        };
        
        for (int jointId : requiredJoints) {
            Joint joint = pose.getJoint(jointId);
            if (joint == null || joint.getVisibility() < minVisibilityThreshold) {
                return false;
            }
        }
        
        return true;
    }

    @Override
    protected void updateAngles(Pose pose) {
        // This is now handled in the processPose method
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
        this.curlState = CurlState.WAITING;
        this.isReady = false;
        this.firstRepetitionCompleted = false;
        this.correctRepetitions = 0;
        this.incorrectRepetitions = 0;
        this.consecutiveReadyFrames = 0;
        this.consecutiveUpFrames = 0;
        this.consecutiveDownFrames = 0;
        this.cooldownFrames = 0;
        this.previousLeftElbowAngle = 0;
        this.previousRightElbowAngle = 0;
        this.minLeftElbowAngle = Double.MAX_VALUE;
        this.minRightElbowAngle = Double.MAX_VALUE;
        this.maxLeftElbowAngle = 0;
        this.maxRightElbowAngle = 0;
        this.recentLeftAngles.clear();
        this.recentRightAngles.clear();
        this.leftAngleSum = 0;
        this.rightAngleSum = 0;
        this.isMovingUp = false;
        this.isMovingDown = false;
        this.directionConfirmationFrames = 0;
    }
} 