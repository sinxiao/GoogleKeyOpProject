//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package com.example.kingview.demo.writesnimei.serial;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SNIMEIServer {
    private static final int PORT = 8888;
    private static final int MAX_CLIENTS = 100;
    private static final ConcurrentHashMap<Socket, PrintWriter> clients = new ConcurrentHashMap();
    private static volatile ClientListener clientListener;

    public SNIMEIServer(final ClientListener clientListener) {
        SNIMEIServer.clientListener = clientListener;
        final ExecutorService pool = Executors.newFixedThreadPool(100);
        pool.submit(new Runnable() {
            public void run() {
                try {
                    ServerSocket serverSocket = new ServerSocket(8888);

                    try {
                        System.out.println("写号服务器已启动，端口: 8888");
                        clientListener.clientRevceived((ClientHandler)null, "写号服务器已启动，端口: 8888");

                        while(true) {
                            Socket clientSocket = serverSocket.accept();
                            System.out.println("新设备连接: " + String.valueOf(clientSocket.getInetAddress()));
                            ClientHandler clientHandler = new ClientHandler(clientSocket, clientListener);
                            pool.execute(clientHandler);
                            clientListener.clientConnected(clientHandler);
                        }
                    } catch (Throwable var5) {
                        try {
                            serverSocket.close();
                        } catch (Throwable var4) {
                            var5.addSuppressed(var4);
                        }

                        throw var5;
                    }
                } catch (IOException e) {
                    System.err.println("服务器异常: " + e.getMessage());
                }
            }
        });
    }

    private static void broadcast(String message) {
        clientListener.sendLog(message);
    }

    public static class ClientHandler implements Runnable {
        private Socket socket;
        private BufferedReader in;
        private volatile PrintWriter out;
        private ClientListener clientListener;

        public ClientHandler(Socket socket, ClientListener clientListener) {
            this.socket = socket;
            this.clientListener = clientListener;
            socket.getInetAddress().getHostAddress();
        }

        public void run() {
            try {
                this.in = new BufferedReader(new InputStreamReader(this.socket.getInputStream()));
                this.out = new PrintWriter(this.socket.getOutputStream(), true);
                SNIMEIServer.clients.put(this.socket, this.out);
                SNIMEIServer.broadcast("系统: 设备[" + this.socket.getPort() + "]连接成功");

                String inputLine;
                while((inputLine = this.in.readLine()) != null) {
                    this.clientListener.clientRevceived(this, inputLine);
                    if ("exit".equalsIgnoreCase(inputLine)) {
                        break;
                    }

                    int var10000 = this.socket.getPort();
                    SNIMEIServer.broadcast("设备[" + var10000 + "]: " + inputLine);
                }
            } catch (IOException e) {
                System.out.println("设备异常: " + e.getMessage());
            } finally {
                try {
                    SNIMEIServer.clients.remove(this.socket);
                    SNIMEIServer.broadcast("系统: 设备[" + this.socket.getPort() + "]断开链接");
                    this.socket.close();
                } catch (IOException e) {
                    System.err.println("关闭连接异常: " + e.getMessage());
                }

            }

        }

        public void sendData(String data) {
            if (this.out != null) {
                SNIMEIServer.broadcast("send : " + data);
                this.out.println(data);
            }

        }
    }

    public interface ClientListener {
        void clientConnected(ClientHandler var1);

        void clientRevceived(ClientHandler var1, String var2);

        void sendLog(String var1);
    }
}
