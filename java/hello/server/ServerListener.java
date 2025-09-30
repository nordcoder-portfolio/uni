package info.kgeorgiy.ja.Korzhikov.hello.server;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.util.Arrays;
import java.util.concurrent.BlockingQueue;

/**
 * Listens for incoming UDP packets on a socket and enqueues them for processing.
 */
public class ServerListener {
    private static final int BUFFER_SIZE = 2048;

    private final BlockingQueue<DatagramPacket> workQueue;
    private final DatagramSocket socket;


    /**
     * Creates a new ServerListener which will block on the given socket,
     * receive incoming packets, clone them, and enqueue them for worker threads.
     *
     * @param workQueue the queue into which received packets are placed
     * @param socket    the DatagramSocket on which to listen for incoming packets
     */
    public ServerListener(BlockingQueue<DatagramPacket> workQueue, DatagramSocket socket) {
        this.workQueue = workQueue;
        this.socket = socket;
    }

    /**
     * Begins the loop to receive packets and add them to the work queue.
     */
    public void run() {
        byte[] buf = new byte[BUFFER_SIZE];

        while (!socket.isClosed()) {
            DatagramPacket packet = new DatagramPacket(buf, buf.length);
            try {
                socket.receive(packet);
            } catch (SocketException e) {
                if (socket.isClosed()) {
                    break;
                }
                // else not specified
            } catch (IOException e) {
                // not specified
            }

            workQueue.offer(clonePacket(packet));
        }
    }

    private DatagramPacket clonePacket(DatagramPacket orig) {
        byte[] dataCopy = Arrays.copyOf(
                orig.getData(),
                orig.getLength()
        );
        return new DatagramPacket(
                dataCopy,
                dataCopy.length,
                orig.getAddress(),
                orig.getPort()
        );
    }
}
