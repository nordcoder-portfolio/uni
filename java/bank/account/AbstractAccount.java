package info.kgeorgiy.ja.Korzhikov.bank.account;

import java.rmi.RemoteException;

public abstract class AbstractAccount implements Account {
    private final String id;
    protected int amount;

    public AbstractAccount(String id) {
        this.id = id;
    }

    @Override
    public String getID() throws RemoteException {
        return id;
    }

    @Override
    public int getAmount() throws RemoteException {
        return amount;
    }

    @Override
    public void setAmount(int amount) throws RemoteException {
        this.amount = amount;
    }
}
