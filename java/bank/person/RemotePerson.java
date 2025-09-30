package info.kgeorgiy.ja.Korzhikov.bank.person;

import info.kgeorgiy.ja.Korzhikov.bank.account.Account;
import info.kgeorgiy.ja.Korzhikov.bank.account.RemoteAccount;
import info.kgeorgiy.ja.Korzhikov.bank.bank.Bank;

import java.rmi.RemoteException;
import java.util.Map;

// :NOTE: абстрактный класс
public class RemotePerson extends AbstractPerson {
    // :NOTE: модификаторы доступа
    private final Bank bank;
    public RemotePerson(Bank bank, String id) {
        super(id);
        this.bank = bank;
    }

    @Override
    public String getName() throws RemoteException {
        return bank.getDataPerson(getID()).name();
    }

    @Override
    public String getSurname() throws RemoteException {
        return bank.getDataPerson(getID()).surname();
    }

    public Map<String, RemoteAccount> getAccounts() throws RemoteException {
        return bank.getRemoteAccounts(this);
    }

    @Override
    public synchronized Account changeBalance(String accountID, int amount) throws RemoteException {
        return bank.setAmount(getID(), accountID, amount);
    }
}
