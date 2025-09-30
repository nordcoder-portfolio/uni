package info.kgeorgiy.ja.Korzhikov.bank;

import info.kgeorgiy.ja.Korzhikov.bank.bank.Bank;
import info.kgeorgiy.ja.Korzhikov.bank.person.Person;
import info.kgeorgiy.ja.Korzhikov.bank.person.DataPerson;
import info.kgeorgiy.ja.Korzhikov.bank.account.Account;

import java.rmi.Naming;

public class App {
    public static void main(String[] args) {
        if (args.length != 5) {
            System.err.println("Usage: App <name> <surname> <passport> <accountId> <delta>");
            return;
        }

        final String name = args[0];
        final String surname = args[1];
        final String passport = args[2];
        final String accountId = args[3];
        final int delta;
        try {
            delta = Integer.parseInt(args[4]);
        } catch (NumberFormatException e) {
            System.err.println("Delta must be an integer");
            return;
        }

        try {
            final Bank bank = (Bank) Naming.lookup("//localhost:1099/bank");

            DataPerson info = bank.getDataPerson(passport);
            if (info == null) {
                System.out.printf("Creating person %s %s %s…%n", name, surname, passport);
                bank.createPerson(name, surname, passport);
                return;
            } else {
                if (!info.name().equals(name) || !info.surname().equals(surname)) {
                    System.err.println("Error: person data mismatch");
                    System.err.printf("  expected: %s %s%n", info.name(), info.surname());
                    System.err.printf("  actual:   %s %s%n", name, surname);
                    return;
                }
                System.out.printf("Found existing person %s %s %s%n", name, surname, passport);
            }

            Person person = bank.getRemotePerson(passport);
            if (person == null) {
                System.err.println("Cannot obtain RemotePerson");
                return;
            }

            Account account = bank.getAccount(person.getID(), accountId);
            if (account == null) {
                System.out.printf("Creating account %s…%n", accountId);
                account = bank.createAccount(person.getID(), accountId);
            } else {
                System.out.printf("Found existing account %s (balance=%d)%n", accountId, account.getAmount());
            }

            System.out.printf("Changing balance to %d", delta);
            Account updated = bank.setAmount(passport, accountId, delta);

            System.out.printf("New balance: %d%n", updated.getAmount());

        } catch (Exception e) {
            System.err.println("Error while accessing bank: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
