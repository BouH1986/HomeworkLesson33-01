package ru.netology;

import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Server {

    private ServerSocket serverSocket;
    private final ExecutorService pool;
    private final ConcurrentHashMap<String, ConcurrentHashMap<String, Handler>> handlersMap = new ConcurrentHashMap<>();

    public Server(int poolSize) {
        this.pool = Executors.newFixedThreadPool(poolSize);
    }

    public void listen(int port) throws IOException {
        serverSocket = new ServerSocket(port);
        System.out.println("Server is started on port: " + port);
        while (true) {
            try {
                final var socket = serverSocket.accept();
                pool.submit(() -> handleClient(socket));
            } catch (IOException ex) {
                System.out.println(ex.getMessage());
            }
        }
    }

    private void handleClient(Socket socket) {
        try (final var in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             final var out = new BufferedOutputStream(socket.getOutputStream())) {
            // read only request line for simplicity
            // must be in form GET /path HTTP/1.1
            final var requestLine = in.readLine();
            System.out.println(requestLine);
            if (requestLine == null) {
                //клиент закрыл соединение, не отправив запрос
                return;
            }
            final var parts = requestLine.split(" ");
            //мой объект

            if (parts.length != 3) {
                // just close socket
                return;
            }
            //добавляем части в класс
            Request request = new Request(parts[0], parts[1], parts[2]);

            final var path = parts[1];

            //проверяем хендлер
            Handler handler = getHandler(parts[0], path);
            if (handler != null) {
                handler.handle(request, out);
            } else {
                //если хендлер не описан - выводим собственную страницу с текстом 404
                byte[] custom404 = "Error HTTP 404 \nCustom page".getBytes(StandardCharsets.UTF_8);
                out.write((
                        "HTTP/1.1 404 Not Found\r\n" +
                                "Content-Type: text/plain \r\n" +
                                "Content-Length: " + custom404.length + "\r\n" +
                                "Connection: close\r\n" +
                                "\r\n"
                ).getBytes(StandardCharsets.UTF_8));
                out.write(custom404);
                out.flush();
            }
        } catch (IOException ex) {
            System.out.println(ex.getMessage());
        }
    }

    public void addHandler(String method, String path, Handler handler) {
        if (!handlersMap.containsKey(method)) {
            handlersMap.put(method, new ConcurrentHashMap<>());
        }
        handlersMap.get(method).put(path, handler);
    }

    public Handler getHandler(String method, String path) {
        if (handlersMap.get(method) != null) {
            return handlersMap.get(method).get(path);
        } else {
            return null;
        }
    }
}
