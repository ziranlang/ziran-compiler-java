package java.util;

class Link<E> {
  E value;
  Link<E> before;
  Link<E> after;

  Link(E value) {
    this.value = value;
    before = this;
    after = this;
  }
}
