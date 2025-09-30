package info.kgeorgiy.ja.Korzhikov.walk;

public class Util {
    public static void printError(Exception e) {
        System.err.println("ERROR: " + e.getClass().getName() + ": " + e.getMessage());
    }
}
