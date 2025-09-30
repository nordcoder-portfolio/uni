package info.kgeorgiy.ja.Korzhikov.hello.server;

import java.net.DatagramPacket;


/**
 * Interface for handling a received UDP packet and producing a response byte array.
 */
public interface ServerRequestHandler {
    /**
     * Processes a single request packet and returns the response payload.
     *
     * @param request the incoming UDP packet
     * @return byte array to send back as the response
     * @throws Exception if processing fails
     */
    byte[] handle(final DatagramPacket request) throws Exception;
}
