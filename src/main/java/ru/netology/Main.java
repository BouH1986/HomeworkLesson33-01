package ru.netology;

import java.io.*;
import java.nio.charset.StandardCharsets;

public class Main {
    private static final int PORT = 9999;
    private static final int POOL_SIZE = 64;

    public static void main(String[] args) {
        final var server = new Server(POOL_SIZE);
        server.addHandler("GET", "/messages", new Handler() {
            public void handle(Request request, BufferedOutputStream responseStream) {
                try {
                    var message = "hello, world!".getBytes(StandardCharsets.UTF_8);
                    responseStream.write((
                            "HTTP/1.1 200 \r\n" +
                                    "Content-Type: " + "text/plain" + "\r\n" +
                                    "Content-Length: " + message.length + "\r\n" +
                                    "Connection: close\r\n" +
                                    "\r\n"
                    ).getBytes(StandardCharsets.UTF_8));
                    responseStream.write(message);
                    responseStream.flush();
                } catch (IOException e) {
                    System.out.println(e.getMessage());
                }
            } 
        });
        try {
            server.listen(PORT);
        } catch (IOException e) {
            System.err.println("Server NOT started: " + e.getMessage());
        }
    }
}