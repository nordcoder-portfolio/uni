package info.kgeorgiy.ja.Korzhikov.bank.person;

import info.kgeorgiy.ja.Korzhikov.bank.account.Account;

import java.rmi.RemoteException;

public abstract class AbstractPerson implements Person {
    private final String id;
    protected AbstractPerson(String id) {
        this.id = id;
    }

    @Override
    public String getID() throws RemoteException {
        return id;
    }

    public abstract String getName() throws RemoteException;
    public abstract String getSurname() throws RemoteException;
    public abstract Account changeBalance(String accountId, int amount) throws RemoteException;
}
