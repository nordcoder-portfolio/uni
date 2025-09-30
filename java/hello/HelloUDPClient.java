package info.kgeorgiy.ja.Korzhikov.hello;

import info.kgeorgiy.ja.Korzhikov.hello.client.ClientWorker;
import info.kgeorgiy.ja.Korzhikov.hello.client.ClientWorker.UdpRequest;
import info.kgeorgiy.java.advanced.hello.HelloClient;
import info.kgeorgiy.java.advanced.hello.NewHelloClient;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Universal UDP client compatible with both the legacy {@link HelloClient}
 * interface and the modern {@link NewHelloClient} API.
 * <p>
 * All common sending logic is extracted into {@link ClientWorker}; this class
 * is responsible only for preparing request templates and orchestrating
 * worker threads.
 */
public class HelloUDPClient implements NewHelloClient {
    @Override
    public void newRun(final List<Request> requests, final int threads) {
        final List<UdpRequest> converted = requests.stream()
                .map(r -> new UdpRequest(r.host(), r.port(), r.template()))
                .toList();
        execute(converted, threads);
    }

    @Override
    public void run(final String host,
                    final int    port,
                    final String prefix,
                    final int    requests,
                    final int    threads) {
        final List<UdpRequest> converted = new ArrayList<>(requests);
        for (int i = 1; i <= requests; i++) {
            converted.add(new UdpRequest(host, port, prefix + i + "_$"));
        }
        execute(converted, threads);
    }

    private void execute(final List<UdpRequest> requests, final int threads) {
        final ExecutorService pool = Executors.newFixedThreadPool(threads);
        for (int t = 1; t <= threads; t++) {
            pool.submit(new ClientWorker(requests, t));
        }
        pool.shutdown();
        try {
            pool.awaitTermination(Long.MAX_VALUE, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Main entry point for manual invocation.
     * <p>
     * Usage: <code>java HelloUDPClient &lt;host&gt; &lt;port&gt; &lt;prefix&gt; &lt;requests&gt; &lt;threads&gt;</code>
     * @param args command-line arguments
     */
    public static void main(final String[] args) {
        if (args == null || args.length != 5) {
            System.err.println("Usage: java HelloUDPClient <host> <port> <prefix> <requests> <threads>");
            return;
        }
        try {
            final String host     = args[0];
            final int    port     = Integer.parseInt(args[1]);
            final String prefix   = args[2];
            final int    requests = Integer.parseInt(args[3]);
            final int    threads  = Integer.parseInt(args[4]);
            if (port < 1 || port > 0xFFFF || requests < 1 || threads < 1) {
                throw new IllegalArgumentException("Invalid numeric range");
            }
            new HelloUDPClient().run(host, port, prefix, requests, threads);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
}
