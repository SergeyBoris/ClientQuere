package org.example;

import javax.swing.*;

public class Main extends JFrame {

    public static void main(String[] args) {
        // Запускаем программу
//        SwingUtilities.invokeLater(() -> {
//            new SimpleWindow().setVisible(true);
//        });

               SwingUtilities.invokeLater(() -> {
            new ClientMonitorWithButtons().setVisible(true);
        });
    }



}