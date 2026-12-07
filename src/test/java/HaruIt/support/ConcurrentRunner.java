package HaruIt.support;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class ConcurrentRunner {
    private static final long TIMEOUT_SECONDS = 30;

    private ConcurrentRunner() {
    }

    public static List<Throwable> run(int threads, IntConsumer task) throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        Queue<Throwable> errors = new ConcurrentLinkedQueue<>();

        for (int i = 0; i < threads; i++) {
            int index = i;
            pool.execute(() -> {
                ready.countDown();
                try {
                    start.await();
                    task.accept(index);
                } catch (Throwable t) {
                    errors.add(t);
                } finally {
                    done.countDown();
                }
            });
        }

        ready.await();
        start.countDown();
        boolean finished = done.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        pool.shutdownNow();
        if (!finished)
            throw new IllegalStateException("동시 실행이 " + TIMEOUT_SECONDS + "초 안에 끝나지 않았습니다.");
        return List.copyOf(errors);
    }
}
