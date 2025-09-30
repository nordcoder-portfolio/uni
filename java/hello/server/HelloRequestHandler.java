package info.kgeorgiy.ja.Korzhikov.hello.server;

import java.net.DatagramPacket;
import java.nio.charset.StandardCharsets;

/**
 * ServerRequestHandler implementation that responds with "Hello, {request}".
 */
public class HelloRequestHandler implements ServerRequestHandler {
    private static final byte[] HELLO_PREFIX = "Hello, ".getBytes(StandardCharsets.UTF_8);

    @Override
    public byte[] handle(DatagramPacket request) throws Exception {
        byte[] reqBuf = request.getData();
        int reqLen = request.getLength();

        byte[] respData = new byte[HELLO_PREFIX.length + reqLen];
        System.arraycopy(HELLO_PREFIX, 0, respData, 0, HELLO_PREFIX.length);
        System.arraycopy(reqBuf, request.getOffset(), respData, HELLO_PREFIX.length, reqLen);

        return respData;
    }
}
