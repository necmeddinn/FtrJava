package com.phyvision.exercise.leg;

import com.phyvision.exercise.Exercise;
import com.phyvision.model.Pose;

/**
 * Implementation of the squat exercise.
 * This exercise tracks the angle of the knees during a squat.
 */
public class SquatExercise extends Exercise {
    private static final String NAME = "Squat";
    private static final String DESCRIPTION = "Stand with feet shoulder-width apart, then bend your knees and lower your body as if sitting in a chair.";
    private static final String BODY_PART = "Legs";
    
    // Angle thresholds for detecting the start and end of a repetition
    private static final double START_ANGLE_THRESHOLD = 160.0; // Legs nearly straight
    private static final double END_ANGLE_THRESHOLD = 90.0;    // Legs bent (90 degrees at knee)
    
    // Tolerance for angle checks
    private static final double ANGLE_TOLERANCE = 15.0;
    
    // State tracking
    private boolean inDownwardPhase;
    private double lastLeftKneeAngle;
    private double lastRightKneeAngle;
    
    /**
     * Creates a new squat exercise.
     *
     * @param targetRepetitions The target number of repetitions
     */
    public SquatExercise(int targetRepetitions) {
        super(NAME, DESCRIPTION, BODY_PART, targetRepetitions);
        this.inDownwardPhase = false;
        this.lastLeftKneeAngle = Double.NaN;
        this.lastRightKneeAngle = Double.NaN;
    }
    
    /**
     * Creates a new squat exercise with default parameters.
     */
    public SquatExercise() {
        this(10); // Default: 10 reps
    }

    @Override
    public boolean processPose(Pose pose) {
        // Check if required joints are visible
        if (!areRequiredJointsVisible(pose)) {
            addFeedback("Cannot see required joints. Please ensure your full legs are visible.");
            return false;
        }
        
        // Calculate knee angles
        double leftKneeAngle = calculateKneeAngle(pose, true);
        double rightKneeAngle = calculateKneeAngle(pose, false);
        
        if (Double.isNaN(leftKneeAngle) || Double.isNaN(rightKneeAngle)) {
            return false;
        }
        
        // Use the average of both knee angles for better accuracy
        double avgKneeAngle = (leftKneeAngle + rightKneeAngle) / 2.0;
        
        // Update state based on the current exercise state
        switch (state) {
            case NOT_STARTED:
                // Check if the legs are in the starting position (extended)
                if (avgKneeAngle >= START_ANGLE_THRESHOLD - ANGLE_TOLERANCE) {
                    state = ExerciseState.IN_PROGRESS;
                    inDownwardPhase = true;
                    addFeedback("Starting exercise. Bend your knees to perform a squat.");
                }
                break;
                
            case IN_PROGRESS:
                // Track the repetition phases
                if (inDownwardPhase) {
                    // Check if the knees are sufficiently bent
                    if (avgKneeAngle <= END_ANGLE_THRESHOLD + ANGLE_TOLERANCE) {
                        inDownwardPhase = false;
                        addFeedback("Good! Now slowly straighten your legs to return to the starting position.");
                    } else if (avgKneeAngle > lastLeftKneeAngle && !Double.isNaN(lastLeftKneeAngle)) {
                        // Legs are moving in the wrong direction during downward phase
                        addFeedback("Keep bending your knees. Don't straighten yet.");
                    }
                } else {
                    // Check if the legs are back to the extended position
                    if (avgKneeAngle >= START_ANGLE_THRESHOLD - ANGLE_TOLERANCE) {
                        inDownwardPhase = true;
                        currentRepetitions++;
                        
                        if (currentRepetitions >= targetRepetitions) {
                            state = ExerciseState.COMPLETED;
                            addFeedback("Exercise completed! Great job!");
                        } else {
                            addFeedback(String.format("Repetition %d/%d completed. Continue bending your knees.", 
                                    currentRepetitions, targetRepetitions));
                        }
                    } else if (avgKneeAngle < lastLeftKneeAngle && !Double.isNaN(lastLeftKneeAngle)) {
                        // Legs are moving in the wrong direction during upward phase
                        addFeedback("Keep straightening your legs. Don't bend again yet.");
                    }
                }
                
                // Check if knees are aligned properly
                checkKneeAlignment(pose);
                break;
                
            case COMPLETED:
            case FAILED:
                // No processing needed
                return false;
        }
        
        lastLeftKneeAngle = leftKneeAngle;
        lastRightKneeAngle = rightKneeAngle;
        return true;
    }

    @Override
    protected boolean areRequiredJointsVisible(Pose pose) {
        int[] requiredJoints = {
            Pose.LEFT_HIP, Pose.LEFT_KNEE, Pose.LEFT_ANKLE,
            Pose.RIGHT_HIP, Pose.RIGHT_KNEE, Pose.RIGHT_ANKLE
        };
        return pose.areJointsVisible(requiredJoints, minVisibilityThreshold);
    }
    
    /**
     * Calculates the knee angle.
     *
     * @param pose The current pose
     * @param isLeftLeg Whether to calculate for the left leg (true) or right leg (false)
     * @return The knee angle in degrees
     */
    private double calculateKneeAngle(Pose pose, boolean isLeftLeg) {
        int hipId = isLeftLeg ? Pose.LEFT_HIP : Pose.RIGHT_HIP;
        int kneeId = isLeftLeg ? Pose.LEFT_KNEE : Pose.RIGHT_KNEE;
        int ankleId = isLeftLeg ? Pose.LEFT_ANKLE : Pose.RIGHT_ANKLE;
        
        return pose.calculateAngle(hipId, kneeId, ankleId);
    }
    
    /**
     * Checks if the knees are properly aligned (not going too far inward or outward).
     *
     * @param pose The current pose
     */
    private void checkKneeAlignment(Pose pose) {
        // Get hip, knee, and ankle positions
        double leftHipX = pose.getJoint(Pose.LEFT_HIP).getPosition().getX();
        double leftKneeX = pose.getJoint(Pose.LEFT_KNEE).getPosition().getX();
        double leftAnkleX = pose.getJoint(Pose.LEFT_ANKLE).getPosition().getX();
        
        double rightHipX = pose.getJoint(Pose.RIGHT_HIP).getPosition().getX();
        double rightKneeX = pose.getJoint(Pose.RIGHT_KNEE).getPosition().getX();
        double rightAnkleX = pose.getJoint(Pose.RIGHT_ANKLE).getPosition().getX();
        
        // Check if knees are too far inward (knee X position closer to center than ankle)
        if (leftKneeX > leftAnkleX + 0.05) {
            addFeedback("Keep your left knee aligned with your ankle. Don't let it collapse inward.");
        }
        
        if (rightKneeX < rightAnkleX - 0.05) {
            addFeedback("Keep your right knee aligned with your ankle. Don't let it collapse inward.");
        }
        
        // Check if knees are too far outward
        if (leftKneeX < leftAnkleX - 0.05) {
            addFeedback("Keep your left knee aligned with your ankle. Don't push it too far outward.");
        }
        
        if (rightKneeX > rightAnkleX + 0.05) {
            addFeedback("Keep your right knee aligned with your ankle. Don't push it too far outward.");
        }
    }
} 