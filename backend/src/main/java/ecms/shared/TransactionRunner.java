package ecms.shared;

import java.util.function.Supplier;

public interface TransactionRunner {
  <T> T required(Supplier<T> work);

  <T> T read(Supplier<T> work);
}
