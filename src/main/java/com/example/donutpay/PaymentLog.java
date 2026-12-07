package com.example.donutpay;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.List;

/**
 * Saves every payment you receive to a file so you have a record.
 * File location: .minecraft/config/donutpay-payments.csv
 */
public class PaymentLog {
    private static final Path FILE =
            FabricLoader.getInstance().getConfigDir().resolve("donutpay-payments.csv");

    private static double totalReceived = 0;
    private static int paymentCount = 0;

    /** Reads the old log (if any) when the game starts so totals carry over. */
    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            List<String> lines = Files.readAllLines(FILE);
            for (String line : lines) {
                String[] parts = line.split(",");
                if (parts.length >= 3) {
                    try {
                        totalReceived += Double.parseDouble(parts[2]);
                        paymentCount++;
                    } catch (NumberFormatException ignored) {
                        // skip bad lines
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("[DonutPay] Could not read payment log: " + e.getMessage());
        }
    }

    public static void record(PaymentParser.Payment p) {
        totalReceived += p.amount();
        paymentCount++;
        String line = Instant.now() + "," + p.name() + "," + p.amount() + System.lineSeparator();
        try {
            Files.writeString(FILE, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("[DonutPay] Could not write payment log: " + e.getMessage());
        }
    }

    public static double getTotalReceived() { return totalReceived; }
    public static int getPaymentCount() { return paymentCount; }
}
