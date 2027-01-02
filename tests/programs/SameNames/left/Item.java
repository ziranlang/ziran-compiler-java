package left;

public class Item {
    public static int count;
    final int size;

    public Item(int size) {
        this.size = size;
        count++;
    }

    public String toString() {
        return "left " + size;
    }
}
