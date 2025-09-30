package info.kgeorgiy.ja.Korzhikov.bank.bank;

import info.kgeorgiy.ja.Korzhikov.bank.account.LocalAccount;
import info.kgeorgiy.ja.Korzhikov.bank.person.DataPerson;
import info.kgeorgiy.ja.Korzhikov.bank.account.Account;
import info.kgeorgiy.ja.Korzhikov.bank.account.RemoteAccount;
import info.kgeorgiy.ja.Korzhikov.bank.person.LocalPerson;
import info.kgeorgiy.ja.Korzhikov.bank.person.Person;
import info.kgeorgiy.ja.Korzhikov.bank.person.RemotePerson;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

public class RemoteBank implements Bank {
    private final int port;
    private final ConcurrentMap<String, DataPerson> personsData = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, RemotePerson> persons = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, RemoteAccount> accounts = new ConcurrentHashMap<>();

    public RemoteBank(final int port) {
        this.port = port;
    }

    @Override
    public Account createAccount(final String personID, final String id) throws RemoteException {
        String fullID = personID + ":" + id;
        System.out.println("Creating account " + fullID);
        final RemoteAccount account = new RemoteAccount(fullID);
        if (accounts.putIfAbsent(fullID, account) == null) {
            UnicastRemoteObject.exportObject(account, port);
            return account;
        }

        return getAccount(personID, id);
    }

    @Override
    public Account getAccount(final String personID, final String id) {
        System.out.println("Retrieving account " + personID + ":" + id);
        return accounts.get(personID + ":" + id);
    }

    @Override
    public Person createPerson(String name, String surname, String id) throws RemoteException {
        System.out.println("Creating person " + name + " " + surname + " " + id);
        final RemotePerson person = new RemotePerson(this, id);
        if (persons.putIfAbsent(id, person) == null) {
            personsData.putIfAbsent(id, new DataPerson(name, surname));
            UnicastRemoteObject.exportObject(person, port);
            return person;
        }

        return persons.get(id);
    }

    @Override
    public Person getLocalPerson(String id) throws RemoteException {
        System.out.println("Retrieving local person id: " + id);
        DataPerson person = personsData.get(id);
        Map<String, LocalAccount> localAccounts = accounts.entrySet().stream()
                .filter(e -> e.getKey().startsWith(id))
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> {
                            try {
                                return new LocalAccount(e.getKey(), e.getValue().getAmount());
                            } catch (RemoteException ex) {
                                throw new RuntimeException(ex);
                            }
                        }
                ));
        return new LocalPerson(person.name(), person.surname(), id, localAccounts);
    }

    @Override
    public Person getRemotePerson(String id) throws RemoteException {
        System.out.println("Retrieving remote person id: " + id);
        return persons.get(id);
    }

    @Override
    public DataPerson getDataPerson(String id) throws RemoteException {
        System.out.println("Retrieving data person id: " + id);
        return personsData.get(id);
    }

    @Override
    public Map<String, RemoteAccount> getRemoteAccounts(RemotePerson person) throws RemoteException {
        System.out.println("Retrieving remote accounts of person with id: " + person.getID());
        return accounts.entrySet().stream()
                .filter(e -> {
                    try {
                        return e.getKey().startsWith(person.getID());
                    } catch (RemoteException ex) {
                        throw new RuntimeException(ex);
                    }
                })
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue
                ));
    }

    @Override
    public synchronized Account setAmount(String personID, String accountID, int amount) throws RemoteException {
        Account acc = getAccount(personID, accountID);

        if (acc != null) {
            acc.setAmount(amount);
            System.out.println("balance on " + personID + ":" + accountID + "=" + amount);
        }

        return acc;
    }
}
