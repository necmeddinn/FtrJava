package com.phyvision.model;

/**
 * 2D pozisyonu temsil eder.
 */
public class Position2D {
    private double x;
    private double y;
    
    /**
     * Yeni bir 2D pozisyon oluşturur.
     *
     * @param x X koordinatı
     * @param y Y koordinatı
     */
    public Position2D(double x, double y) {
        this.x = x;
        this.y = y;
    }
    
    /**
     * X koordinatını alır.
     *
     * @return X koordinatı
     */
    public double getX() {
        return x;
    }
    
    /**
     * X koordinatını ayarlar.
     *
     * @param x Ayarlanacak X koordinatı
     */
    public void setX(double x) {
        this.x = x;
    }
    
    /**
     * Y koordinatını alır.
     *
     * @return Y koordinatı
     */
    public double getY() {
        return y;
    }
    
    /**
     * Y koordinatını ayarlar.
     *
     * @param y Ayarlanacak Y koordinatı
     */
    public void setY(double y) {
        this.y = y;
    }
    
    /**
     * Başka bir pozisyona olan mesafeyi hesaplar.
     *
     * @param other Diğer pozisyon
     * @return Mesafe
     */
    public double distanceTo(Position2D other) {
        double dx = this.x - other.x;
        double dy = this.y - other.y;
        return Math.sqrt(dx * dx + dy * dy);
    }
    
    @Override
    public String toString() {
        return "Position2D{x=" + x + ", y=" + y + '}';
    }
} 