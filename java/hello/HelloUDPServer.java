package info.kgeorgiy.ja.Korzhikov.hello;

import info.kgeorgiy.ja.Korzhikov.hello.server.HelloRequestHandler;
import info.kgeorgiy.ja.Korzhikov.hello.server.ServerListener;
import info.kgeorgiy.ja.Korzhikov.hello.server.ServerRequestHandler;
import info.kgeorgiy.ja.Korzhikov.hello.server.ServerWorker;
import info.kgeorgiy.java.advanced.hello.HelloServer;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.util.concurrent.*;


/**
 * UDP server that starts a listener thread and a pool of workers for concurrent processing.
 */
public class HelloUDPServer implements HelloServer {
    private static final int WORK_CAPACITY = 1000;

    private ExecutorService workerPool;
    private BlockingQueue<DatagramPacket> workQueue;
    private DatagramSocket socket;

    private Thread listenerThread;

    @Override
    public void start(int port, int threads) {
        this.workerPool = Executors.newFixedThreadPool(threads);
        this.workQueue = new ArrayBlockingQueue<>(WORK_CAPACITY, true);

        try {
            socket = new DatagramSocket(port);
        } catch (SocketException e) {
            // log error
            //note -- ну лучше все таки как-то по-красивому дать сообщение
            return;
        }

        ServerRequestHandler handler = new HelloRequestHandler();

        for (int i = 0; i < threads; i++) {
            workerPool.execute(new ServerWorker(workQueue, socket, handler));
        }

        ServerListener listener = new ServerListener(workQueue, socket);
        listenerThread = new Thread(listener::run, "udp-listener");
        listenerThread.start();
    }

    @Override
    public void close() {
        if (socket != null && !socket.isClosed()) {
            socket.close(); // kills listener thread
        }

        if (workerPool != null) {
            workerPool.shutdownNow();
        }
    }

    /**
     * Main entry point: parses arguments, initializes the server, and waits for shutdown.
     *
     * @param args command-line arguments: [port, threads]
     */
    public static void main(String[] args) {
        if (args == null || args.length != 2) {
            System.err.println("Usage: java " +
                    HelloUDPServer.class.getSimpleName() +
                    " <port> <threads>");
            return;
        }

        final int port;
        final int threads;
        try {
            port = Integer.parseInt(args[0]);
            threads = Integer.parseInt(args[1]);
            if (port < 1 || port > 65535 || threads < 1) {
                throw new IllegalArgumentException();
            }
        } catch (NumberFormatException e) {
            System.err.println("Error: both port and threads must be integers.");
            return;
        } catch (IllegalArgumentException e) {
            System.err.println("Error: port must be 1..65535, threads must be >= 1.");
            return;
        }

        try (HelloUDPServer server = new HelloUDPServer()) {
            Runtime.getRuntime().addShutdownHook(new Thread(server::close));

            server.start(port, threads);

            server.listenerThread.join();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            System.err.println("Fatal error: " + e.getMessage());
            e.printStackTrace(System.err);
        }
    }
}
