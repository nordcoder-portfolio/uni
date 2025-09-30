package info.kgeorgiy.ja.Korzhikov.bank.test;

import info.kgeorgiy.ja.Korzhikov.bank.account.Account;
import info.kgeorgiy.ja.Korzhikov.bank.account.RemoteAccount;
import info.kgeorgiy.ja.Korzhikov.bank.bank.Bank;
import info.kgeorgiy.ja.Korzhikov.bank.bank.RemoteBank;
import info.kgeorgiy.ja.Korzhikov.bank.person.DataPerson;
import info.kgeorgiy.ja.Korzhikov.bank.person.LocalPerson;
import info.kgeorgiy.ja.Korzhikov.bank.person.Person;

import info.kgeorgiy.ja.Korzhikov.bank.person.RemotePerson;
// :NOTE: lib надо загружать
import org.junit.jupiter.api.*;

import java.rmi.Naming;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.server.UnicastRemoteObject;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class BankTest {
    private static Bank bank;
    private static final String SERVICE = "//localhost:1099/bank";
    private static final AtomicInteger COUNTER = new AtomicInteger();

    @BeforeAll
    static void startServer() throws Exception {
        LocateRegistry.createRegistry(1099);
        bank = new RemoteBank(0);
        Remote stub = UnicastRemoteObject.exportObject(bank, 0);
        Naming.rebind(SERVICE, stub);
    }

    @AfterAll
    static void stopServer() throws Exception {
        Naming.unbind(SERVICE);
        UnicastRemoteObject.unexportObject(bank, true);
    }

    private static String pid() {
        return "P" + COUNTER.incrementAndGet();
    }

    private static String acc(String sub) {
        return ":" + sub;
    }

    @Test
    void testGetDataPersonBeforeCreate() throws Exception {
        String passport = pid();
        assertNull(bank.getDataPerson(passport),
                "getDataPerson should return null for unknown passport");
    }

    @Test
    void testCreatePersonAndGetDataPerson() throws Exception {
        String passport = pid();
        bank.createPerson("Ivan", "Ivan", passport);
        DataPerson dp = bank.getDataPerson(passport);
        assertNotNull(dp, "getDataPerson should return DataPerson after creation");
        assertEquals("Ivan", dp.name());
        assertEquals("Ivan", dp.surname());
    }

    @Test
    void testGetRemotePerson() throws Exception {
        String passport = pid();
        assertNull(bank.getRemotePerson(passport),
                "getRemotePerson should return null if person not created");
        bank.createPerson("Ivan", "Ivanion", passport);
        RemotePerson rp = (RemotePerson) bank.getRemotePerson(passport);
        assertNotNull(rp, "getRemotePerson should return stub after creation");
        assertEquals(passport, rp.getID());
        assertEquals("Ivan", rp.getName());
        assertEquals("Ivanion", rp.getSurname());
    }

    @Test
    void testGetLocalPerson() throws Exception {
        String passport = pid();
        bank.createPerson("Ivan", "Ivanstein", passport);
        LocalPerson lp = (LocalPerson) bank.getLocalPerson(passport);
        assertNotNull(lp, "getLocalPerson should return LocalPerson after creation");
        assertEquals(passport, lp.getID());
        assertEquals("Ivan", lp.getName());
        assertEquals("Ivanstein", lp.getSurname());
        assertTrue(lp.getAccounts().isEmpty(),
                "LocalPerson should have no accounts initially");
    }

    @Test
    void testCreateAccountAndGetAccount() throws Exception {
        String passport = pid();
        bank.createPerson("Ivan", "Ivanos", passport);
        assertNull(bank.getAccount(passport, "a1"));
        Account ac = bank.createAccount(passport, "a1");
        String fullId = passport + acc("a1");
        assertNotNull(ac);
        assertEquals(fullId, ac.getID());
        assertEquals(0, ac.getAmount(),
                "New account should start with zero balance");
        Account fetched = bank.getAccount(passport, "a1");
        assertSame(ac, fetched, "getAccount should return the same RemoteAccount instance");
    }

    @Test
    void testGetRemoteAccounts() throws Exception {
        String passport = pid();
        bank.createPerson("Ivan", "Ivancho", passport);
        bank.createAccount(passport, "x");
        bank.createAccount(passport, "y");
        Map<String, RemoteAccount> remotes = bank.getRemoteAccounts(
                (RemotePerson) bank.getRemotePerson(passport)
        );
        assertEquals(2, remotes.size());
        assertTrue(remotes.containsKey(passport + acc("x")));
        assertTrue(remotes.containsKey(passport + acc("y")));
    }

    @Test
    void testCreateAccountAndBalanceVisibleToAllRemote() throws Exception {
        String passport = pid();
        Person p1 = bank.createPerson("Ivan", "Ivanenko", passport);
        String subId = "s1";

        assertNull(bank.getAccount(p1.getID(), passport + acc(subId)));

        Account acc1 = bank.createAccount(p1.getID(), subId);
        assertEquals(passport + acc(subId), acc1.getID());
        assertEquals(0, acc1.getAmount());

        assertNotNull(bank.getAccount(passport, subId));

        RemotePerson p2 = (RemotePerson) bank.getRemotePerson(passport);
        Account same = p2.getAccounts().get(p2.getID() + acc(subId));
        System.out.println(same.getClass());
        assertEquals(0, same.getAmount());

        p1.changeBalance(subId, 150);
        assertEquals(150, same.getAmount());
    }

    @Test
    void testLocalPersonIsolation() throws Exception {
        String passport = pid();
        RemotePerson rp = (RemotePerson) bank.createPerson("Ivan", "Ivanis", passport);
        bank.createAccount(rp.getID(), "main");

        LocalPerson lp1 = (LocalPerson) bank.getLocalPerson(passport);
        assertEquals(1, lp1.getAccounts().size());
        lp1.changeBalance("main", 10);
        assertEquals(0, rp.getAccounts().get(passport + acc("main")).getAmount());

        rp.changeBalance("main", 50);
        assertEquals(10, lp1.getAccounts().get(passport + acc("main")).getAmount());
    }
    // :NOTE: нет никаких многопоточных тестов

    private <T> Set<T> runConcurrently(final int threads, final Callable<T> task) throws InterruptedException {
        final CountDownLatch startSignal = new CountDownLatch(1);
        final CountDownLatch doneSignal  = new CountDownLatch(threads);
        final Set<T> results = Collections.synchronizedSet(new HashSet<>());

        for (int i = 0; i < threads; i++) {
            new Thread(() -> {
                try {
                    startSignal.await();
                    results.add(task.call());
                } catch (Exception e) {
                    fail("Unexpected exception: " + e);
                } finally {
                    doneSignal.countDown();
                }
            }).start();
        }

        startSignal.countDown();
        doneSignal.await();
        return results;
    }

    @Test
    public void testConcurrentAccountCreation() throws InterruptedException, RemoteException {
        final int THREADS = 10;

        Set<Account> accounts = runConcurrently(
                THREADS,
                () -> bank.createAccount("p1", "a1")
        );

        assertEquals(1, accounts.size());
        assertNotNull(bank.getAccount("p1", "a1"));
    }

    @Test
    public void testConcurrentPersonCreation() throws InterruptedException, RemoteException {
        final int THREADS = 10;

        Set<Person> persons = runConcurrently(
                THREADS,
                () -> bank.createPerson("Ivan", "Ivanov", "p2")
        );

        assertEquals(1, persons.size());
        assertNotNull(bank.getRemotePerson("p2"));
        assertNotNull(bank.getDataPerson("p2"));
    }

    @Test
    public void testConcurrentSetAmount() throws RemoteException, InterruptedException {
        Person person = bank.createPerson("Ivan", "Ivanbekov", "p2");
        Account acc = bank.createAccount("p2", "a2");
        assertNotNull(acc);

        final int THREADS = 10;
        final CountDownLatch startSignal = new CountDownLatch(1);
        final CountDownLatch doneSignal  = new CountDownLatch(THREADS);

        for (int i = 0; i < THREADS; i++) {
            final int value = i * 100;
            new Thread(() -> {
                try {
                    startSignal.await();
                    bank.setAmount("p2", "a2", value);
                } catch (Exception e) {
                    fail("Unexpected exception: " + e);
                } finally {
                    doneSignal.countDown();
                }
            }).start();
        }

        startSignal.countDown();
        doneSignal.await();

        int finalAmount = acc.getAmount();
        boolean valid = finalAmount % 100 == 0
                && finalAmount >= 0
                && finalAmount < THREADS * 100;
        assertTrue(valid);
    }
}
