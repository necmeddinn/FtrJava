package com.phyvision.exercise;

import com.phyvision.model.Joint;
import com.phyvision.model.Pose;
import com.phyvision.model.Position2D;

import java.util.HashMap;
import java.util.Map;

/**
 * Base class for exercises that track joint angles.
 */
public abstract class AngleTrackingExercise extends Exercise {
    protected Map<String, Double> currentAngles;
    protected Map<String, Double> targetMinAngles;
    protected Map<String, Double> targetMaxAngles;
    protected double angleTolerance;
    
    /**
     * Creates a new angle tracking exercise.
     *
     * @param name The exercise name
     * @param description A description of the exercise
     * @param bodyPart The main body part targeted by the exercise
     * @param targetRepetitions The target number of repetitions
     */
    public AngleTrackingExercise(String name, String description, String bodyPart, int targetRepetitions) {
        super(name, description, bodyPart, targetRepetitions);
        this.currentAngles = new HashMap<>();
        this.targetMinAngles = new HashMap<>();
        this.targetMaxAngles = new HashMap<>();
        this.angleTolerance = 10.0; // Default tolerance in degrees
    }
    
    /**
     * Alternate constructor with just name and target repetitions.
     *
     * @param name The exercise name
     * @param targetRepetitions The target number of repetitions
     */
    public AngleTrackingExercise(String name, int targetRepetitions) {
        this(name, "", "", targetRepetitions);
    }
    
    /**
     * Calculates the angle between three joints.
     *
     * @param a The first joint
     * @param b The middle joint (vertex)
     * @param c The third joint
     * @return The angle in degrees, or -1 if any of the joints is null or not visible
     */
    protected double calculateAngle(Joint a, Joint b, Joint c) {
        if (a == null || b == null || c == null || 
                a.getVisibility() < 0.5 || b.getVisibility() < 0.5 || c.getVisibility() < 0.5) {
            return -1;
        }
        
        Position2D posA = a.getPosition();
        Position2D posB = b.getPosition();
        Position2D posC = c.getPosition();
        
        // Calculate vectors
        double vectorABx = posA.getX() - posB.getX();
        double vectorABy = posA.getY() - posB.getY();
        double vectorCBx = posC.getX() - posB.getX();
        double vectorCBy = posC.getY() - posB.getY();
        
        // Calculate dot product
        double dotProduct = vectorABx * vectorCBx + vectorABy * vectorCBy;
        
        // Calculate magnitudes
        double magnitudeAB = Math.sqrt(vectorABx * vectorABx + vectorABy * vectorABy);
        double magnitudeCB = Math.sqrt(vectorCBx * vectorCBx + vectorCBy * vectorCBy);
        
        // Calculate angle using dot product formula
        double cosAngle = dotProduct / (magnitudeAB * magnitudeCB);
        
        // Clamp cosAngle to [-1, 1] to avoid numerical errors
        cosAngle = Math.max(-1.0, Math.min(1.0, cosAngle));
        
        // Convert to degrees
        double angleDegrees = Math.toDegrees(Math.acos(cosAngle));
        
        return angleDegrees;
    }
    
    /**
     * Checks if an angle is within the target range.
     *
     * @param angleName The name of the angle
     * @param angle The angle to check
     * @return true if the angle is within the target range, false otherwise
     */
    protected boolean isAngleInTargetRange(String angleName, double angle) {
        if (!targetMinAngles.containsKey(angleName) || !targetMaxAngles.containsKey(angleName)) {
            return false;
        }
        
        double minAngle = targetMinAngles.get(angleName);
        double maxAngle = targetMaxAngles.get(angleName);
        
        return angle >= (minAngle - angleTolerance) && angle <= (maxAngle + angleTolerance);
    }
    
    /**
     * Compatibility method for old implementations.
     *
     * @param angleName The name of the angle
     * @param targetAngle The target angle
     * @param tolerance The tolerance
     */
    protected void setTargetAngle(String angleName, double targetAngle, double tolerance) {
        double minAngle = targetAngle - tolerance;
        double maxAngle = targetAngle + tolerance;
        setTargetAngleRange(angleName, minAngle, maxAngle);
    }
    
    /**
     * Gets the current angles.
     *
     * @return The current angles
     */
    public Map<String, Double> getCurrentAngles() {
        return currentAngles;
    }
    
    /**
     * Gets the target minimum angles.
     *
     * @return The target minimum angles
     */
    public Map<String, Double> getTargetMinAngles() {
        return targetMinAngles;
    }
    
    /**
     * Gets the target maximum angles.
     *
     * @return The target maximum angles
     */
    public Map<String, Double> getTargetMaxAngles() {
        return targetMaxAngles;
    }
    
    /**
     * Sets a target angle range.
     *
     * @param angleName The name of the angle
     * @param minAngle The minimum target angle
     * @param maxAngle The maximum target angle
     */
    protected void setTargetAngleRange(String angleName, double minAngle, double maxAngle) {
        targetMinAngles.put(angleName, minAngle);
        targetMaxAngles.put(angleName, maxAngle);
    }
    
    /**
     * Updates the current angle.
     *
     * @param angleName The name of the angle
     * @param angle The angle to set
     */
    protected void updateAngle(String angleName, double angle) {
        currentAngles.put(angleName, angle);
    }
    
    /**
     * Updates the angles based on the pose.
     *
     * @param pose The pose to analyze
     */
    protected abstract void updateAngles(Pose pose);
    
    @Override
    public void reset() {
        super.reset();
        currentAngles.clear();
    }
} 