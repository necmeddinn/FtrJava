package com.phyvision.model;

import com.phyvision.exercise.Exercise;

import java.util.ArrayList;
import java.util.List;

/**
 * İlişkili egzersizlerle bir vücut bölgesini temsil eder.
 */
public class BodyRegion {
    private String name;
    private String description;
    private List<Exercise> exercises;
    
    /**
     * Yeni bir vücut bölgesi oluşturur.
     *
     * @param name Vücut bölgesinin adı
     * @param description Vücut bölgesinin açıklaması
     */
    public BodyRegion(String name, String description) {
        this.name = name;
        this.description = description;
        this.exercises = new ArrayList<>();
    }
    
    /**
     * Vücut bölgesinin adını alır.
     *
     * @return Ad
     */
    public String getName() {
        return name;
    }
    
    /**
     * Vücut bölgesinin açıklamasını alır.
     *
     * @return Açıklama
     */
    public String getDescription() {
        return description;
    }
    
    /**
     * Bu vücut bölgesi için egzersizleri alır.
     *
     * @return Egzersiz listesi
     */
    public List<Exercise> getExercises() {
        return exercises;
    }
    
    /**
     * Bu vücut bölgesine bir egzersiz ekler.
     *
     * @param exercise Eklenecek egzersiz
     */
    public void addExercise(Exercise exercise) {
        exercises.add(exercise);
    }
    
    /**
     * Bu vücut bölgesinden bir egzersizi kaldırır.
     *
     * @param exercise Kaldırılacak egzersiz
     * @return Egzersiz kaldırıldıysa true, aksi takdirde false
     */
    public boolean removeExercise(Exercise exercise) {
        return exercises.remove(exercise);
    }
    
    @Override
    public String toString() {
        return name;
    }
} 