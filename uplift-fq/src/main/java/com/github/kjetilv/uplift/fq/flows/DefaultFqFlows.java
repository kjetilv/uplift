package com.github.kjetilv.uplift.fq.flows;

import module java.base;
import com.github.kjetilv.uplift.fq.FqWriter;
import com.github.kjetilv.uplift.fq.Fqs;

import static com.github.kjetilv.uplift.fq.flows.DefaultFqFlows.Phase.*;
import static java.util.Objects.requireNonNull;
import static java.util.concurrent.Executors.newThreadPerTaskExecutor;

final class DefaultFqFlows<T> implements FqFlows<T>, AutoCloseable {

    private final Name name;

    private final Fqs<T> fqs;

    private final List<Flow<T>> flows;

    private final Duration timeout;

    private final FlowRunner<T> runner;

    private final LongAdder counter = new LongAdder();

    private final AtomicReference<FqWriter<T>> sourceWriter = new AtomicReference<>();

    private final AtomicReference<Phase> phase = new AtomicReference<>(NEW);

    private CompletableFuture<List<FlowRun<T>>> flowsFuture;

    DefaultFqFlows(
        Name name,
        Fqs<T> fqs,
        Duration timeout,
        FlowRunner<T> runner,
        List<Flow<T>> flows
    ) {
        this.name = requireNonNull(name, "name");
        if (this.name.isBlank()) {
            throw new IllegalArgumentException("Could not create flows with empty name");
        }
        this.runner = requireNonNull(runner, "runner");
        this.fqs = requireNonNull(fqs, "fqs");
        this.timeout = timeout;
        this.flows = List.copyOf(flows);
        if (this.flows.isEmpty()) {
            throw new IllegalArgumentException("No flows defined");
        }
        Flows.validateAll(this.flows);
    }

    @Override
    public boolean start() {
        return started();
    }

    @Override
    public long feed(List<T> items) {
        if (items == null || items.isEmpty()) {
            return counter.longValue();
        }
        for (var item : items) {
            add(item);
        }
        return counter.longValue();
    }

    @Override
    public Run<T> feed(Stream<T> items) {
        started();
        return run(() -> {
            try (this) {
                started();
                items.forEach(this::add);
            }
            return counter.longValue();
        });
    }

    @Override
    public Run<T> run() {
        return run(() -> {
            try (this) {
                started();
            }
            return counter.longValue();
        });
    }

    @Override
    public void close() {
        closed();
    }

    private boolean started() {
        if (transition(NEW, STARTED)) {
            try {
                return true;
            } finally {
                startFlow();
            }
        }
        return false;
    }

    private void closed() {
        if (transition(STARTED, DONE)) {
            var sourceWriter = this.sourceWriter.get();
            if (sourceWriter != null) {
                try {
                    sourceWriter.close();
                } catch (Exception e) {
                    throw new IllegalStateException("Failed to close " + sourceWriter, e);
                }
            }
        }
    }

    private boolean transition(Phase previous, Phase next) {
        if (next.ordinal() == previous.ordinal() + 1) {
            return phase.compareAndSet(previous, next);
        }
        throw new IllegalStateException("Phase transition from " + previous + " to " + next + " not allowed");
    }

    private void startFlow() {
        this.flowsFuture = CompletableFuture.supplyAsync(() -> {
            List<CompletableFuture<?>> futures = new ArrayList<>();
            List<FlowRun<T>> flowRuns = new ArrayList<>(flows.size());
            try (var executorService = newThreadPerTaskExecutor(threadFactory(name))) {
                for (var flow : this.flows) {
                    init(flow);
                    futures.add(CompletableFuture.runAsync(
                        () -> {
                            var runnable = flow.isFromSource()
                                ? flow.from(this.name)
                                : flow;
                            FlowRun<T> result;
                            try {
                                var start = Instant.now();
                                runner.run(fqs, runnable);
                                var end = Instant.now();
                                result = new FlowRun<>(runnable, start, end);
                            } catch (Exception e) {
                                throw new IllegalStateException(runner + " failed to execute " + runnable, e);
                            }
                            var run = result;
                            flowRuns.add(run);
                        },
                        executorService
                    ));
                }
                futures.forEach(completableFuture -> {
                    try {
                        completableFuture.get(
                            timeout.toMillis(),
                            TimeUnit.MILLISECONDS
                        );
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException("Interrupted: " + this, e);
                    } catch (Exception e) {
                        throw new IllegalStateException("Failed: " + this, e);
                    }
                });
                return flowRuns;
            } catch (Exception e) {
                throw new IllegalStateException("Failed: " + this, e);
            }
        });
    }

    private void init(Flow<T> flow) {
        fqs.init(flow.to());
    }

    @SuppressWarnings("resource")
    private void add(T item) {
        try {
            sourceWriter.updateAndGet(existing ->
                    existing == null
                        ? fqs.writer(this.name)
                        : existing)
                .write(requireNonNull(item, "item"));
        } finally {
            counter.increment();
        }
    }

    private DefaultRun<T> run(LongSupplier itemCount) {
        return new DefaultRun<>(flowsFuture, itemCount);
    }

    private static ThreadFactory threadFactory(Name name) {
        var threadCount = new LongAdder();
        return runnable -> {
            try {
                return Thread.ofVirtual()
                    .name("%s-%s".formatted(name.name(), threadCount))
                    .unstarted(runnable);
            } finally {
                threadCount.increment();
            }
        };
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + name + ": " + runner + "]";
    }

    enum Phase {
        NEW,
        STARTED,
        DONE
    }
}
