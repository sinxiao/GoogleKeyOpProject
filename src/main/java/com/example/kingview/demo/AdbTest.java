package com.example.kingview.demo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class AdbTest {
    public static void main11(String[] args) {
        Scanner scanner = null;
        try {
            List<String> shells = new ArrayList<>();
            shells.add("adb");
            shells.add("shell");
            ProcessBuilder builder = new ProcessBuilder(shells);
            builder.redirectErrorStream(true);
            Process process = builder.start();
            PrintWriter stdin = new PrintWriter(process.getOutputStream());
            BufferedReader stdout = new BufferedReader(new InputStreamReader(process.getInputStream()));
            BufferedReader stderr = new BufferedReader(new InputStreamReader(process.getErrorStream()));
            scanner = new Scanner(System.in);
            System.out.println("Type 'exit' to quit.");
            ReadThread stdoutThread = new ReadThread(stdout, "stdout");
            stdoutThread.start();
            ReadThread stderrThread = new ReadThread(stderr, "stderr");
            stderrThread.start();
            while (scanner.hasNext()) {
                String line = scanner.nextLine();
                System.out.println("line >> " + line);
                stdin.println(line);
                stdin.flush();
            }
            System.out.println(" in close ... ");
            stdin.close();
            System.out.println(" waitFor ... ");
            process.waitFor();
        } catch (IOException|InterruptedException e) {
            e.printStackTrace();
        } finally {
            if (scanner != null)
                scanner.close();
        }
    }

    static class ReadThread extends Thread {
        private BufferedReader reader;

        private String name = "";

        public ReadThread(BufferedReader reader, String name) {
            this.reader = reader;
            this.name = name;
        }

        public void run() {
            String line = "";
            try {
                while ((line = this.reader.readLine()) != null)
                    System.out.println("name :: >>>>>>>>> " + line);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
