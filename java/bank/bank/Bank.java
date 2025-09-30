package info.kgeorgiy.ja.Korzhikov.bank.bank;

import info.kgeorgiy.ja.Korzhikov.bank.account.RemoteAccount;
import info.kgeorgiy.ja.Korzhikov.bank.person.DataPerson;
import info.kgeorgiy.ja.Korzhikov.bank.account.Account;
import info.kgeorgiy.ja.Korzhikov.bank.person.Person;
import info.kgeorgiy.ja.Korzhikov.bank.person.RemotePerson;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.Map;

public interface Bank extends Remote {
    /**
     * Creates a new account with specified identifier if it does not already exist.
     * @param id account id
     * @return created or existing account.
     */
    Account createAccount(String personID, String id) throws RemoteException;

    /**
     * Returns account by identifier.
     * @param id account id
     * @return account with specified identifier or {@code null} if such account does not exist.
     */
    Account getAccount(String personID, String id) throws RemoteException;

    Person createPerson(String name, String surname, String id) throws RemoteException;
    Person getLocalPerson(String id) throws RemoteException;
    Person getRemotePerson(String id) throws RemoteException;
    DataPerson getDataPerson(String id) throws RemoteException;
    Map<String, RemoteAccount> getRemoteAccounts(RemotePerson person) throws RemoteException;
    Account setAmount(String personID, String accountID, int amount) throws RemoteException;
}
