package info.kgeorgiy.ja.Korzhikov.bank.account;

import java.rmi.RemoteException;

public class RemoteAccount extends AbstractAccount {
    public RemoteAccount(final String accountId) throws RemoteException {
        super(accountId);
        amount = 0;
    }
}
