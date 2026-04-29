package org.example;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Getter
@Setter
public class Client {
    private String name;
    private LocalDateTime beginTime;
    private int minutes;
    private BigDecimal cash;
    private boolean running;
    private long remainingSeconds;

    private static final int CASH_SCALE = 2;
    private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;

    public Client() {
        this.running = false;
    }

    public void setMinutes(String minutes) {
        this.minutes = Integer.parseInt(minutes);
        this.remainingSeconds = this.minutes * 60L;
    }

    public void setCash(String cash) {
        this.cash = new BigDecimal(cash).setScale(CASH_SCALE, ROUNDING_MODE);
    }

    public void startTimer() {
        this.running = true;
    }

    public void stopTimer() {
        this.running = false;
    }

    public void decrementSeconds() {
        if (remainingSeconds > 0) {
            remainingSeconds--;
        }
        if (remainingSeconds <= 0) {
            running = false;
        }
    }

    public String getFormattedRemainingTime() {
        if (remainingSeconds <= 0) return "Время вышло";
        long hours = remainingSeconds / 3600;
        long minutes = (remainingSeconds % 3600) / 60;
        long seconds = remainingSeconds % 60;

        if (hours > 0) {
            return String.format("%02d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%02d:%02d", minutes, seconds);
    }

    public String getBeginTimeFormatted() {
        if (beginTime == null) return "не указано";
        return beginTime.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    public String toShortString() {
        return String.format("%-15s | %s | %8.2f руб. | %s | %s",
                name, getBeginTimeFormatted(), cash, getFormattedRemainingTime(),
                running ? "▶ Работает" : "⏸ Стоп");
    }
}