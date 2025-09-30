package info.kgeorgiy.ja.Korzhikov.hello.client;

import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.List;


/**
 * Worker that sequentially sends a prepared list of request templates, replacing the
 * <code>$</code> placeholder with its thread index, and waits for the exact
 * <code>"Hello, " + message</code> reply. Retries on timeout until the correct
 * response is received.
 */
public class ClientWorker implements Runnable {
    public record UdpRequest(String host, int port, String template) {}

    private static final int BUFFER_SIZE   = 2048;
    private static final int SO_TIMEOUT_MS = 200;

    private final List<UdpRequest> requests;
    private final int              threadNo;

    /**
     * Constructs a ClientWorker with the list of UDP request templates and a thread identifier.
     * @param requests list of UdpRequest templates to send
     * @param threadNo identifier of this worker thread (replaces <code>$</code> in templates)
     */
    public ClientWorker(final List<UdpRequest> requests, final int threadNo) {
        this.requests = requests;
        this.threadNo = threadNo;
    }

    /**
     * Sends each request by substituting the thread number into the template,
     * retries on timeout until the expected response is received.
     */
    @Override
    public void run() {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setSoTimeout(SO_TIMEOUT_MS);
            final DatagramPacket response = new DatagramPacket(new byte[BUFFER_SIZE], BUFFER_SIZE);

            for (UdpRequest r : requests) {
                final String message  = r.template().replace("$", String.valueOf(threadNo));
                final byte[] outBytes = message.getBytes(StandardCharsets.UTF_8);

                final DatagramPacket request = new DatagramPacket(
                        outBytes, outBytes.length,
                        InetAddress.getByName(r.host()), r.port());

                final String expected = "Hello, " + message;

                while (!Thread.currentThread().isInterrupted()) {
                    socket.send(request);
                    try {
                        socket.receive(response);
                        final String received = new String(
                                response.getData(), response.getOffset(), response.getLength(),
                                StandardCharsets.UTF_8);
                        if (expected.equals(received)) {
                            break;
                        }
                    } catch (SocketTimeoutException ignored) {
                    } finally {
                        response.setLength(BUFFER_SIZE);
                    }
                }
            }
        } catch (IOException ignored) {
        }
    }
}
