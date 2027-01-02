package right;

public class Item {
    public static int count = 10;
    public final String text;

    public Item(String text) {
        this.text = text;
        count--;
    }

    public String toString() {
        return "right " + text + new right.inner.Item();
    }
}
