package info.kgeorgiy.ja.Korzhikov.bank.person;

import info.kgeorgiy.ja.Korzhikov.bank.account.Account;
import info.kgeorgiy.ja.Korzhikov.bank.account.LocalAccount;

import java.io.Serializable;
import java.rmi.RemoteException;
import java.util.Map;

public class LocalPerson extends AbstractPerson implements Serializable {
    private final String name;
    private final String surname;
    private final Map<String, LocalAccount> accounts;

    public LocalPerson(String name, String surname, String ID, Map<String, LocalAccount> accounts) {
        super(ID);
        this.name = name;
        this.surname = surname;
        this.accounts = accounts;
    }

    @Override
    public String getName() throws RemoteException {
        return name;
    }

    @Override
    public String getSurname() throws RemoteException {
        return surname;
    }

    public Map<String, LocalAccount> getAccounts() throws RemoteException {
        return accounts;
    }

    @Override
    public synchronized Account changeBalance(String accountID, int amount) throws RemoteException {
        LocalAccount account = accounts.get(getID() + ":" + accountID);
        if (account != null) {
            account.setAmount(amount);
        }

        return account;
    }
}
