package com.downloader.util;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;

public class CommandExecutor {

    public static String run(String... commandParts) throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder(commandParts);
        builder.redirectErrorStream(true);
        Process process = builder.start();

        try (BufferedReader br = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                // still return output to help debugging
                return sb.toString().trim();
            }
            return sb.toString().trim();
        }
    }

    /**
     * Build OS-specific command array for executing a single shell string.
     * Use when you need to pass the full command as a single string.
     */
    public static String[] shellCommand(String singleCommand) {
        String os = System.getProperty("os.name").toLowerCase();
        if (os.contains("win")) {
            return new String[]{"cmd.exe", "/c", singleCommand};
        } else {
            return new String[]{"bash", "-c", singleCommand};
        }
    }
}
