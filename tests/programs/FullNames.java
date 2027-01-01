/** Classes of java.lang by their full names, with nested classes and constants. */
public class FullNames {
  public static void main(String[] args) {
    System.out.println(Boolean.FALSE.booleanValue());
    System.out.println(java.lang.Boolean.TRUE);
    System.out.println(java.lang.Character.UnicodeScript.COMMON.name());
    System.out.println(Character.UnicodeScript.LATIN.ordinal());
    System.out.println(java.lang.Character.UnicodeBlock.BASIC_LATIN.toString());
    System.out.println(java.lang.System.Logger.Level.ALL.name());
    System.out.println(Deprecated.class.getName());
    System.out.println(java.lang.Deprecated.class.getName());
    System.out.println(java.lang.String.class.getName());
    System.out.println(java.lang.Integer.MAX_VALUE + java.lang.Math.max(3, 4));
    java.lang.String text = java.lang.String.valueOf(3);
    java.lang.Integer number = java.lang.Integer.valueOf(4);
    java.lang.System.out.println(text + number + java.lang.Math.PI);
  }
}
