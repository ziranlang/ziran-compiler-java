package java.util;

public class Observable {
  private boolean changed;
  private final ArrayList<Observer> watching = new ArrayList<Observer>();

  public Observable() {
  }

  public void addObserver(Observer observer) {
    if (observer == null) throw new NullPointerException();
    if (!watching.contains(observer)) watching.add(observer);
  }

  public void deleteObserver(Observer observer) {
    watching.remove(observer);
  }

  public void notifyObservers() {
    notifyObservers(null);
  }

  public void notifyObservers(Object argument) {
    if (!changed) return;
    Object[] all = watching.toArray();
    clearChanged();
    for (int i = all.length - 1; i >= 0; i--) {
      ((Observer) all[i]).update(this, argument);
    }
  }

  public void deleteObservers() {
    watching.clear();
  }

  protected void setChanged() {
    changed = true;
  }

  protected void clearChanged() {
    changed = false;
  }

  public boolean hasChanged() {
    return changed;
  }

  public int countObservers() {
    return watching.size();
  }
}
