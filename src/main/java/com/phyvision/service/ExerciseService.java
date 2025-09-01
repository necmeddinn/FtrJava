package com.phyvision.service;

import com.phyvision.exercise.Exercise;
import com.phyvision.exercise.arm.BicepCurlExercise;
import com.phyvision.exercise.leg.SquatExercise;
import com.phyvision.exercise.shoulder.ShoulderPressExercise;
import com.phyvision.exercise.shoulder.ShoulderRaiseExercise;
import com.phyvision.exercise.back.BackExtensionExercise;
import com.phyvision.exercise.abdominal.AbdominalCrunchExercise;
import com.phyvision.model.BodyRegion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service for managing exercises and body regions.
 */
public class ExerciseService {
    private final List<BodyRegion> bodyRegions;
    private final Map<String, Exercise> exercisesByName;
    
    /**
     * Creates a new exercise service with default exercises.
     */
    public ExerciseService() {
        bodyRegions = new ArrayList<>();
        exercisesByName = new HashMap<>();
        
        initializeBodyRegions();
        initializeExercises();
    }
    
    /**
     * Initializes the default body regions.
     */
    private void initializeBodyRegions() {
        bodyRegions.add(new BodyRegion("Kollar", "Kol kaslarını güçlendiren egzersizler"));
        bodyRegions.add(new BodyRegion("Bacaklar", "Bacak kaslarını güçlendiren egzersizler"));
        bodyRegions.add(new BodyRegion("Omuzlar", "Omuz kaslarını güçlendiren egzersizler"));
        bodyRegions.add(new BodyRegion("Sırt", "Sırt kaslarını güçlendiren egzersizler"));
        bodyRegions.add(new BodyRegion("Karın", "Karın kaslarını güçlendiren egzersizler"));
    }
    
    /**
     * Initializes the default exercises.
     */
    private void initializeExercises() {
        // Arm exercises
        BicepCurlExercise bicepCurl = new BicepCurlExercise(10);
        bicepCurl.setName("Biceps Curl");
        bicepCurl.setDescription("Her iki kolunuzu düz pozisyonda tutun ve eş zamanlı olarak dirseklerinizi bükerek ağırlıkları omzunuza doğru kaldırın. Sonra yavaşça başlangıç pozisyonuna dönün.");
        bicepCurl.setBodyPart("Kollar");
        
        addExercise("Kollar", bicepCurl);
        
        // Leg exercises
        SquatExercise squat = new SquatExercise(10);
        squat.setName("Squat");
        squat.setDescription("Ayaklarınız omuz genişliğinde açık, dizlerinizi bükerek çömelme hareketi yapın. Sonra yavaşça başlangıç pozisyonuna dönün.");
        squat.setBodyPart("Bacaklar");
        
        addExercise("Bacaklar", squat);
        
        // Shoulder exercises
        ShoulderPressExercise shoulderPress = new ShoulderPressExercise(10);
        shoulderPress.setName("Shoulder Press");
        shoulderPress.setDescription("Kollarınızı omuz hizasında tutarak, dirseklerinizi bükerek başlangıç pozisyonu alın. Kollarınızı yukarı doğru uzatın ve sonra yavaşça başlangıç pozisyonuna dönün.");
        shoulderPress.setBodyPart("Omuzlar");
        
        addExercise("Omuzlar", shoulderPress);
        
        // Add Shoulder Raise exercise
        ShoulderRaiseExercise shoulderRaise = new ShoulderRaiseExercise(10);
        shoulderRaise.setName("Shoulder Raise");
        shoulderRaise.setDescription("Kullanıcı ayakta durur. Kollarını yana doğru 90° olacak şekilde kaldırır (omuz hizasında tutar), sonra geri indirir.");
        shoulderRaise.setBodyPart("Omuzlar");
        
        addExercise("Omuzlar", shoulderRaise);
        
        // Back exercises
        BackExtensionExercise backExtension = new BackExtensionExercise(10);
        backExtension.setName("Back Extension");
        backExtension.setDescription("Yüzüstü pozisyonda yatın, ellerinizi başınızın arkasında birleştirin. Üst vücudunuzu yukarı kaldırın ve sonra yavaşça başlangıç pozisyonuna dönün.");
        backExtension.setBodyPart("Sırt");
        
        addExercise("Sırt", backExtension);
        
        // Abdominal exercises
        AbdominalCrunchExercise abdominalCrunch = new AbdominalCrunchExercise(10);
        abdominalCrunch.setName("Abdominal Crunch");
        abdominalCrunch.setDescription("Sırtüstü yatın, dizlerinizi bükün ve ayaklarınızı yere düz basın. Ellerinizi başınızın arkasında birleştirin. Üst vücudunuzu yukarı kaldırın ve sonra yavaşça başlangıç pozisyonuna dönün.");
        abdominalCrunch.setBodyPart("Karın");
        
        addExercise("Karın", abdominalCrunch);
    }
    
    /**
     * Gets all body regions.
     *
     * @return The list of body regions
     */
    public List<BodyRegion> getBodyRegions() {
        return bodyRegions;
    }
    
    /**
     * Gets a body region by name.
     *
     * @param name The name of the body region
     * @return The body region, or null if not found
     */
    public BodyRegion getBodyRegion(String name) {
        for (BodyRegion region : bodyRegions) {
            if (region.getName().equals(name)) {
                return region;
            }
        }
        return null;
    }
    
    /**
     * Gets an exercise by name.
     *
     * @param name The name of the exercise
     * @return The exercise, or null if not found
     */
    public Exercise getExercise(String name) {
        return exercisesByName.get(name);
    }
    
    /**
     * Adds an exercise to a body region.
     *
     * @param regionName The name of the body region
     * @param exercise The exercise to add
     * @return true if the exercise was added, false otherwise
     */
    public boolean addExercise(String regionName, Exercise exercise) {
        BodyRegion region = getBodyRegion(regionName);
        if (region != null) {
            region.addExercise(exercise);
            exercisesByName.put(exercise.getName(), exercise);
            return true;
        }
        return false;
    }
    
    /**
     * Creates a new instance of an exercise by name or body part.
     *
     * @param nameOrBodyPart The name of the exercise or body part
     * @param repetitions The number of repetitions
     * @return A new exercise instance, or null if the exercise is not found
     */
    public Exercise createExerciseInstance(String nameOrBodyPart, int repetitions) {
        // Try to create an exercise based on specific name
        switch (nameOrBodyPart.toLowerCase()) {
            case "squat":
                return new SquatExercise(repetitions);
            case "biceps curl":
                return new BicepCurlExercise(repetitions);
            case "shoulder press":
                return new ShoulderPressExercise(repetitions);
            case "shoulder raise":
                return new ShoulderRaiseExercise(repetitions);
            case "back extension":
                return new BackExtensionExercise(repetitions);
            case "abdominal crunch":
                return new AbdominalCrunchExercise(repetitions);
        }
        
        // Try to find the exercise by exact name in our map
        Exercise existingExercise = getExercise(nameOrBodyPart);
        if (existingExercise != null) {
            // This is a simplistic approach; in reality, you might need a factory
            // to clone the exercise with new parameters
            if (existingExercise instanceof SquatExercise) {
                return new SquatExercise(repetitions);
            } else if (existingExercise instanceof BicepCurlExercise) {
                return new BicepCurlExercise(repetitions);
            } else if (existingExercise instanceof ShoulderPressExercise) {
                return new ShoulderPressExercise(repetitions);
            } else if (existingExercise instanceof ShoulderRaiseExercise) {
                return new ShoulderRaiseExercise(repetitions);
            } else if (existingExercise instanceof BackExtensionExercise) {
                return new BackExtensionExercise(repetitions);
            } else if (existingExercise instanceof AbdominalCrunchExercise) {
                return new AbdominalCrunchExercise(repetitions);
            }
        }
        
        // Try to create an exercise based on body part
        switch (nameOrBodyPart.toLowerCase()) {
            case "bacaklar":
            case "legs":
                return new SquatExercise(repetitions);
            case "kollar":
            case "arms":
                return new BicepCurlExercise(repetitions);
            case "omuzlar":
            case "shoulders":
                return new ShoulderPressExercise(repetitions);
            case "sırt":
            case "back":
                return new BackExtensionExercise(repetitions);
            case "karın":
            case "abdominal":
                return new AbdominalCrunchExercise(repetitions);
        }
        
        return null;
    }
} 