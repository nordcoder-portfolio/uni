package info.kgeorgiy.ja.Korzhikov.bank.person;

import info.kgeorgiy.ja.Korzhikov.bank.account.Account;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface Person extends Remote {
    String getName() throws RemoteException;
    String getSurname() throws RemoteException;
    String getID() throws RemoteException;
    Account changeBalance(String accountID, int amount) throws RemoteException;
}
