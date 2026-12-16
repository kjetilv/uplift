package com.kjetilv.github.uplift.plugins.jenesis;

import module build.jenesis;
import module java.base;

public class UpliftFactory implements BuildModuleFactory {
    @Override
    public BuildExecutorModule create(
            Environment environment,
            SequencedMap<String, String> properties,
            Permits permits,
            String group,
            Map<String, Repository> repositories,
            Map<String, Resolver> resolvers) {
        return (buildExecutor, _) -> buildExecutor.addStep(
                "uplift-lambda", (_, _, _) -> CompletableFuture.completedFuture(new BuildStepResult(false)));
    }
}
