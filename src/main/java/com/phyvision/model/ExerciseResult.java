package com.phyvision.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Represents the result of an exercise session.
 */
public class ExerciseResult {
    private final User user;
    private final String exerciseType;
    private final String date;
    private final int repetitions;
    private final int correctRepetitions;
    private final double accuracy;
    
    /**
     * Creates a new exercise result.
     *
     * @param user The user who performed the exercise.
     * @param exerciseType The type of exercise.
     * @param date The date when the exercise was performed.
     * @param repetitions The number of repetitions.
     * @param correctRepetitions The number of correct repetitions.
     * @param accuracy The accuracy of the exercise.
     */
    public ExerciseResult(User user, String exerciseType, String date, int repetitions, int correctRepetitions, double accuracy) {
        this.user = user;
        this.exerciseType = exerciseType;
        this.date = date;
        this.repetitions = repetitions;
        this.correctRepetitions = correctRepetitions;
        this.accuracy = accuracy;
    }
    
    /**
     * Creates a new exercise result with the current date.
     *
     * @param user The user who performed the exercise.
     * @param exerciseType The type of exercise.
     * @param repetitions The number of repetitions.
     * @param correctRepetitions The number of correct repetitions.
     */
    public ExerciseResult(User user, String exerciseType, int repetitions, int correctRepetitions) {
        this(
            user, 
            exerciseType, 
            LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
            repetitions,
            correctRepetitions,
            repetitions > 0 ? (double) correctRepetitions / repetitions : 0
        );
    }
    
    /**
     * Gets the user who performed the exercise.
     *
     * @return The user.
     */
    public User getUser() {
        return user;
    }
    
    /**
     * Gets the type of exercise.
     *
     * @return The exercise type.
     */
    public String getExerciseType() {
        return exerciseType;
    }
    
    /**
     * Gets the date when the exercise was performed.
     *
     * @return The date.
     */
    public String getDate() {
        return date;
    }
    
    /**
     * Gets the number of repetitions.
     *
     * @return The number of repetitions.
     */
    public int getRepetitions() {
        return repetitions;
    }
    
    /**
     * Gets the number of correct repetitions.
     *
     * @return The number of correct repetitions.
     */
    public int getCorrectRepetitions() {
        return correctRepetitions;
    }
    
    /**
     * Gets the accuracy of the exercise.
     *
     * @return The accuracy.
     */
    public double getAccuracy() {
        return accuracy;
    }
    
    /**
     * Gets a formatted representation of the accuracy.
     *
     * @return The formatted accuracy.
     */
    public String getFormattedAccuracy() {
        return String.format("%.1f%%", accuracy * 100);
    }
    
    /**
     * Gets a user-friendly name for the exercise type.
     *
     * @return The user-friendly name.
     */
    public String getExerciseTypeName() {
        switch (exerciseType) {
            case "squat":
                return "Squat";
            case "neck_flexion_extension":
                return "Neck Flexion Extension";
            case "shoulder_region":
                return "Shoulder Region";
            case "arm_raise_lateral_front":
                return "Arm Raise Lateral Front";
            case "thoracic_extension":
                return "Thoracic Extension";
            case "lumbar_side_bending_flexion":
                return "Lumbar Side Bending Flexion";
            case "hip_abduction":
                return "Hip Abduction";
            case "knee_flexion_extension":
                return "Knee Flexion Extension";
            case "leg_raise_straight_leg_raise":
                return "Leg Raise Straight Leg Raise";
            case "abdominal_crunches":
                return "Abdominal Crunches";
            default:
                return exerciseType;
        }
    }
    
    @Override
    public String toString() {
        return String.format(
            "%s - %s: %d/%d repetitions (%s)",
            date,
            getExerciseTypeName(),
            correctRepetitions,
            repetitions,
            getFormattedAccuracy()
        );
    }
} 