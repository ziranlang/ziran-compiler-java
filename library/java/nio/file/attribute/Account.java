package java.nio.file.attribute;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

/** A user or a group of the system, by its number. */
public class Account implements GroupPrincipal {
  public final int number;
  public final boolean group;
  private final String name;

  private Account(int number, boolean group, String name) {
    this.number = number;
    this.group = group;
    this.name = name;
  }

  public static Account of(int number, boolean group) {
    String[] parts = find(2, "" + number, group);
    return new Account(number, group, parts == null ? "" + number : parts[0]);
  }

  /** The account with a name, or null. */
  public static Account named(String name, boolean group) {
    String[] parts = find(0, name, group);
    return parts == null ? null : new Account(Integer.parseInt(parts[2]), group, name);
  }

  private static String[] find(int column, String value, boolean group) {
    try (BufferedReader lines = new BufferedReader(new FileReader(group ? "/etc/group" : "/etc/passwd"))) {
      for (String line = lines.readLine(); line != null; line = lines.readLine()) {
        String[] parts = line.split(":");
        if (parts.length > 2 && parts[column].equals(value)) return parts;
      }
    } catch (IOException none) {
      // Without the table of accounts, a number stands for itself.
    }
    return null;
  }

  public String getName() {
    return name;
  }

  public boolean equals(Object other) {
    return other instanceof Account && ((Account) other).number == number && ((Account) other).group == group;
  }

  public int hashCode() {
    return group ? 31 * number + 1 : number;
  }

  public String toString() {
    return name;
  }
}
