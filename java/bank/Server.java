package info.kgeorgiy.ja.Korzhikov.bank;

import info.kgeorgiy.ja.Korzhikov.bank.bank.Bank;
import info.kgeorgiy.ja.Korzhikov.bank.bank.RemoteBank;

import java.rmi.*;
import java.rmi.registry.LocateRegistry;
import java.rmi.server.*;

public final class Server {
    private static final int DEFAULT_PORT = 8888;

    public static void main(final String... args) throws Exception {
        final int port = args.length > 0
                ? Integer.parseInt(args[0])
                : DEFAULT_PORT;

        LocateRegistry.createRegistry(1099);

        final Bank bank = new RemoteBank(port);
        Remote stub = UnicastRemoteObject.exportObject(bank, port);

        Naming.rebind("//localhost:1099/bank", stub);

        System.out.println("Server started on RMI registry port 1099, service port " + port);
    }
}
