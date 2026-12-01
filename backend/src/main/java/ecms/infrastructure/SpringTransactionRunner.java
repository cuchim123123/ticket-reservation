package ecms.infrastructure;

import ecms.shared.TransactionRunner;
import java.util.function.Supplier;
import org.springframework.transaction.*;
import org.springframework.transaction.support.TransactionTemplate;

public final class SpringTransactionRunner implements TransactionRunner {
  private final TransactionTemplate write, read;

  public SpringTransactionRunner(PlatformTransactionManager manager) {
    write = new TransactionTemplate(manager);
    write.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
    write.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    write.setTimeout(30);
    read = new TransactionTemplate(manager);
    read.setReadOnly(true);
    read.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
  }

  public <T> T required(Supplier<T> work) {
    return write.execute(s -> work.get());
  }

  public <T> T read(Supplier<T> work) {
    return read.execute(s -> work.get());
  }
}
