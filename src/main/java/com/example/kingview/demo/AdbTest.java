/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
package com.example.kingview.demo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

// 中文：手工调试用的小工具：把控制台输入逐行转发进 adb shell，双线程回收回显；未接入主流程。
// EN: Debug helper only: forwards console lines into adb shell and drains the echo with two threads; not wired into the main flow.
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
