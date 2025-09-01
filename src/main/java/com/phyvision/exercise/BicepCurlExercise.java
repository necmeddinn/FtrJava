package com.phyvision.exercise;

import com.phyvision.model.Joint;
import com.phyvision.model.Pose;

/**
 * Exercise implementation for bicep curls.
 */
public class BicepCurlExercise extends AngleTrackingExercise {
    private static final String ELBOW_ANGLE = "ElbowAngle";
    private static final double MIN_ELBOW_ANGLE = 60.0;  // More bent
    private static final double MAX_ELBOW_ANGLE = 160.0; // More straight
    
    private boolean isUp = false;   // Arm is bent
    private boolean isDown = true;  // Arm is straight
    
    /**
     * Creates a new bicep curl exercise.
     *
     * @param targetRepetitions The target number of repetitions
     */
    public BicepCurlExercise(int targetRepetitions) {
        super("Biceps Curl", targetRepetitions);
        setTargetAngleRange(ELBOW_ANGLE, MIN_ELBOW_ANGLE, MAX_ELBOW_ANGLE);
        setLatestFeedback("Kolunuzu dik tutun ve dirseğinizi bükün");
    }
    
    @Override
    public boolean processPose(Pose pose) {
        if (pose == null) {
            return false;
        }
        
        if (!areRequiredJointsVisible(pose)) {
            setLatestFeedback("Lütfen tüm kolunuzun kamera tarafından görülebildiğinden emin olun");
            return false;
        }
        
        // Update the angles based on the pose
        updateAngles(pose);
        
        // Get the current elbow angle
        Double elbowAngle = currentAngles.get(ELBOW_ANGLE);
        if (elbowAngle == null) {
            return false;
        }
        
        // Track state and count repetitions
        boolean updated = false;
        
        if (state == ExerciseState.NOT_STARTED) {
            state = ExerciseState.IN_PROGRESS;
            setLatestFeedback("Dirseğinizi bükün");
            updated = true;
        }
        
        if (elbowAngle <= MIN_ELBOW_ANGLE + 10 && !isUp) {
            isUp = true;
            isDown = false;
            setLatestFeedback("Çok iyi! Şimdi yavaşça kolunuzu uzatın");
            updated = true;
        } else if (elbowAngle >= MAX_ELBOW_ANGLE - 10 && !isDown) {
            isDown = true;
            isUp = false;
            currentRepetitions++;
            
            if (currentRepetitions >= targetRepetitions) {
                state = ExerciseState.COMPLETED;
                setLatestFeedback("Tebrikler! Egzersizi tamamladınız.");
            } else {
                setLatestFeedback("Tekrar " + currentRepetitions + "/" + targetRepetitions + 
                        ". Dirseğinizi tekrar bükün");
            }
            
            updated = true;
        }
        
        // Provide form feedback
        if (elbowAngle > 0 && isUp && elbowAngle > MIN_ELBOW_ANGLE + 20) {
            setLatestFeedback("Dirseğinizi daha fazla bükün");
            updated = true;
        } else if (elbowAngle > 0 && isDown && elbowAngle < MAX_ELBOW_ANGLE - 20) {
            setLatestFeedback("Kolunuzu tamamen uzatın");
            updated = true;
        }
        
        return updated;
    }
    
    @Override
    protected void updateAngles(Pose pose) {
        // Calculate elbow angle
        Joint shoulder = pose.getJoint(Pose.RIGHT_SHOULDER);
        Joint elbow = pose.getJoint(Pose.RIGHT_ELBOW);
        Joint wrist = pose.getJoint(Pose.RIGHT_WRIST);
        
        double elbowAngle = calculateAngle(shoulder, elbow, wrist);
        updateAngle(ELBOW_ANGLE, elbowAngle);
    }
    
    @Override
    protected boolean areRequiredJointsVisible(Pose pose) {
        if (pose == null) {
            return false;
        }
        
        Joint shoulder = pose.getJoint(Pose.RIGHT_SHOULDER);
        Joint elbow = pose.getJoint(Pose.RIGHT_ELBOW);
        Joint wrist = pose.getJoint(Pose.RIGHT_WRIST);
        
        return shoulder != null && elbow != null && wrist != null &&
                shoulder.getVisibility() >= 0.5 &&
                elbow.getVisibility() >= 0.5 &&
                wrist.getVisibility() >= 0.5;
    }
    
    @Override
    public void reset() {
        super.reset();
        isUp = false;
        isDown = true;
        setLatestFeedback("Kolunuzu dik tutun ve dirseğinizi bükün");
    }
} 