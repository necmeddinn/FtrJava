package com.phyvision.exercise;

import com.phyvision.model.Pose;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for exercises.
 */
public abstract class Exercise {
    /**
     * Exercise state enum.
     */
    public enum ExerciseState {
        NOT_STARTED,
        IN_PROGRESS,
        COMPLETED,
        FAILED
    }
    
    protected String name;
    protected String description;
    protected String bodyPart;
    protected int targetRepetitions;
    protected int currentRepetitions;
    protected ExerciseState state;
    protected List<String> feedbackMessages;
    protected float minVisibilityThreshold;
    protected String latestFeedback;
    
    /**
     * Creates a new exercise.
     *
     * @param name The exercise name
     * @param description A description of the exercise
     * @param bodyPart The main body part targeted by the exercise
     * @param targetRepetitions The target number of repetitions
     */
    public Exercise(String name, String description, String bodyPart, int targetRepetitions) {
        this.name = name;
        this.description = description;
        this.bodyPart = bodyPart;
        this.targetRepetitions = targetRepetitions;
        this.currentRepetitions = 0;
        this.state = ExerciseState.NOT_STARTED;
        this.feedbackMessages = new ArrayList<>();
        this.minVisibilityThreshold = 0.5f; // Default visibility threshold
        this.latestFeedback = "Egzersiz hazır";
    }
    
    /**
     * Alternate constructor with just name and target repetitions.
     *
     * @param name The exercise name
     * @param targetRepetitions The target number of repetitions
     */
    public Exercise(String name, int targetRepetitions) {
        this(name, "", "", targetRepetitions);
    }
    
    /**
     * Processes a pose and updates the exercise state.
     *
     * @param pose The pose to process
     * @return true if the exercise state was updated, false otherwise
     */
    public abstract boolean processPose(Pose pose);
    
    /**
     * Checks if the required joints for this exercise are visible.
     *
     * @param pose The pose to check
     * @return true if all required joints are visible, false otherwise
     */
    protected abstract boolean areRequiredJointsVisible(Pose pose);
    
    /**
     * Resets the exercise.
     */
    public void reset() {
        this.currentRepetitions = 0;
        this.state = ExerciseState.NOT_STARTED;
        this.feedbackMessages.clear();
        this.latestFeedback = "Egzersiz hazır";
    }
    
    /**
     * Gets the exercise name.
     *
     * @return The exercise name
     */
    public String getName() {
        return name;
    }
    
    /**
     * Sets the name of the exercise.
     *
     * @param name The name to set
     */
    public void setName(String name) {
        this.name = name;
    }
    
    /**
     * Gets the description of the exercise.
     *
     * @return The description
     */
    public String getDescription() {
        return description;
    }
    
    /**
     * Sets the description of the exercise.
     *
     * @param description The description to set
     */
    public void setDescription(String description) {
        this.description = description;
    }
    
    /**
     * Gets the body part targeted by the exercise.
     *
     * @return The body part
     */
    public String getBodyPart() {
        return bodyPart;
    }
    
    /**
     * Sets the body part targeted by the exercise.
     *
     * @param bodyPart The body part to set
     */
    public void setBodyPart(String bodyPart) {
        this.bodyPart = bodyPart;
    }
    
    /**
     * Gets the target number of repetitions.
     *
     * @return The target number of repetitions
     */
    public int getTargetRepetitions() {
        return targetRepetitions;
    }
    
    /**
     * Sets the target number of repetitions.
     *
     * @param targetRepetitions The target repetitions to set
     */
    public void setTargetRepetitions(int targetRepetitions) {
        this.targetRepetitions = targetRepetitions;
    }
    
    /**
     * Gets the current number of repetitions.
     *
     * @return The current number of repetitions
     */
    public int getCurrentRepetitions() {
        return currentRepetitions;
    }
    
    /**
     * Gets the exercise state.
     *
     * @return The exercise state
     */
    public ExerciseState getState() {
        return state;
    }
    
    /**
     * Checks if the exercise has been completed.
     *
     * @return true if the exercise is completed, false otherwise
     */
    public boolean isCompleted() {
        return state == ExerciseState.COMPLETED;
    }
    
    /**
     * Gets all feedback messages.
     *
     * @return The feedback messages
     */
    public List<String> getFeedbackMessages() {
        return new ArrayList<>(feedbackMessages);
    }
    
    /**
     * Gets the latest feedback.
     *
     * @return The latest feedback
     */
    public String getLatestFeedback() {
        if (!feedbackMessages.isEmpty()) {
            return feedbackMessages.get(feedbackMessages.size() - 1);
        }
        return latestFeedback;
    }
    
    /**
     * Sets the latest feedback.
     *
     * @param feedback The feedback to set
     */
    protected void setLatestFeedback(String feedback) {
        this.latestFeedback = feedback;
        addFeedback(feedback);
    }
    
    /**
     * Adds a feedback message.
     *
     * @param message The feedback message to add
     */
    protected void addFeedback(String message) {
        feedbackMessages.add(message);
    }
    
    /**
     * Gets the minimum visibility threshold.
     *
     * @return The minimum visibility threshold
     */
    public float getMinVisibilityThreshold() {
        return minVisibilityThreshold;
    }
    
    /**
     * Sets the minimum visibility threshold.
     *
     * @param minVisibilityThreshold The threshold to set
     */
    public void setMinVisibilityThreshold(float minVisibilityThreshold) {
        this.minVisibilityThreshold = minVisibilityThreshold;
    }
    
    @Override
    public String toString() {
        return name + " (" + currentRepetitions + "/" + targetRepetitions + ")";
    }
} 