package info.kgeorgiy.ja.Korzhikov.bank.account;

import java.io.Serializable;
import java.rmi.RemoteException;

public class LocalAccount extends AbstractAccount implements Serializable {
    public LocalAccount(String accountId, int balance) throws RemoteException {
        super(accountId);
        this.amount = balance;
    }
}
