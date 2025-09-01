package com.phyvision;

import com.phyvision.ui.LoginFrame;
import org.opencv.core.Core;

import javax.swing.*;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * PhyVision uygulamasını başlatan ana sınıf.
 */
public class Main {
    static {
        try {
            // OpenCV yerel kütüphanesini yüklemeyi dene
            System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
            System.out.println("OpenCV native library loaded successfully.");
        } catch (UnsatisfiedLinkError e) {
            System.err.println("Failed to load OpenCV native library: " + e.getMessage());
            
            try {
                // Jar kaynaklarından yüklemeyi dene
                loadLibraryFromJar();
            } catch (Exception e2) {
                e2.printStackTrace();
                System.err.println("Failed to load from resources: " + e2.getMessage());
                
                // macOS için yaygın bir konumdan yüklemeyi dene
                try {
                    String libraryPath = "/opt/homebrew/opt/opencv/share/java/opencv4/";
                    File libFile = new File(libraryPath + "libopencv_java470.dylib");
                    if (libFile.exists()) {
                        System.load(libFile.getAbsolutePath());
                        System.out.println("OpenCV loaded from alternate location: " + libraryPath);
                    } else {
                        throw new UnsatisfiedLinkError("Library file not found");
                    }
                } catch (UnsatisfiedLinkError e3) {
                    System.err.println("Failed to load from alternate location: " + e3.getMessage());
                    JOptionPane.showMessageDialog(null,
                        "OpenCV native library could not be loaded.\nPlease install OpenCV and ensure it's in your library path.",
                        "Error Loading OpenCV",
                        JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }
    
    /**
     * OpenCV kütüphanesini jar'ın kaynaklarından yüklemeyi dener.
     */
    private static void loadLibraryFromJar() throws IOException {
        String osName = System.getProperty("os.name").toLowerCase();
        String osArch = System.getProperty("os.arch").toLowerCase();
        
        String libName = "libopencv_java470.dylib";
        String resourcePath;
        
        // İşletim sistemi ve mimariye göre doğru kütüphane yolunu belirle
        if (osName.contains("mac") || osName.contains("darwin")) {
            if (osArch.contains("aarch64") || osArch.contains("arm64")) {
                // M1/M2 Mac'ler için (ARM mimarisi)
                resourcePath = "/nu/pattern/opencv/osx/ARMv8/" + libName;
            } else {
                // Intel Mac'ler için
                resourcePath = "/nu/pattern/opencv/osx/x86_64/" + libName;
            }
        } else if (osName.contains("win")) {
            libName = "opencv_java470.dll";
            resourcePath = "/nu/pattern/opencv/windows/x86_64/" + libName;
        } else {
            // Linux
            libName = "libopencv_java470.so";
            if (osArch.contains("aarch64")) {
                resourcePath = "/nu/pattern/opencv/linux/ARMv8/" + libName;
            } else {
                resourcePath = "/nu/pattern/opencv/linux/x86_64/" + libName;
            }
        }
        
        // Geçici bir dizin oluştur
        Path tempDir = Files.createTempDirectory("opencv_native");
        
        // Kütüphaneyi geçici dizine çıkar
        Path tempLib = tempDir.resolve(libName);
        
        // Kaynak yolundan yüklemeyi dene
        try (InputStream is = Main.class.getResourceAsStream(resourcePath)) {
            if (is != null) {
                Files.copy(is, tempLib, StandardCopyOption.REPLACE_EXISTING);
                System.load(tempLib.toAbsolutePath().toString());
                System.out.println("OpenCV loaded from extracted resource: " + resourcePath);
                
                // Geçici dosyaların çıkışta silinmesi için işaretle
                tempLib.toFile().deleteOnExit();
                tempDir.toFile().deleteOnExit();
                return;
            }
        } catch (Exception e) {
            System.err.println("Failed to load from " + resourcePath + ": " + e.getMessage());
        }
        
        // Buraya kadar gelinirse, kütüphaneyi yükleyemedik demektir
        throw new IOException("Could not find OpenCV native library in resources");
    }
    
    /**
     * Uygulamayı başlatan ana metot.
     *
     * @param args Komut satırı argümanları
     */
    public static void main(String[] args) {
        // Görünümü sistem görünümüne ayarla
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // Uygulamayı Event Dispatch Thread üzerinde başlat
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                LoginFrame loginFrame = new LoginFrame();
                loginFrame.setVisible(true);
            }
        });
    }
} 