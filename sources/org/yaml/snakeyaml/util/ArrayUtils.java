package org.yaml.snakeyaml.util;

import java.util.AbstractList;
import java.util.Collections;
import java.util.List;

public class ArrayUtils {
    private ArrayUtils() {
    }

    public static <E> List<E> toUnmodifiableList(E[] elements) {
        return elements.length == 0 ? Collections.emptyList() : new UnmodifiableArrayList(elements);
    }

    public static <E> List<E> toUnmodifiableCompositeList(E[] array1, E[] array2) {
        if (array1.length == 0) {
            return toUnmodifiableList(array2);
        }
        if (array2.length == 0) {
            return toUnmodifiableList(array1);
        }
        return new CompositeUnmodifiableArrayList<>(array1, array2);
    }

    private static class UnmodifiableArrayList<E> extends AbstractList<E> {
        private final E[] array;

        UnmodifiableArrayList(E[] array2) {
            this.array = array2;
        }

        public E get(int index) {
            if (index < this.array.length) {
                return this.array[index];
            }
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size());
        }

        public int size() {
            return this.array.length;
        }
    }

    private static class CompositeUnmodifiableArrayList<E> extends AbstractList<E> {
        private final E[] array1;
        private final E[] array2;

        CompositeUnmodifiableArrayList(E[] array12, E[] array22) {
            this.array1 = array12;
            this.array2 = array22;
        }

        public E get(int index) {
            if (index < this.array1.length) {
                return this.array1[index];
            }
            if (index - this.array1.length < this.array2.length) {
                return this.array2[index - this.array1.length];
            }
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size());
        }

        public int size() {
            return this.array1.length + this.array2.length;
        }
    }
}
