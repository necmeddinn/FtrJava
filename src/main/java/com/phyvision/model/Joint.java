package com.phyvision.model;

import org.apache.commons.math3.geometry.euclidean.threed.Vector3D;

/**
 * İnsan vücudundaki bir eklemi temsil eder.
 */
public class Joint {
    private Position2D position;
    private float visibility;
    
    /**
     * Yeni bir eklem oluşturur.
     *
     * @param position Eklemin pozisyonu
     * @param visibility Görünürlük güven skoru (0.0 ile 1.0 arası)
     */
    public Joint(Position2D position, float visibility) {
        this.position = position;
        this.visibility = visibility;
    }
    
    /**
     * Eklemin pozisyonunu alır.
     *
     * @return Pozisyon
     */
    public Position2D getPosition() {
        return position;
    }
    
    /**
     * Eklemin pozisyonunu ayarlar.
     *
     * @param position Ayarlanacak pozisyon
     */
    public void setPosition(Position2D position) {
        this.position = position;
    }
    
    /**
     * Görünürlük güven skorunu alır.
     *
     * @return Görünürlük (0.0 ile 1.0 arası)
     */
    public float getVisibility() {
        return visibility;
    }
    
    /**
     * Görünürlük güven skorunu ayarlar.
     *
     * @param visibility Ayarlanacak görünürlük (0.0 ile 1.0 arası)
     */
    public void setVisibility(float visibility) {
        this.visibility = visibility;
    }
    
    @Override
    public String toString() {
        return "Joint{position=" + position + ", visibility=" + visibility + '}';
    }
} 