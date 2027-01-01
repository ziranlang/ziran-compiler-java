import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Whole numbers and decimals of any size. */
public class BigNumbers {
  static BigInteger factorial(int n) {
    BigInteger result = BigInteger.ONE;
    for (int i = 2; i <= n; i++) {
      result = result.multiply(BigInteger.valueOf(i));
    }
    return result;
  }

  static void whole() {
    BigInteger gold = new BigInteger("123456789012345678901234567890");
    System.out.println(gold + " " + factorial(30) + " " + gold.compareTo(factorial(20)));
    System.out.println(gold.mod(BigInteger.TEN).intValue() + " " + gold.pow(2).toString(16));
    System.out.println(gold.signum() + " " + gold.bitLength() + " " + gold.longValue());
    BigInteger[] parts = gold.divideAndRemainder(BigInteger.valueOf(97));
    System.out.println(parts[0] + " " + parts[1] + " " + gold.gcd(factorial(12)));
    System.out.println(gold.shiftLeft(3) + " " + gold.negate().shiftRight(70) + " " + gold.hashCode());
    System.out.println(gold.negate().abs().equals(gold) + " " + gold.not().and(BigInteger.valueOf(255)));
    System.out.println(BigInteger.valueOf(17).isProbablePrime(10) + " "
        + BigInteger.valueOf(3).modPow(BigInteger.valueOf(200), BigInteger.valueOf(13)));
    List<BigInteger> list = new ArrayList<>(List.of(gold, BigInteger.TWO, factorial(5)));
    Collections.sort(list);
    System.out.println(list + " " + list.stream().reduce(BigInteger.ZERO, BigInteger::add));
  }

  static void decimals() {
    BigDecimal price = new BigDecimal("19.99").multiply(new BigDecimal(3)).setScale(1, RoundingMode.HALF_UP);
    BigDecimal longer = new BigDecimal("1.10"), shorter = new BigDecimal("1.1");
    System.out.println(price + " " + price.doubleValue() + " " + price.negate().toBigInteger());
    System.out.println(longer.equals(shorter) + " " + longer.compareTo(shorter) + " " + longer.hashCode());
    for (RoundingMode mode : RoundingMode.values()) {
      if (mode != RoundingMode.UNNECESSARY) {
        System.out.print(new BigDecimal("-2.5").setScale(0, mode) + " "
            + BigDecimal.ONE.divide(new BigDecimal("3"), 5, mode) + " ");
      }
    }
    System.out.println(new BigDecimal("1.500").stripTrailingZeros().toPlainString());
    System.out.println(new BigDecimal("1E+5") + " " + new BigDecimal("1E+5").toPlainString() + " "
        + new BigDecimal("0.00000001") + " " + new BigDecimal(0.1).round(new MathContext(20)));
    Map<String, BigDecimal> bills = new TreeMap<>();
    bills.put("a", BigDecimal.ONE);
    bills.merge("a", BigDecimal.TEN, BigDecimal::add);
    System.out.println(bills + String.format(" %d %s %.2f", factorial(22), shorter, price));
  }

  static void failures() {
    try {
      System.out.println(BigDecimal.ONE.divide(new BigDecimal("3")));
    } catch (ArithmeticException e) {
      System.out.println(e.getMessage());
    }
    try {
      System.out.println(BigInteger.ONE.divide(BigInteger.ZERO));
    } catch (ArithmeticException e) {
      System.out.println(e.getMessage());
    }
    try {
      System.out.println(factorial(25).longValueExact());
    } catch (ArithmeticException e) {
      System.out.println(e.getMessage());
    }
  }

  public static void main(String[] args) {
    whole();
    decimals();
    failures();
  }
}
