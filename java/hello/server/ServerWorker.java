package info.kgeorgiy.ja.Korzhikov.hello.server;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.util.concurrent.BlockingQueue;


/**
 * Worker that takes received packets from the queue and sends responses via a socket.
 */
public class ServerWorker implements Runnable {
    private final BlockingQueue<DatagramPacket> queue;
    private final DatagramSocket socket;
    private final ServerRequestHandler requestHandler;

    /**
     * Constructs a ServerWorker.
     *
     * @param queue          the queue of incoming packets
     * @param socket         shared DatagramSocket for sending responses
     * @param requestHandler logic for processing requests
     */
    public ServerWorker(BlockingQueue<DatagramPacket> queue, DatagramSocket socket, ServerRequestHandler requestHandler) {
        this.queue = queue;
        this.socket = socket;
        this.requestHandler = requestHandler;
    }

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                DatagramPacket pkt = queue.take();

                byte[] resp;
                try {
                    resp = requestHandler.handle(pkt);
                } catch (Exception e) {
                    continue;
                }

                socket.send(new DatagramPacket(
                        resp, resp.length, pkt.getAddress(), pkt.getPort()
                ));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}