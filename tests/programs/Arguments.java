import java.util.Arrays;

/** A file can have more than one class that can start. */
class Second {
    public static void main(String[] args) {
        System.out.println("not this one");
    }

    static int main(int number) {
        return number;
    }
}

/** The words of the command line. */
public class Arguments {
    static class Other {
        public static void main(String... words) {
            System.out.println("other " + String.join("|", words));
        }
    }

    public static void main(String[] args) {
        System.out.println(args.length + " " + Arrays.toString(args));
        int count = args.length > 0 ? Integer.parseInt(args[0]) : 7;
        System.out.println(count * 2);
        Other.main(args[1], "last");
        System.out.println(Second.main(3));
    }
}
