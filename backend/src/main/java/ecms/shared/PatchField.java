package ecms.shared;

public record PatchField<T>(boolean present, T value) {
  public T or(T current) {
    return present ? value : current;
  }

  public static <T> PatchField<T> keep() {
    return new PatchField<>(false, null);
  }

  public static <T> PatchField<T> set(T value) {
    return new PatchField<>(true, value);
  }
}
