// Classes of one name in several packages, which only their full names tell apart.
public class Main {
    static left.Item first = new left.Item(3);
    static right.Item second = new right.Item("s");

    static right.inner.Item make() {
        return new right.inner.Item();
    }

    public static void main(String[] args) {
        try {
            left.Item item = new left.Item(1);
            System.out.println(item + " " + left.Item.count);
        } finally {
            System.out.println("left");
        }
        try {
            right.Item item = new right.Item("x");
            System.out.println(item + " " + right.Item.count);
        } finally {
            System.out.println("right");
        }
        for (Object o : new Object[] {first, second, make()}) {
            System.out.println(o.getClass().getName() + " " + (o instanceof left.Item)
                + (o instanceof right.Item) + (o instanceof right.inner.Item));
            try {
                System.out.println(((right.Item) o).text);
            } catch (ClassCastException e) {
                System.out.println("other");
            }
        }
        System.out.println(left.Item.class == (Object) right.Item.class);
    }
}
