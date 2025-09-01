package com.phyvision.model;

/**
 * Matematiksel işlemler için 2D vektör sınıfı.
 */
public class Vector2D {
    private final double x;
    private final double y;
    
    /**
     * Yeni bir 2D vektör oluşturur.
     *
     * @param x X bileşeni
     * @param y Y bileşeni
     */
    public Vector2D(double x, double y) {
        this.x = x;
        this.y = y;
    }
    
    /**
     * X bileşenini alır.
     *
     * @return X bileşeni
     */
    public double getX() {
        return x;
    }
    
    /**
     * Y bileşenini alır.
     *
     * @return Y bileşeni
     */
    public double getY() {
        return y;
    }
    
    /**
     * Vektörün büyüklüğünü (uzunluğunu) hesaplar.
     *
     * @return Büyüklük
     */
    public double magnitude() {
        return Math.sqrt(x * x + y * y);
    }
    
    /**
     * Başka bir vektörle skaler çarpımı hesaplar.
     *
     * @param other Diğer vektör
     * @return Skaler çarpım
     */
    public double dot(Vector2D other) {
        return x * other.x + y * other.y;
    }
    
    /**
     * Bu vektöre başka bir vektör ekler.
     *
     * @param other Diğer vektör
     * @return Toplamı temsil eden yeni bir vektör
     */
    public Vector2D add(Vector2D other) {
        return new Vector2D(x + other.x, y + other.y);
    }
    
    /**
     * Bu vektörden başka bir vektörü çıkarır.
     *
     * @param other Diğer vektör
     * @return Farkı temsil eden yeni bir vektör
     */
    public Vector2D subtract(Vector2D other) {
        return new Vector2D(x - other.x, y - other.y);
    }
    
    /**
     * Bu vektörü bir skaler ile çarpar.
     *
     * @param scalar Skaler değer
     * @return Çarpımı temsil eden yeni bir vektör
     */
    public Vector2D multiply(double scalar) {
        return new Vector2D(x * scalar, y * scalar);
    }
    
    /**
     * Bu vektörü normalleştirir (birim vektör oluşturur).
     *
     * @return Yeni normalleştirilmiş bir vektör
     */
    public Vector2D normalize() {
        double mag = magnitude();
        if (mag == 0) {
            return new Vector2D(0, 0);
        }
        return new Vector2D(x / mag, y / mag);
    }
    
    /**
     * Bu vektör ile başka bir vektör arasındaki açıyı derece cinsinden hesaplar.
     *
     * @param other Diğer vektör
     * @return Derece cinsinden açı
     */
    public double angleDegrees(Vector2D other) {
        double dot = dot(other);
        double mag1 = magnitude();
        double mag2 = other.magnitude();
        
        if (mag1 == 0 || mag2 == 0) {
            return 0;
        }
        
        double cosAngle = dot / (mag1 * mag2);
        // Kayan nokta hatalarını önlemek için sınırlandır
        cosAngle = Math.max(-1, Math.min(1, cosAngle));
        
        return Math.toDegrees(Math.acos(cosAngle));
    }
    
    @Override
    public String toString() {
        return String.format("Vector2D(%.2f, %.2f)", x, y);
    }
} 